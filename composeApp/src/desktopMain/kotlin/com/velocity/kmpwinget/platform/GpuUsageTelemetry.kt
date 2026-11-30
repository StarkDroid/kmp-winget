package com.velocity.kmpwinget.platform

import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure
import com.sun.jna.platform.win32.WinNT.HANDLE
import com.sun.jna.platform.win32.WinNT.HANDLEByReference
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.W32APIOptions

/**
 * Vendor-neutral GPU utilization from the Windows Performance Data Helper
 * "GPU Engine" counters. The wildcard counter aggregates all engines so the
 * value works for Intel, NVIDIA, and AMD adapters.
 */
object GpuUsageTelemetry {

    private const val PDH_FMT_DOUBLE = 0x00000200
    private const val PDH_MORE_DATA = 0x800007D2.toInt()
    private const val ERROR_SUCCESS = 0

    private interface PdhLibrary : Library {
        fun PdhOpenQueryW(dataSource: String?, userData: Pointer?, query: HANDLEByReference): Int
        fun PdhAddEnglishCounterW(query: HANDLE, path: String, userData: Pointer?, counter: HANDLEByReference): Int
        fun PdhCollectQueryData(query: HANDLE): Int
        fun PdhGetFormattedCounterArrayW(
            counter: HANDLE,
            format: Int,
            bufferSize: IntByReference,
            itemCount: IntByReference,
            buffer: Pointer?
        ): Int
        fun PdhCloseQuery(query: HANDLE): Int
    }

    @Structure.FieldOrder("CStatus", "doubleValue")
    class PdhFmtCounterValue : Structure() {
        @JvmField var CStatus: Int = 0
        @JvmField var doubleValue: Double = 0.0
    }

    @Structure.FieldOrder("szName", "FmtValue")
    class PdhFmtCounterValueItem : Structure() {
        @JvmField var szName: Pointer? = null
        @JvmField var FmtValue: PdhFmtCounterValue = PdhFmtCounterValue()
    }

    private var library: PdhLibrary? = null
    private var query: HANDLE? = null
    private var counter: HANDLE? = null
    private var failed = false

    @Synchronized
    fun readUsagePercent(): Float? {
        if (failed) return null
        if (!ensureInitialized()) return null

        val pdh = library ?: return null
        val activeQuery = query ?: return null
        val activeCounter = counter ?: return null

        if (pdh.PdhCollectQueryData(activeQuery) != ERROR_SUCCESS) {
            reset()
            return null
        }

        val size = IntByReference(0)
        val count = IntByReference(0)
        var status = pdh.PdhGetFormattedCounterArrayW(
            activeCounter,
            PDH_FMT_DOUBLE,
            size,
            count,
            null
        )
        if (status != PDH_MORE_DATA || size.value <= 0) {
            return null
        }

        val buffer = Memory(size.value.toLong())
        status = pdh.PdhGetFormattedCounterArrayW(
            activeCounter,
            PDH_FMT_DOUBLE,
            size,
            count,
            buffer
        )
        if (status != ERROR_SUCCESS) {
            return null
        }

        val itemSize = PdhFmtCounterValueItem().size()
        var total = 0.0
        for (index in 0 until count.value) {
            val item = Structure.newInstance(
                PdhFmtCounterValueItem::class.java,
                buffer.share(index.toLong() * itemSize)
            ) as PdhFmtCounterValueItem
            item.read()
            if (item.FmtValue.CStatus == 0) {
                total += item.FmtValue.doubleValue
            }
        }

        return total.toFloat().coerceIn(0f, 100f)
    }

    @Synchronized
    private fun ensureInitialized(): Boolean {
        if (query != null && counter != null) return true
        if (failed) return false

        return try {
            val pdh = Native.load("pdh", PdhLibrary::class.java, W32APIOptions.DEFAULT_OPTIONS)
            val queryRef = HANDLEByReference()
            if (pdh.PdhOpenQueryW(null, null, queryRef) != ERROR_SUCCESS) {
                failed = true
                return false
            }

            val counterRef = HANDLEByReference()
            val path = "\\GPU Engine(*)\\Utilization Percentage"
            if (pdh.PdhAddEnglishCounterW(queryRef.value, path, null, counterRef) != ERROR_SUCCESS) {
                pdh.PdhCloseQuery(queryRef.value)
                failed = true
                return false
            }

            library = pdh
            query = queryRef.value
            counter = counterRef.value
            // Prime the counter so the first displayed sample is meaningful.
            pdh.PdhCollectQueryData(queryRef.value)
            Thread.sleep(120)
            true
        } catch (_: Throwable) {
            failed = true
            false
        }
    }

    private fun reset() {
        val pdh = library
        val activeQuery = query
        if (pdh != null && activeQuery != null) {
            runCatching { pdh.PdhCloseQuery(activeQuery) }
        }
        query = null
        counter = null
    }
}
