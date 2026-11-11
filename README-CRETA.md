# Engine Sound (Creta)

Engine Sound 1.0 from [xwtk/hmg_nemesis](https://github.com/xwtk/hmg_nemesis)
(`Sources/engine_sound`, commit 1489990, AGPL-3.0), built for the Hyundai Creta
Electric (India, SU2IEV, firmware 260430). The first commit is the unmodified
upstream source; the changes are in the commits after it.

## Changes

- **Audio mix** (`audio/NaviBus.java`): the car's alert mix keeps its own speaker
  position (the driver's side) and gets the same-mix priority. Upstream's
  front+rear position becomes speaker code 5 on this car (audio spec step 105)
  and plays nothing while the main audio stops; front (3) plays but stops the
  main audio too. Measured with a route test on the car, 11 Nov 2026. Forcing
  AV unmute is dropped (no effect here) and the volume popup is no longer hidden.
- **Manifest**: its own package (`dev.sirishant.enginesound.creta`) and start
  action, so it can't be confused with the store's Engine Sound; `GET_TASKS`,
  which these head units check in `Activity.finish()` (Back crashed upstream 1.0).
- **Package**: NEMESIS id `engine.sound.creta`, Creta firmware only.

The engine model, sounds and the rest of the app are upstream's.

## Build

`HMGAPI_KEY=<key.p12> ./build-creta.sh` (Android SDK build-tools, smali 2.5.2):
runs upstream's host tests, builds `out/EngineSound.apk` and the NEMESIS package
`out/engine.sound.creta-<version>.zip`.

## Licence

AGPL-3.0, as upstream (`LICENSE`). Sharing the build means sharing this source.
