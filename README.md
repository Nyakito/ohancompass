# OhanCompass

**A compass with a red needle and nothing in the way.** A smooth dot-matrix dial, true north, your coordinates, and a spirit level, all working offline. No internet.

> **Status: planning.** The roadmap below is the plan. Screenshots and the first download come with Phase 1.

## Roadmap

Each phase ships as its own release, and each item is ticked off as it lands.

### Phase 1: the compass

- [ ] Dial that turns smoothly with the phone, from the rotation-vector sensor, with jitter filtered out.
- [ ] Heading in big dot-matrix digits plus the direction (`NE 042°`).
- [ ] A tick of haptics as you pass N, E, S and W.
- [ ] Lock a bearing: tap to drop a marker, and the dial shows how far you are off it.
- [ ] Calibration prompt when the sensor is unsure, with a figure-of-eight guide.
- [ ] Magnetic field strength, so you can see when metal nearby is fooling it.
- [ ] Keeps the screen on while it is open.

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

## Privacy

OhanCompass has no internet permission. Location is used only on the phone, only while the app is open, and only after you allow it.

## Build

You need JDK 17 or newer and the Android SDK with platform 37.1.

```bash
./gradlew :core:test            # heading, filter and sun maths tests
./gradlew :app:installDebug     # to a phone connected by USB
```

## License

[GNU General Public License v3.0](LICENSE).
