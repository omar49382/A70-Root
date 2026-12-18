package com.a70preflight

import android.system.Os
import java.io.File

class RootService : IRootService.Stub() {
    companion object {
        private const val expectedFingerprint = "samsung/a70qxx/a70q:11/RP1A.200720.012/A705FNXXU5DXD2:user/release-keys"
        private const val expectedKernel = "4.14.190-24363203-abA705FNXXU5DXD2"
    }

    override fun getUid(): Int = Os.getuid()

    @Synchronized
    override fun preflight(): String {
        val uid = Os.getuid()
        val fingerprint = prop("ro.build.fingerprint")
        val kernel = command("/system/bin/uname", "-r")
        val device = prop("ro.product.device")
        val product = prop("ro.product.name")
        val sdk = prop("ro.build.version.sdk")
        val abi = prop("ro.product.cpu.abi")
        val bootloader = prop("ro.bootloader")
        val verifiedBoot = prop("ro.boot.verifiedbootstate")
        val flashLocked = prop("ro.boot.flash.locked")
        val enforce = readFile("/sys/fs/selinux/enforce")
        val perfParanoid = readFile("/proc/sys/kernel/perf_event_paranoid")
        val corePattern = readFile("/proc/sys/kernel/core_pattern")
        val selinuxContext = readFile("/proc/self/attr/current")
        val tmpWritable = File("/data/local/tmp").canWrite()
        val helperStatus = linkedMapOf(
            "GETPROP" to command("/system/bin/getprop", "ro.build.version.sdk").isNotBlank(),
            "UNAME" to command("/system/bin/toybox", "uname", "-r").isNotBlank(),
            "ID" to command("/system/bin/toybox", "id").contains("uid="),
            "CAT" to command("/system/bin/toybox", "cat", "/proc/version").contains("Linux version"),
            "LOGCAT" to File("/system/bin/logcat").canExecute()
        )
        val helpersOk = helperStatus.values.all { it }
        val profilePassed = fingerprint == expectedFingerprint &&
            kernel == expectedKernel &&
            device == "a70q" &&
            product == "a70qxx" &&
            sdk == "30" &&
            abi == "arm64-v8a"
        val environmentPassed = tmpWritable && helpersOk

        return buildString {
            appendLine("PROFILE=${if (profilePassed) "PASS" else "FAIL"}")
            appendLine("UID=${if (uid == 2000) "PASS" else "FAIL"} value=$uid expected=2000")
            appendLine("FINGERPRINT=$fingerprint")
            appendLine("KERNEL=$kernel")
            appendLine("DEVICE=$device")
            appendLine("PRODUCT=$product")
            appendLine("SDK=$sdk")
            appendLine("ABI=$abi")
            appendLine("BOOTLOADER=$bootloader")
            appendLine("VERIFIED_BOOT=$verifiedBoot")
            appendLine("FLASH_LOCKED=$flashLocked")
            appendLine("SELINUX_ENFORCE=$enforce")
            appendLine("SELINUX_CONTEXT=$selinuxContext")
            appendLine("PERF_EVENT_PARANOID=$perfParanoid")
            appendLine("CORE_PATTERN=$corePattern")
            appendLine("TMP_WRITABLE=${if (tmpWritable) "PASS" else "FAIL"}")
            appendLine("HELPERS=${if (helpersOk) "PASS" else "FAIL"}")
            appendLine("ENVIRONMENT=${if (environmentPassed) "PASS" else "FAIL"}")
            for ((name, available) in helperStatus) appendLine("$name=${if (available) "PASS" else "FAIL"}")
        }.trim()
    }

    override fun exit() {
        destroy()
    }

    override fun destroy() {
        System.exit(0)
    }

    private fun prop(name: String): String = command("/system/bin/getprop", name)

    private fun command(vararg args: String): String {
        return try {
            val process = ProcessBuilder(*args).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            if (process.waitFor() == 0) output.trim() else ""
        } catch (_: Throwable) {
            ""
        }
    }

    private fun readFile(path: String): String {
        return try {
            val value = File(path).readText().replace("\u0000", "").trim()
            if (value.isEmpty()) "<empty>" else value
        } catch (t: Throwable) {
            "<unavailable:${t.javaClass.simpleName}>"
        }
    }
}
