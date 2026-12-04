# Engine Sound (Creta)

Engine Sound 1.2 from [xwtk/hmg_nemesis](https://github.com/xwtk/hmg_nemesis)
(the NEMESIS Engine Sound package, AGPL-3.0), built for the Hyundai Creta
Electric (India, SU2IEV, firmware 260430). The first commit is the unmodified
upstream 1.0 source (`Sources/engine_sound` at 1489990); upstream 1.2
(1467e54) is merged on top, and the Creta changes are in their own commits.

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
- **Underruns** (`audio/CabinTrack.java`): counted and logged every 10 s; 5 in
  10 s reopen the track once with a ~100 ms queue instead of upstream's ~60 ms
  (on this car the stream also goes through EQ Engine's 48 kHz path).
- **Level boost** (`synth/OutputStage.java`): the Level slider goes to 200%. Up to
  100% it turns the voice down, as upstream; above it is boost, up to +12 dB, through
  a peak compressor (8:1 above -3 dBFS) and a soft ceiling at 0.98 of full scale, so
  it doesn't clip. The car's volume still follows the navigation voice volume.
- **Package**: NEMESIS id `engine.sound.creta`, any firmware (`os=any`); tested on
  the Creta Electric (India) only.

The engine model, voices (V8, BAC Mono, Ferrari 458, BMW M1 Procar,
GT FUSION V8, Honda 3.2 V6) and the rest of the app are upstream's.

## Build

`HMGAPI_KEY=<key.p12> ./build-creta.sh` (Android SDK build-tools, smali 2.5.2):
runs upstream's host tests, builds `out/EngineSound.apk` and the NEMESIS package
`out/engine.sound.creta-<version>.zip`.

## Licence

AGPL-3.0, as upstream (`LICENSE`). Sharing the build means sharing this source.
