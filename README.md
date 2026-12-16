# Gains

Gains is an Android workout logger that lives on the lock screen. While a workout runs, the card for the
current exercise shows what you lifted last time and lets you log a set, nudge weight and reps, or switch
exercise without unlocking the phone. For an exercise you have never done, it suggests a starting weight
from a similar exercise in your own history and shows how it got there.

It is the high-fidelity prototype of a human-centred design project (University of Helsinki, CSM13401
Human-Computer Interaction). Two earlier rounds shaped it: concept interviews on sketches, then a
think-aloud test of interactive wireframes ([gym-log-prototype](https://github.com/pavlovus/gym-log-prototype)).
This version is used in an unmoderated field test: two lifters, two real workouts each.

## What it does

- **Plans.** Build a workout from a library of ~45 exercises or your own; set sets and an optional start weight.
- **Lock-screen card.** A foreground-service notification with a custom layout: today's sets with ✓, last time as
  a quiet reference line, − / + for weight and reps, ✓ Log, Switch and End. Finishing an exercise announces the next.
- **Switch without unlocking.** Up to three choices on the card: exercises still to do today, exercises you have done
  for the same muscle, then new ones with a suggested weight. "More…" opens the full list in the app.
- **Starting-weight suggestion.** Source set × capacity ratio of the two exercises (equipment × compound/isolation),
  per side where needed, rounded to the weight step, and rounded down on a low-energy day. It is a declared heuristic,
  framed on the card as "start here, adjust after set 1".
- **History.** Raw weight × reps per session with a change chip ("+2 reps", "+2.5 kg, +1 set") and a low-energy tag.
- **Field-test logging.** Taps (card or app, locked or not), screen on/off and unlock times, and three questions after
  each workout. Everything stays on the phone until the participant shares a JSON export.

## Architecture

```
domain/   pure Kotlin: models, exercise library, Suggestions, Progress, WorkoutReducer (state machine)
data/     Room (plans, custom exercises, sessions, sets, events), ActiveWorkoutStore (JSON file),
          WorkoutEngine (single entry point for both surfaces), Exporter
card/     WorkoutCardService (foreground service), CardRenderer (RemoteViews), CardText (shared wording)
ui/       Jetpack Compose screens and navigation
```

The lock-screen card and the app screen dispatch the same `WorkoutAction`s through `WorkoutEngine`, which saves every
change to disk at once, so the two surfaces cannot disagree and a set logged from the lock screen survives the process
being killed. The workout logic is a pure reducer and is unit-tested without Android.

## Stack

Kotlin · Jetpack Compose (Material 3) · Navigation Compose · Room + KSP · kotlinx.serialization · JUnit.
minSdk 26, targetSdk 35. No DI framework: a small manual container is enough at this size.

## Build

```bash
./gradlew testDebugUnitTest   # unit tests
./gradlew assembleRelease     # app/build/outputs/apk/release/app-release.apk
```

The release build is signed with the debug key so testers can sideload it. It is not a store release.

## Phone setup

The card is a notification, so it needs notification permission, lock-screen notifications with content shown
(on Samsung: Lock screen notifications → Cards and Show content) and an unrestricted battery setting. The app's
"Lock-screen setup" screen walks through these.

## Licence

MIT, see [LICENSE](LICENSE).
