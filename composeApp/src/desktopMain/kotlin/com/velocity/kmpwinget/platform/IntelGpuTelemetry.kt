package com.velocity.kmpwinget.platform

import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure
import com.sun.jna.ptr.DoubleByReference
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.PointerByReference

/**
 * Minimal Intel Graphics Control Library (IGCL) bridge used for GPU temperature.
 *
 * IGCL is shipped as `ControlLib.dll` with Intel graphics drivers. The API is
 * initialized lazily and only queried while the System page is visible.
 */
object IntelGpuTelemetry {

    private const val CTL_SUCCESS = 0
    private const val CTL_INIT_FLAG_USE_LEVEL_ZERO = 1
    private const val CTL_MAKE_VERSION = (1 shl 16) or 1

    private interface ControlLib : Library {
        fun ctlInit(args: CtlInitArgs, out: PointerByReference): Int
        fun ctlClose(api: Pointer): Int
        fun ctlEnumerateDevices(api: Pointer, count: IntByReference, devices: Pointer?): Int
        fun ctlEnumTemperatureSensors(adapter: Pointer, count: IntByReference, sensors: Pointer?): Int
        fun ctlTemperatureGetState(sensor: Pointer, temperature: DoubleByReference): Int
    }

    @Structure.FieldOrder("Size", "Version", "AppVersion", "flags", "SupportedVersion", "ApplicationUID")
    class CtlInitArgs : Structure() {
        @JvmField var Size: Int = 0
        @JvmField var Version: Byte = 0
        @JvmField var AppVersion: Int = CTL_MAKE_VERSION
        @JvmField var flags: Int = CTL_INIT_FLAG_USE_LEVEL_ZERO
        @JvmField var SupportedVersion: Int = 0
        @JvmField var ApplicationUID: ByteArray = ByteArray(16)
    }

    private var library: ControlLib? = null
    private var apiHandle: Pointer? = null
    private var deviceHandles: List<Pointer> = emptyList()
    private var initializationFailed = false

    @Synchronized
    fun readTemperatureCelsius(): Int? {
        if (initializationFailed) return null
        if (!ensureInitialized()) return null

        val handles = deviceHandles
        if (handles.isEmpty()) return null

        var highest: Double? = null
        for (device in handles) {
            val sensors = enumerateSensors(device)
            for (sensor in sensors) {
                val value = DoubleByReference()
                val result = library?.ctlTemperatureGetState(sensor, value) ?: -1
                if (result == CTL_SUCCESS && value.value > 0.0) {
                    highest = maxOf(highest ?: value.value, value.value)
                }
            }
        }

        return highest?.toInt()?.takeIf { it in 1..150 }
    }

    @Synchronized
    private fun ensureInitialized(): Boolean {
        if (apiHandle != null) return true
        if (initializationFailed) return false

        return try {
            val control = Native.load("ControlLib", ControlLib::class.java)
            val out = PointerByReference()
            val args = CtlInitArgs()
            args.Size = args.size()
            args.write()
            val result = control.ctlInit(args, out)
            if (result != CTL_SUCCESS || out.value == null) {
                initializationFailed = true
                return false
            }

            val api = out.value
            val countRef = IntByReference(0)
            if (control.ctlEnumerateDevices(api, countRef, null) != CTL_SUCCESS || countRef.value <= 0) {
                control.ctlClose(api)
                initializationFailed = true
                return false
            }

            val count = countRef.value
            val memory = Memory((count.toLong()) * Native.POINTER_SIZE)
            if (control.ctlEnumerateDevices(api, countRef, memory) != CTL_SUCCESS) {
                control.ctlClose(api)
                initializationFailed = true
                return false
            }

            val devices = (0 until countRef.value).mapNotNull { index ->
                memory.getPointer(index.toLong() * Native.POINTER_SIZE)
            }

            library = control
            apiHandle = api
            deviceHandles = devices
            true
        } catch (_: Throwable) {
            initializationFailed = true
            false
        }
    }

    private fun enumerateSensors(device: Pointer): List<Pointer> {
        val control = library ?: return emptyList()
        val countRef = IntByReference(0)
        if (control.ctlEnumTemperatureSensors(device, countRef, null) != CTL_SUCCESS || countRef.value <= 0) {
            return emptyList()
        }

        val count = countRef.value
        val memory = Memory((count.toLong()) * Native.POINTER_SIZE)
        if (control.ctlEnumTemperatureSensors(device, countRef, memory) != CTL_SUCCESS) {
            return emptyList()
        }

        return (0 until countRef.value).mapNotNull { index ->
            memory.getPointer(index.toLong() * Native.POINTER_SIZE)
        }
    }
}
