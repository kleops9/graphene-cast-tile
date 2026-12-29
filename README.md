# Cast screen

A quick settings tile that casts your Android screen and sound to a Chromecast. It works on **GrapheneOS** and
doesn't need Google Play services or Google Home.

On GrapheneOS, the built-in Cast tile can't find a Chromecast, because that needs Google Play services with
system rights. This app speaks to the Chromecast itself.

## Use

1. Download the APK from the [latest release](https://github.com/kleops9/graphene-cast-tile/releases/latest)
   and install it.
2. Open **Cast screen** and tap **Add tile**.
3. Tap the tile, choose your TV and confirm Android's question. Tap the tile again to stop.

Sound needs the microphone permission: Android asks for it to capture what other apps play. The microphone itself
isn't used. Without the permission, you get the picture only.

There are no settings: it casts in 1080p, up to 60 fps. There are no ads, no tracking and no account.

## Good to know

- Tested on a Pixel 10 Pro XL with GrapheneOS (Android 17) and a Chromecast. It should run on Android 10 or later.
- Use it only on Wi-Fi that you trust. The app doesn't check that the TV is a genuine Chromecast.
- Everything on your screen is cast, including notifications.
- Some apps block being captured. Protected video, such as Netflix, will probably stay black.

## Build

    ./gradlew :core:coreTest :app:assembleRelease

You need JDK 21 and the Android SDK (platform 35).

## Credits

The streaming code comes from [CastMirror](https://github.com/indigane/android-screen-to-chromecast) 0.3.0. This
app replaces its interface with a tile and a list of TVs. The license is [MIT No Attribution](LICENSE). Parts of the
streaming code derive from Google's Open Screen and Chromium, under the
[BSD 3-Clause license](THIRD_PARTY_LICENSES).

This is an independent project. It isn't affiliated with or endorsed by GrapheneOS or Google. Chromecast and
Google Cast are trademarks of Google LLC.
