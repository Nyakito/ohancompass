# OhanCompass

**A compass with a red needle and nothing in the way.** A smooth dot-matrix dial, true north, your coordinates, and a spirit level, all working offline. No internet.

<p align="center">
  <img src="docs/screenshots/compass.png" width="30%" alt="The dial and heading" />
  <img src="docs/screenshots/locked.png" width="30%" alt="A locked bearing, 70 degrees to the right" />
  <img src="docs/screenshots/calibrate.png" width="30%" alt="The calibration guide" />
</p>

**Status: Phase 1 is out.** [Download the latest release](https://github.com/Nyakito/ohancompass/releases/latest).

## How to use it

- Hold the phone flat, or stand it up: then the heading is where the back of the phone points.
- **Lock this bearing** remembers where you face. The dial then shows an arc to it and says how far to turn.
- If **Field** turns red, metal or a magnet nearby is pulling the needle. Step away from it.
- If **Accuracy** is low, tap it and draw a figure of eight with the phone.

## Roadmap

Each phase ships as its own release, and each item is ticked off as it lands.

### Phase 1: the compass

- [x] Dial that turns smoothly with the phone, from the rotation-vector sensor, with jitter filtered out.
- [x] Heading in big dot-matrix digits plus the direction (`NE 042°`).
- [x] A tick of haptics as you pass N, E, S and W.
- [x] Lock a bearing: tap to drop a marker, and the dial shows how far you are off it.
- [x] Calibration prompt when the sensor is unsure, with a figure-of-eight guide.
- [x] Magnetic field strength, so you can see when metal nearby is fooling it.
- [x] Keeps the screen on while it is open.

### Phase 2: where you are

- [ ] True north: corrects for magnetic declination using your location (GPS, offline).
- [ ] Coordinates in decimal or degrees-minutes-seconds, altitude and accuracy; tap to copy.
- [ ] Spirit level: a bubble for flat surfaces and a line level for edges.
- [ ] Sun and moon on the dial, with sunrise and sunset times.

### Phase 3: getting somewhere

- [ ] Save places and point to any of them, with live distance.
- [ ] Qibla direction.
- [ ] Clinometer for slopes and heights.
- [ ] Share your location as plain text or open it in OhanWeather.
- [ ] Quick Settings tile.

## Install

You need an Android phone with a compass sensor, running **Android 10 or newer**.

1. Download `OhanCompass-<version>.apk` from the [latest release](https://github.com/Nyakito/ohancompass/releases/latest) on your phone.
2. Open it, allow installs from your browser or file manager when Android asks, and tap **Install**.

## Privacy

OhanCompass has no internet permission. Location is used only on the phone, only while the app is open, and only after you allow it.

## Build

You need JDK 17 or newer and the Android SDK with platform 37.1.

```bash
./gradlew :core:test            # heading, filter and sun maths tests
./gradlew :app:installDebug     # to a phone connected by USB
./gradlew :app:assembleRelease  # app/build/outputs/apk/release/app-release.apk
```

The angle maths lives in `core/` as plain Kotlin (`HeadingFilter` smooths across north, `CardinalTicker` finds N/E/S/W crossings, `Lock` says which way to turn), tested without a phone. `Compass.kt` reads Android's rotation-vector sensor; the dial is a Compose canvas that redraws with each reading without recomposing.

## License

[GNU General Public License v3.0](LICENSE).
