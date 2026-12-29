package app.castmirror.util

import android.util.Log

/** Writes to Android's log (`adb logcat -s CastTile`). */
object AppLog {
    private const val TAG = "CastTile"

    fun i(message: String) {
        Log.i(TAG, message)
    }

    fun w(message: String, error: Throwable? = null) {
        Log.w(TAG, message, error)
    }
}
