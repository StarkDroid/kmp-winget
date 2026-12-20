package com.velocity.kmpwinget.platform

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.WString
import com.sun.jna.platform.win32.GDI32
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.platform.win32.WinGDI
import com.sun.jna.ptr.PointerByReference
import com.sun.jna.win32.StdCallLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.Graphics2D
import java.awt.Image
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.imageio.ImageIO
import javax.swing.filechooser.FileSystemView

object WindowsIconLoader {

    data class IconReference(val path: String, val index: Int)

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private val failedPaths: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val fileSystemView: FileSystemView by lazy { FileSystemView.getFileSystemView() }
    private val isWindows: Boolean by lazy {
        System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true)
    }

    private val shell32: Shell32Extract by lazy { Native.load("shell32", Shell32Extract::class.java) }
    private val user32: User32 by lazy { User32.INSTANCE }
    private val gdi32: GDI32 by lazy { GDI32.INSTANCE }

    private val imageExtensions = setOf("png", "jpg", "jpeg", "bmp", "gif")

    private interface Shell32Extract : StdCallLibrary {
        fun SHDefExtractIconW(
            pszIconFile: WString?,
            iIndex: Int,
            uFlags: Int,
            phiconLarge: PointerByReference?,
            phiconSmall: PointerByReference?,
            nIconSize: Int
        ): Int
    }

    suspend fun loadIcon(iconPath: String?): ImageBitmap? = withContext(Dispatchers.IO) {
        val reference = parseIconReference(iconPath) ?: return@withContext null
        val cacheKey = "${reference.path}#${reference.index}"
        iconCache[cacheKey]?.let { return@withContext it }
        if (cacheKey in failedPaths) return@withContext null

        val file = File(reference.path)
        if (file.exists()) {
            if (reference.index == 0 && file.extension.lowercase() in imageExtensions) {
                readImageFile(file)?.let {
                    iconCache[cacheKey] = it
                    return@withContext it
                }
            }

            extractNativeIcon(file, reference.index)?.let {
                iconCache[cacheKey] = it
                return@withContext it
            }

            try {
                val shellFolderClass = Class.forName("sun.awt.shell.ShellFolder")
                val getShellFolderMethod = shellFolderClass.getMethod("getShellFolder", File::class.java)
                val shellFolder = getShellFolderMethod.invoke(null, file)
                val getIconMethod = shellFolderClass.getMethod("getIcon", Boolean::class.javaPrimitiveType)
                val rawIcon = getIconMethod.invoke(shellFolder, true) as? Image

                if (rawIcon != null) {
                    val highResImage = if (rawIcon is java.awt.image.MultiResolutionImage) {
                        val variants = rawIcon.resolutionVariants
                        variants.maxByOrNull { it.getWidth(null) } ?: rawIcon.getResolutionVariant(64.0, 64.0)
                    } else {
                        rawIcon
                    }

                    val composeBitmap = renderCrispBitmap(highResImage, targetSize = 72)
                    if (composeBitmap != null) {
                        iconCache[cacheKey] = composeBitmap
                        return@withContext composeBitmap
                    }
                }
            } catch (_: Throwable) {}

            try {
                val swingIcon = fileSystemView.getSystemIcon(file)
                if (swingIcon != null && swingIcon.iconWidth > 0 && swingIcon.iconHeight > 0) {
                    val bufferedImage = BufferedImage(
                        swingIcon.iconWidth * 2,
                        swingIcon.iconHeight * 2,
                        BufferedImage.TYPE_INT_ARGB
                    )
                    val g2d: Graphics2D = bufferedImage.createGraphics()
                    g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
                    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
                    g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
                    g2d.scale(2.0, 2.0)
                    swingIcon.paintIcon(null, g2d, 0, 0)
                    g2d.dispose()

                    val composeBitmap = bufferedImage.toComposeImageBitmap()
                    iconCache[cacheKey] = composeBitmap
                    return@withContext composeBitmap
                }
            } catch (_: Throwable) {}
        }

        failedPaths += cacheKey
        null
    }

    private fun readImageFile(file: File): ImageBitmap? {
        return try {
            val image = ImageIO.read(file) ?: return null
            if (image.width <= 0 || image.height <= 0) return null
            image.toComposeImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    private fun extractNativeIcon(file: File, index: Int, targetSize: Int = 64): ImageBitmap? {
        if (!isWindows) return null
        return try {
            val iconPointer = PointerByReference()
            val iconSizePacked = targetSize or (16 shl 16)
            val hResult = shell32.SHDefExtractIconW(
                WString(file.absolutePath),
                index,
                0,
                iconPointer,
                null,
                iconSizePacked
            )
            if (hResult != 0) return null
            val pointer = iconPointer.value ?: return null

            val hIcon = WinDef.HICON(pointer)
            try {
                hIconToBitmap(hIcon)
            } finally {
                user32.DestroyIcon(hIcon)
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun hIconToBitmap(hIcon: WinDef.HICON): ImageBitmap? {
        val iconInfo = WinGDI.ICONINFO()
        if (!user32.GetIconInfo(hIcon, iconInfo)) return null

        try {
            val hbmColor = iconInfo.hbmColor ?: return null
            val hbmMask = iconInfo.hbmMask

            val bitmap = WinGDI.BITMAP()
            if (gdi32.GetObject(hbmColor, bitmap.size(), bitmap.pointer) == 0) return null
            bitmap.read()
            val width = bitmap.bmWidth.toInt()
            val height = bitmap.bmHeight.toInt()
            if (width <= 0 || height <= 0) return null

            val colorPixels = readBitmapPixels(hbmColor, width, height) ?: return null

            var hasAlpha = false
            for (pixel in colorPixels) {
                if (((pixel ushr 24) and 0xFF) != 0) {
                    hasAlpha = true
                    break
                }
            }

            if (!hasAlpha && hbmMask != null) {
                val maskPixels = readBitmapPixels(hbmMask, width, height)
                if (maskPixels != null) {
                    for (index in colorPixels.indices) {
                        if ((maskPixels[index] and 0xFFFFFF) != 0) {
                            colorPixels[index] = colorPixels[index] and 0x00FFFFFF
                        }
                    }
                }
            }

            val image = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
            image.setRGB(0, 0, width, height, colorPixels, 0, width)
            return image.toComposeImageBitmap()
        } finally {
            iconInfo.hbmColor?.let { gdi32.DeleteObject(it) }
            iconInfo.hbmMask?.let { gdi32.DeleteObject(it) }
        }
    }

    private fun readBitmapPixels(hbm: WinDef.HBITMAP, width: Int, height: Int): IntArray? {
        val hdc = gdi32.CreateCompatibleDC(null)
        try {
            val previous = gdi32.SelectObject(hdc, hbm)
            try {
                val bitmapInfo = WinGDI.BITMAPINFO()
                bitmapInfo.bmiHeader.biSize = bitmapInfo.bmiHeader.size()
                bitmapInfo.bmiHeader.biWidth = width
                bitmapInfo.bmiHeader.biHeight = -height
                bitmapInfo.bmiHeader.biPlanes = 1
                bitmapInfo.bmiHeader.biBitCount = 32
                bitmapInfo.bmiHeader.biCompression = WinGDI.BI_RGB

                val pixels = IntArray(width * height)
                val buffer = Memory(width.toLong() * height * 4)
                val lines = gdi32.GetDIBits(hdc, hbm, 0, height, buffer, bitmapInfo, WinGDI.DIB_RGB_COLORS)
                if (lines == 0) return null
                buffer.read(0, pixels, 0, pixels.size)
                return pixels
            } finally {
                gdi32.SelectObject(hdc, previous)
            }
        } finally {
            gdi32.DeleteDC(hdc)
        }
    }

    internal fun parseIconReference(raw: String?): IconReference? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null

        var path: String
        var index = 0
        if (trimmed.startsWith("\"")) {
            val endQuote = trimmed.indexOf('"', 1)
            if (endQuote > 0) {
                path = trimmed.substring(1, endQuote)
                val remainder = trimmed.substring(endQuote + 1).trim()
                index = remainder.removePrefix(",").trim().toIntOrNull() ?: 0
            } else {
                path = trimmed.trim('"')
            }
        } else {
            val match = Regex(",(-?\\d+)\\s*$").find(trimmed)
            if (match != null) {
                path = trimmed.substring(0, match.range.first)
                index = match.groupValues[1].toIntOrNull() ?: 0
            } else {
                path = trimmed
            }
        }

        path = expandEnvironmentVariables(path.trim()).trim()
        if (path.isBlank()) return null
        return IconReference(path = path, index = index)
    }

    internal fun cleanIconPath(raw: String?): String? = parseIconReference(raw)?.path

    private fun expandEnvironmentVariables(path: String): String =
        Regex("%([^%]+)%").replace(path) { match ->
            val name = match.groupValues[1]
            System.getenv(name) ?: System.getenv(name.uppercase()) ?: match.value
        }

    private fun renderCrispBitmap(image: Image, targetSize: Int): ImageBitmap? {
        try {
            val srcW = image.getWidth(null).takeIf { it > 0 } ?: targetSize
            val srcH = image.getHeight(null).takeIf { it > 0 } ?: targetSize

            val outputSize = maxOf(targetSize, minOf(srcW, 128))
            val bufferedImage = BufferedImage(outputSize, outputSize, BufferedImage.TYPE_INT_ARGB)
            val g2d: Graphics2D = bufferedImage.createGraphics()
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            g2d.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY)
            g2d.drawImage(image, 0, 0, outputSize, outputSize, null)
            g2d.dispose()

            return bufferedImage.toComposeImageBitmap()
        } catch (_: Throwable) {
            return null
        }
    }
}
