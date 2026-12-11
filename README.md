# Gains

Gains is an Android workout logger that lives on the lock screen. While a workout runs, the card for the
current exercise shows what you lifted last time and lets you log a set, or nudge weight and reps, without
unlocking the phone. Exercises you have never done get a suggested starting weight from your own history.

It is the high-fidelity prototype of a human-centred design project (University of Helsinki, CSM13401
Human-Computer Interaction), built after two rounds of research: concept interviews on sketches and a
think-aloud test of interactive wireframes ([gym-log-prototype](https://github.com/pavlovus/gym-log-prototype)).

> **Status: spike.** This version only checks that the lock-screen card responds on real phones (Pixel,
> Samsung and others) before the full app is built.

## Stack

Kotlin · Jetpack Compose (Material 3) · foreground service with a custom-layout notification · JUnit.
minSdk 26, targetSdk 35.

## Build

```bash
./gradlew testDebugUnitTest   # unit tests
./gradlew assembleRelease     # app/build/outputs/apk/release/app-release.apk
```

The release build is signed with the debug key so testers can sideload it. It is not a store release.

## Licence

MIT, see [LICENSE](LICENSE).
