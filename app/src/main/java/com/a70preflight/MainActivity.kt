package com.a70preflight

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.IBinder
import android.graphics.Typeface
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import rikka.shizuku.Shizuku
import java.util.concurrent.Executors

class MainActivity : Activity() {
    companion object {
        private const val REQUEST_CODE = 7104
    }

    private val executor = Executors.newSingleThreadExecutor()
    @Volatile private var service: IRootService? = null
    private var serviceBound = false
    private var bindingService = false
    private var userServiceArgs: Shizuku.UserServiceArgs? = null

    private lateinit var statusView: TextView
    private lateinit var outputView: TextView
    private lateinit var runButton: Button
    private lateinit var outputScroll: ScrollView

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        runOnUiThread { connectShizuku() }
    }
    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        service = null
        serviceBound = false
        bindingService = false
        runOnUiThread {
            runButton.isEnabled = false
            setStatus("Shizuku disconnected")
        }
    }
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == REQUEST_CODE && grantResult == PackageManager.PERMISSION_GRANTED) {
            bindUserService()
        } else if (requestCode == REQUEST_CODE) {
            setStatus("Shizuku permission denied")
        }
    }
    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = IRootService.Stub.asInterface(binder)
            serviceBound = true
            bindingService = false
            val uid = try { service?.getUid() ?: -1 } catch (_: Throwable) { -1 }
            append("Shizuku UserService connected; UID=$uid")
            runButton.isEnabled = uid == 2000
            setStatus(if (uid == 2000) "Ready for read-only device checks" else "Unexpected Shizuku UID: $uid")
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            serviceBound = false
            bindingService = false
            runButton.isEnabled = false
            setStatus("Shizuku UserService disconnected")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        connectShizuku()
    }

    private fun buildUi() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(18))
        }
        page.addView(TextView(this).apply {
            text = "A70 DXD2 Device Preflight"
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
        })
        page.addView(TextView(this).apply {
            text = "Read-only checks for SM-A705FN · Android 11 · A705FNXXU5DXD2"
            textSize = 13f
        })
        statusView = TextView(this).apply {
            text = "Waiting for Shizuku"
            textSize = 14f
            setPadding(0, dp(10), 0, dp(10))
        }
        page.addView(statusView)
        page.addView(button("Connect Shizuku") { connectShizuku() })
        runButton = button("Run device preflight") { runPreflight() }
        runButton.isEnabled = false
        page.addView(runButton)
        page.addView(button("Copy report") {
            val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("A70 device preflight", outputView.text))
            Toast.makeText(this, "Report copied", Toast.LENGTH_SHORT).show()
        })
        page.addView(TextView(this).apply {
            text = "Report"
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(12), 0, dp(5))
        })
        outputScroll = ScrollView(this)
        outputView = TextView(this).apply {
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setBackgroundColor(0xff101820.toInt())
            setTextColor(0xffe6edf3.toInt())
            minHeight = dp(220)
        }
        outputScroll.addView(outputView)
        page.addView(outputScroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(280)
        ))
        page.addView(TextView(this).apply {
            text = "Read-only diagnostics only. This app does not obtain root, exploit the kernel, change SELinux, or modify device settings."
            textSize = 12f
            setPadding(0, dp(10), 0, 0)
        })
        val outer = ScrollView(this)
        outer.addView(page)
        setContentView(outer)
    }

    private fun button(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            gravity = Gravity.CENTER
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(5) }
        }

    private fun connectShizuku() {
        try {
            if (!Shizuku.pingBinder()) {
                setStatus("Start Shizuku Next with wireless debugging")
                return
            }
            if (Shizuku.isPreV11() || Shizuku.getVersion() < 10) {
                setStatus("Shizuku API is too old for UserService")
                return
            }
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(REQUEST_CODE)
                return
            }
            bindUserService()
        } catch (t: Throwable) {
            append("Shizuku connection error: ${t.message ?: t.javaClass.simpleName}")
            setStatus("Shizuku unavailable")
        }
    }

    private fun bindUserService() {
        if (serviceBound || bindingService || service != null) return
        bindingService = true
        try {
            val args = Shizuku.UserServiceArgs(
                ComponentName(BuildConfig.APPLICATION_ID, RootService::class.java.name)
            ).daemon(false).processNameSuffix("preflight").debuggable(BuildConfig.DEBUG)
                .version(BuildConfig.VERSION_CODE)
            userServiceArgs = args
            Shizuku.bindUserService(args, serviceConnection)
            setStatus("Binding Shizuku UserService")
        } catch (t: Throwable) {
            bindingService = false
            append("UserService bind failed: ${t.message ?: t.javaClass.simpleName}")
            setStatus("Could not bind Shizuku UserService")
        }
    }

    private fun runPreflight() {
        val current = service ?: return setStatus("Connect Shizuku first")
        runButton.isEnabled = false
        setStatus("Running read-only device checks")
        executor.execute {
            try {
                val report = current.preflight()
                runOnUiThread {
                    outputView.text = report
                    outputScroll.post { outputScroll.fullScroll(ScrollView.FOCUS_DOWN) }
                    runButton.isEnabled = service != null
                    setStatus(if (report.contains("PROFILE=PASS") && report.contains("UID=PASS")) {
                        "Exact DXD2 profile and Shizuku UID confirmed"
                    } else {
                        "Checks completed; review failed or unavailable fields"
                    })
                }
            } catch (t: Throwable) {
                runOnUiThread {
                    append("Preflight failed: ${t.message ?: t.javaClass.simpleName}")
                    runButton.isEnabled = service != null
                    setStatus("Preflight failed")
                }
            }
        }
    }

    private fun append(message: String) {
        runOnUiThread {
            outputView.append(message + "\n")
            outputScroll.post { outputScroll.fullScroll(ScrollView.FOCUS_DOWN) }
        }
    }

    private fun setStatus(message: String) {
        runOnUiThread { statusView.text = message }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        if (serviceBound && userServiceArgs != null) {
            try {
                Shizuku.unbindUserService(userServiceArgs!!, serviceConnection, true)
            } catch (_: Throwable) {
            }
        }
        executor.shutdownNow()
        super.onDestroy()
    }
}
