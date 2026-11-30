package com.velocity.kmpwinget.platform

import com.sun.jna.platform.win32.Kernel32
import java.awt.Desktop
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path

/**
 * Windows explorer and Recycle Bin integration for the cleanup workflow.
 *
 * Destructive operations are intentionally routed through the Recycle Bin instead
 * of [Files.delete] so a mistaken cleanup can still be undone by the user.
 */
object WindowsFileActions {

    private const val FILE_ATTRIBUTE_REPARSE_POINT = 0x400

    private val protectedPathSegments = setOf(
        "windows",
        "system32",
        "syswow64",
        "winsxs",
        "servicing",
        "driverstore",
        "\$recycle.bin",
        "system volume information",
        "recovery",
        "boot",
        "efi",
        "perflogs",
        "config.msi"
    )

    fun revealInExplorer(path: String): Boolean {
        return try {
            val file = File(path)
            if (!file.exists()) return false

            if (file.isDirectory) {
                if (!Desktop.isDesktopSupported()) return false
                val desktop = Desktop.getDesktop()
                if (!desktop.isSupported(Desktop.Action.OPEN)) return false
                desktop.open(file)
            } else {
                ProcessBuilder("explorer.exe", "/select,${file.absolutePath}").start()
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun moveToTrash(path: String): Result<Unit> {
        val file = File(path)
        if (!file.exists()) {
            return Result.failure(IOException("The item no longer exists."))
        }
        if (!isSafeToDelete(file)) {
            return Result.failure(IOException("This path is protected and cannot be cleaned."))
        }

        return try {
            if (!Desktop.isDesktopSupported()) {
                return Result.failure(UnsupportedOperationException("Desktop integration is unavailable."))
            }
            val desktop = Desktop.getDesktop()
            if (!desktop.isSupported(Desktop.Action.MOVE_TO_TRASH)) {
                return Result.failure(UnsupportedOperationException("The Recycle Bin is unavailable."))
            }
            if (desktop.moveToTrash(file)) {
                Result.success(Unit)
            } else {
                Result.failure(IOException("Windows refused to move the item to the Recycle Bin."))
            }
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    private fun isSafeToDelete(file: File): Boolean {
        val absolutePath = try {
            file.canonicalFile
        } catch (_: IOException) {
            file.absoluteFile
        }

        val path: Path = absolutePath.toPath()
        if (path.parent == null) return false
        if (path.nameCount == 0) return false

        val segments = path.map { it.toString().lowercase() }
        if (segments.any { it in protectedPathSegments }) return false

        return try {
            val attributes = Files.readAttributes(
                path,
                java.nio.file.attribute.DosFileAttributes::class.java,
                LinkOption.NOFOLLOW_LINKS
            )
            if (attributes.isSymbolicLink || isReparsePoint(path)) return false
            true
        } catch (_: Exception) {
            // If the attributes cannot be read the item may already be gone or locked.
            false
        }
    }

    private fun isReparsePoint(path: Path): Boolean {
        return try {
            val attributes = Kernel32.INSTANCE.GetFileAttributes(path.toString())
            attributes != -1 && (attributes and FILE_ATTRIBUTE_REPARSE_POINT) != 0
        } catch (_: Throwable) {
            false
        }
    }
}
