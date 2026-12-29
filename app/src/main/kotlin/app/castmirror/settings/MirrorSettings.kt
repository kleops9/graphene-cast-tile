package app.castmirror.settings

import app.castmirror.core.cast.streaming.messages.Resolution

/** The fixed settings. There's nothing to configure in the app. */
object MirrorSettings {
    /** The TV's picture. It stays landscape, and the phone's screen is fitted into it. */
    val RESOLUTION = Resolution(1920, 1080)
    const val FRAME_RATE = 60
    const val VIDEO_CODEC = "h264"

    /** An upper limit: the app lowers it by itself when the Wi-Fi is bad. */
    const val VIDEO_BITRATE_BPS = 6_000_000
    const val AUDIO_BITRATE_BPS = 128_000

    /** A lost frame spoils the picture until the next key frame, so send one every second. */
    const val KEY_FRAME_INTERVAL_SECONDS = 1

    /** The framing that Chromecasts expect for AAC sound. */
    const val AAC_ADTS = true
}
