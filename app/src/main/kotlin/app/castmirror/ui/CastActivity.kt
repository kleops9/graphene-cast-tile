package app.castmirror.ui

import android.Manifest
import android.app.Activity
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import app.castmirror.R
import app.castmirror.core.discovery.CastDevice
import app.castmirror.discovery.DeviceDiscovery
import app.castmirror.service.MirrorService
import app.castmirror.service.MirrorTileService
import app.castmirror.util.AppLog

/** The small window with the TVs. One tap on a TV, then Android's own question, then it casts. */
class CastActivity : Activity() {

    private lateinit var discovery: DeviceDiscovery
    private lateinit var deviceList: LinearLayout
    private lateinit var progress: View
    private lateinit var message: TextView
    private var chosen: CastDevice? = null

    private val main = Handler(Looper.getMainLooper())
    private val showHint = Runnable { message.setText(R.string.nothing_found) }
    private val discoveryListener = DeviceDiscovery.Listener { showDevices(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        discovery = DeviceDiscovery(this)
        if (MirrorService.isRunning) showCasting() else showSearch()
        if (savedInstanceState == null && intent.hasCategory(Intent.CATEGORY_LAUNCHER)) offerTile()
    }

    override fun onStart() {
        super.onStart()
        if (MirrorService.isRunning) return
        discovery.addListener(discoveryListener)
        discovery.start()
        main.postDelayed(showHint, HINT_DELAY_MS)
    }

    override fun onStop() {
        main.removeCallbacks(showHint)
        discovery.removeListener(discoveryListener)
        discovery.stop()
        super.onStop()
    }

    // ---- the window ---------------------------------------------------------------------------

    private fun showSearch() {
        val content = window(getString(R.string.choose_device))
        deviceList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(
            ScrollView(this).apply { addView(deviceList) },
            LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, 1f),
        )
        val searching = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(24), dp(12), dp(24), dp(12))
        }
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleSmall)
        message = TextView(this).apply {
            setText(R.string.searching)
            setPadding(dp(20), 0, 0, 0)
        }
        searching.addView(progress)
        searching.addView(message)
        content.addView(searching)
        content.addView(button(R.string.action_cancel) { finish() })
    }

    private fun showCasting() {
        val device = MirrorService.currentDevice
        val content = window(
            if (device == null) getString(R.string.status_streaming_generic)
            else getString(R.string.status_streaming, device)
        )
        content.addView(button(R.string.action_stop) {
            startService(MirrorService.stopIntent(this))
            finish()
        })
    }

    private fun showDevices(found: List<CastDevice>) {
        // Android and the app's own search can both report the same TV: show it once. Speakers
        // have no screen to cast to.
        val tvs = found
            .filter { it.hasVideoOutput() }
            .groupBy { it.instanceName }
            .map { (_, same) -> same.maxBy { it.txt.size } }
            .sortedBy { it.friendlyName.lowercase() }
        deviceList.removeAllViews()
        tvs.forEach { deviceList.addView(row(it)) }
        (progress.parent as View).visibility = if (tvs.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun row(device: CastDevice) = TextView(this).apply {
        text = device.friendlyName
        setTextAppearance(android.R.style.TextAppearance_DeviceDefault_Medium)
        val primary = TypedValue()
        theme.resolveAttribute(android.R.attr.textColorPrimary, primary, true)
        setTextColor(getColorStateList(primary.resourceId))
        gravity = Gravity.CENTER_VERTICAL
        minHeight = dp(56)
        setPadding(dp(24), dp(8), dp(24), dp(8))
        val icon = getDrawable(R.drawable.ic_cast)?.mutate()
        icon?.setTintList(textColors)
        setCompoundDrawablesRelativeWithIntrinsicBounds(icon, null, null, null)
        compoundDrawablePadding = dp(20)
        val highlight = TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackground, highlight, true)
        setBackgroundResource(highlight.resourceId)
        setOnClickListener {
            chosen = device
            askPermissions()
        }
    }

    private fun window(title: String): LinearLayout {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(20), 0, dp(8))
        }
        content.addView(TextView(this).apply {
            text = title
            setTextAppearance(android.R.style.TextAppearance_DeviceDefault_DialogWindowTitle)
            setPadding(dp(24), 0, dp(24), dp(12))
        })
        setContentView(content)
        return content
    }

    private fun button(text: Int, onClick: () -> Unit) =
        Button(this, null, android.R.attr.buttonBarButtonStyle).apply {
            setText(text)
            setOnClickListener { onClick() }
            layoutParams = LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                gravity = Gravity.END
                marginEnd = dp(16)
            }
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    // ---- starting -----------------------------------------------------------------------------

    /** Asks once for the sound and the notification. Casting works without them too. */
    private fun askPermissions() {
        val prefs = getPreferences(MODE_PRIVATE)
        val wanted = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        }.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (wanted.isEmpty() || prefs.getBoolean(ASKED_PERMISSIONS, false)) {
            askScreenCapture()
        } else {
            requestPermissions(wanted.toTypedArray(), REQUEST_PERMISSIONS)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_PERMISSIONS) return
        // Empty means that the question was interrupted, not answered.
        if (grantResults.isEmpty()) return
        getPreferences(MODE_PRIVATE).edit().putBoolean(ASKED_PERMISSIONS, true).apply()
        askScreenCapture()
    }

    private fun askScreenCapture() {
        val manager = getSystemService(MediaProjectionManager::class.java)
        val request = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // The whole screen, so Android doesn't ask to choose between that and one app.
            manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
        } else {
            manager.createScreenCaptureIntent()
        }
        @Suppress("DEPRECATION")
        startActivityForResult(request, REQUEST_CAPTURE)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode != REQUEST_CAPTURE) return
        val device = chosen
        if (resultCode != RESULT_OK || data == null || device == null) return
        startForegroundService(
            MirrorService.startIntent(
                context = this,
                host = device.host,
                port = device.port,
                deviceName = device.friendlyName,
                hasVideoOutput = device.hasVideoOutput(),
                resultCode = resultCode,
                resultData = data,
            )
        )
        finish()
    }

    /** The first time the app is opened from the app list, Android offers to add the tile. */
    private fun offerTile() {
        val prefs = getPreferences(MODE_PRIVATE)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || prefs.getBoolean(OFFERED_TILE, false)) return
        getSystemService(StatusBarManager::class.java).requestAddTileService(
            ComponentName(this, MirrorTileService::class.java),
            getString(R.string.app_name),
            Icon.createWithResource(this, R.drawable.ic_cast),
            mainExecutor,
        ) { result ->
            AppLog.i("tile: Android's answer to the request to add it: $result")
            if (result < StatusBarManager.TILE_ADD_REQUEST_ERROR_MISMATCHED_PACKAGE) {
                prefs.edit().putBoolean(OFFERED_TILE, true).apply()
            }
        }
    }

    private companion object {
        const val REQUEST_CAPTURE = 1
        const val REQUEST_PERMISSIONS = 2
        const val HINT_DELAY_MS = 8_000L
        const val ASKED_PERMISSIONS = "asked_permissions"
        const val OFFERED_TILE = "offered_tile"
    }
}
