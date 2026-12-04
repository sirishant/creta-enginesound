# Engine Sound (Creta)

Engine Sound 1.2 from [xwtk/hmg_nemesis](https://github.com/xwtk/hmg_nemesis)
(the NEMESIS Engine Sound package, AGPL-3.0), changed so it plays on the Hyundai
Creta Electric (India, SU2IEV; tested on firmware 260430 and 260902) without
stopping Android Auto audio. The first commit is the unmodified upstream 1.0
source (`Sources/engine_sound` at 1489990); upstream 1.2 (1467e54) is merged on
top, and the Creta changes are in their own commits.

**Status: works, but not maintained.** It is shared for Gen5W owners whose stock
Engine Sound is silent or mutes Android Auto. Issues and pull requests are
welcome, but there are no plans to develop it further.

## Install

Download `engine.sound.creta-<version>.zip` from
[Releases](../../releases). On a USB drive, put it in `packages/` and add a
`NEMESIS.data` at the root of the drive:

```ini
[nemesis]
version=1.0
type=install
path=packages/engine.sound.creta-1.0.5.zip
```

Plug the drive in with NEMESIS installed; it installs the package. Open
**Engine Sound (Creta)**, turn it on, pick a voice and set the level.

The package installs on any Gen5W firmware, but it has only been tested on the
Creta Electric. On another car the speaker side or the mix may differ.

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

## Known issues

- **Quiet.** Its loudness follows the car's navigation voice volume. Raise Level
  above 100% (boost), or turn up the navigation voice volume.
- **Plays on the driver's side only.** The car's front+rear position is silent
  on the Creta, so the default position is used.
- **Log noise when the car is off.** Upstream's service closes the alert mix on
  every 50 ms poll while stopped, logging "alert mix closed" each time. Harmless.

## Build

`HMGAPI_KEY=<key.p12> SMALI=<smali-2.5.2.jar> ./build-creta.sh` (Android SDK
build-tools and platform, JDK, Python 3; the key is any PKCS#12 keystore with its
password in a `.pass` file beside it): runs upstream's host tests, builds
`out/EngineSound.apk` and the NEMESIS package `out/engine.sound.creta-<version>.zip`.

## Credits

[xwtk](https://github.com/xwtk/hmg_nemesis) for NEMESIS and Engine Sound. The
level boost follows the output gain and limiter idea in
[N Active Sound Studio](https://github.com/L3V3L-Z3R0/N-Active-Sound-Studio); its
code is not used here.

## Licence

AGPL-3.0, as upstream (`LICENSE`). Sharing the build means sharing this source.
