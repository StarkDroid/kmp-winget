package com.velocity.kmpwinget.platform

import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.WString
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.PointerByReference
import com.sun.jna.win32.StdCallLibrary
import java.io.File
import java.util.concurrent.ConcurrentHashMap

object WindowsFileVersionInfo {

    private data class VersionStrings(val productName: String?, val fileDescription: String?)

    private val cache = ConcurrentHashMap<String, VersionStrings>()

    private val isWindows: Boolean by lazy {
        System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true)
    }

    private val versionLib: VersionLib by lazy { Native.load("version", VersionLib::class.java) }

    private interface VersionLib : StdCallLibrary {
        fun GetFileVersionInfoSizeW(filename: WString, handle: IntByReference?): Int
        fun GetFileVersionInfoW(filename: WString, handle: Int, length: Int, data: Pointer): Boolean
        fun VerQueryValueW(block: Pointer, subBlock: WString, buffer: PointerByReference, length: IntByReference): Boolean
    }

    fun readProductNames(file: File): List<String> {
        if (!isWindows || !file.isFile) return emptyList()
        val key = file.absolutePath
        val strings = cache[key]
            ?: (readStrings(file) ?: VersionStrings(null, null)).also { cache[key] = it }
        return listOfNotNull(strings.productName, strings.fileDescription).distinct()
    }

    private fun readStrings(file: File): VersionStrings? {
        return try {
            val path = WString(file.absolutePath)
            val size = versionLib.GetFileVersionInfoSizeW(path, null)
            if (size <= 0) return null

            val block = Memory(size.toLong())
            if (!versionLib.GetFileVersionInfoW(path, 0, size, block)) return null

            val bufferRef = PointerByReference()
            val lengthRef = IntByReference()
            val translations = mutableListOf<Pair<Int, Int>>()

            if (versionLib.VerQueryValueW(block, WString("\\VarFileInfo\\Translation"), bufferRef, lengthRef)) {
                val pointer = bufferRef.value
                val count = lengthRef.value / 4
                for (index in 0 until count) {
                    val offset = (index * 4).toLong()
                    val language = pointer.getShort(offset).toInt() and 0xFFFF
                    val codePage = pointer.getShort(offset + 2).toInt() and 0xFFFF
                    translations += language to codePage
                }
            }
            if (translations.isEmpty()) translations += 0x0409 to 0x04B0

            fun query(name: String): String? {
                for ((language, codePage) in translations) {
                    val subBlock = "\\StringFileInfo\\%04x%04x\\$name".format(language, codePage)
                    if (versionLib.VerQueryValueW(block, WString(subBlock), bufferRef, lengthRef) && lengthRef.value > 0) {
                        val text = bufferRef.value?.getWideString(0)?.trim()
                        if (!text.isNullOrBlank()) return text
                    }
                }
                return null
            }

            VersionStrings(productName = query("ProductName"), fileDescription = query("FileDescription"))
        } catch (_: Throwable) {
            null
        }
    }
}
