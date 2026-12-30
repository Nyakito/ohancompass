# OhanCompass

**A compass with a red needle and nothing in the way.** A smooth dot-matrix dial, true north, your coordinates, the way to any place you save and the Qibla, a spirit level and a clinometer, all working offline. No internet.

<p align="center">
  <a href="https://github.com/Nyakito/ohancompass/releases/latest/download/OhanCompass.apk"><b>Download OhanCompass (APK)</b></a> · <a href="https://github.com/Nyakito/ohancompass/releases/latest">What's new</a>
</p>

<p align="center">
  <img src="docs/screenshots/compass.png" width="23%" alt="True north, the sun and moon on the dial, and your place" />
  <img src="docs/screenshots/locked.png" width="23%" alt="A locked bearing, and the moon" />
  <img src="docs/screenshots/level.png" width="23%" alt="The spirit level" />
  <img src="docs/screenshots/calibrate.png" width="23%" alt="The calibration guide" />
</p>
<p align="center">
  <img src="docs/screenshots/qibla.png" width="23%" alt="Pointing to the Qibla, with the distance and which way to turn" />
  <img src="docs/screenshots/goto.png" width="23%" alt="Go to: the Qibla and your saved places" />
  <img src="docs/screenshots/slope.png" width="23%" alt="The clinometer: slope, grade and height" />
  <img src="docs/screenshots/location.png" width="23%" alt="Your location: copy, share, or open the weather there" />
</p>

<sub>Screenshots use a made-up place.</sub>

**Status: all three phases are out.** [Download the latest release](https://github.com/Nyakito/ohancompass/releases/latest).

## How to use it

- Hold the phone flat, or stand it up: then the heading is where the back of the phone points.
- **Lock bearing** remembers where you face. The dial then shows an arc to it and says how far to turn.
- **Go to** points the dial at a place: the **Qibla** (the Kaaba in Mecca), or a place you saved. A ringed marker shows the way, and the line under the heading says how far it is and how far to turn. Tap **New place** to save where you stand (your car, a campsite), or type coordinates like `38.7139, -9.1335`. **Stop** ends it.
- If **Field** turns red, metal or a magnet nearby is pulling the needle. Step away from it.
- If **Accuracy** is low, tap it and draw a figure of eight with the phone.
- **True north** comes on once you allow location: tap the corner to switch between true and magnetic. It needs GPS only, no internet.
- On the dial, the **sun** is the white disc with rays and the **moon** shows its phase; both turn to faint rings below the horizon.
- Swipe the cards: **tap Location** to copy or share your coordinates (as text with a map link), or open the forecast there in **OhanWeather**. **Hold it** to switch between decimal and degrees-minutes-seconds.
- **Level**: lay the phone down for a bubble level, or stand it on an edge for a line level. On an uneven bench, **Set as level** first.
- **Slope**: lay the phone's long edge on a slope to read its angle, its grade in percent and "1 in n" for ramps. To measure a tree or a building, step back a known distance, set it with − and +, point the top edge at the top and tap **Hold**.
- **Quick Settings**: add the Compass tile to open it from anywhere. It shows where you're going.
- The sliders button opens **Settings**: pick the app's name (OhanCompass, Compass, Level or North), true or magnetic north, the coordinate style, and calibration.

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

- [x] True north: corrects for magnetic declination using your location (GPS, offline).
- [x] Coordinates in decimal or degrees-minutes-seconds, altitude and accuracy; tap to copy.
- [x] Spirit level: a bubble for flat surfaces and a line level for edges.
- [x] Sun and moon on the dial, with sunrise and sunset times.

### Phase 3: getting somewhere

- [x] Save places and point to any of them, with live distance.
- [x] Qibla direction.
- [x] Clinometer for slopes and heights.
- [x] Share your location as plain text or open it in OhanWeather.
- [x] Quick Settings tile.

## Install

You need an Android phone with a compass sensor, running **Android 10 or newer**.

1. On your phone, tap **[Download OhanCompass.apk](https://github.com/Nyakito/ohancompass/releases/latest/download/OhanCompass.apk)**. It's always the newest version.
2. Open it, allow installs from your browser or file manager when Android asks, and tap **Install**.

## Privacy

OhanCompass has no internet permission. Location is used only on the phone, only while the app is open, and only after you allow it. It leaves the phone only when you share it or open it in OhanWeather.

## Build

You need JDK 17 or newer and the Android SDK with platform 37.1.

```bash
./gradlew :core:test            # heading, level, sun, moon, coordinate, distance, Qibla and clinometer tests
./gradlew :app:installDebug     # to a phone connected by USB
./gradlew :app:assembleRelease  # app/build/outputs/apk/release/app-release.apk
```

The angle maths lives in `core/` as plain Kotlin (`HeadingFilter` smooths across north, `CardinalTicker` finds N/E/S/W crossings, `Lock` says which way to turn), tested without a phone. `Sky` works out the sun and moon from date and place (the low-precision formulas from Meeus's *Astronomical Algorithms*, checked against published values), and `Spirit` turns gravity into a bubble or a line level. `Earth` gives great-circle distances and bearings (the Qibla is checked against published bearings from London, Nairobi and New York), and `Clino` gives slopes and heights. True north uses Android's built-in world magnetic model, so it needs no network. `Compass.kt` reads Android's rotation-vector sensor; the dial is a Compose canvas that redraws with each reading without recomposing.

A debug build can show a made-up place instead of yours, for screenshots:

```bash
adb shell am start -n com.ohansoftwares.ohancompass/.MainActivity --ez demo true
```

## License

[GNU General Public License v3.0](LICENSE).
