<p align="center">
  <img src="docs/images/icon.png" width="140" alt="The app icon: Kettle King, a grinning kettlebell with a crown">
</p>

<h1 align="center">Rep Raid</h1>

<p align="center">
  <b>Your workout is a boss fight.</b><br>
  Do squats or push-ups in front of your phone. The camera counts every rep, and better form hits the boss harder.
</p>

<p align="center">
  <img alt="Android 9 or newer" src="https://img.shields.io/badge/Android-9%2B-5B2A9D">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7A42C8">
  <img alt="Works offline" src="https://img.shields.io/badge/works-offline-F2A92B">
</p>

<p align="center">
  <img src="docs/images/rep-raid.gif" width="300" alt="From the welcome screen to a won fight against Snooze Slime">
</p>

> The GIF and the screenshots come from the app's real screens. The skeleton is a real recorded set of squats. On a phone, you see yourself behind it, like in a mirror.

## What it does

- **Counts squats and push-ups by itself.** You put the phone down, step back and start. No buttons during the fight.
- **Scores the form of every rep** from 0 to 100 and says what to do better: "Go lower", "Keep your chest up", "Keep your body straight" or "Go down slower".
- **Turns reps into punches.** Your hero squats when you squat, and hits when you finish a rep.
- **Has three bosses.** The two bigger ones fight back, each in its own way.
- **Keeps your progress:** levels for legs and arms, a list of past fights, and a victory card you can save as an image.
- **Pauses when you walk away** and goes on when you come back.
- **Works offline and keeps your video private.** See [Privacy](#privacy).

## Screenshots

| Welcome | Choose your hero | Home | Pick your attack |
|:---:|:---:|:---:|:---:|
| <img src="docs/images/welcome.png" width="190" alt="Welcome screen with three steps"> | <img src="docs/images/choose-hero.png" width="190" alt="Choosing between two heroes"> | <img src="docs/images/home.png" width="190" alt="Home with the hero, the levels and the next boss"> | <img src="docs/images/set-up.png" width="190" alt="Squats or push-ups, and how to place the phone"> |
| **Bosses** | **Fight** | **Victory** | **Victory card** |
| <img src="docs/images/bosses.png" width="190" alt="The list of bosses"> | <img src="docs/images/fight.png" width="190" alt="A critical hit against Snooze Slime"> | <img src="docs/images/victory.png" width="190" alt="Victory with reps, form score and best combo"> | <img src="docs/images/victory-card.png" width="190" alt="The card that can be saved as an image"> |

## The bosses

| | Boss | Health | How it fights back |
|:---:|---|:---:|---|
| <img src="docs/images/boss-snooze-slime.png" width="130" alt="Snooze Slime"> | **Snooze Slime** | 500 | It doesn't. It is far too sleepy, so it's a good first fight. |
| <img src="docs/images/boss-couch-golem.png" width="130" alt="Couch Golem"> | **Couch Golem** | 750 | Slams down and breaks your combo after a weak rep. If you rest for 6 seconds, it eats popcorn and gets up to 20 health back. |
| <img src="docs/images/boss-kettle-king.png" width="130" alt="Kettle King"> | **Kettle King** | 1,000 | Breaks your combo with his chain after a weak rep. At half health he shakes the ground and gets iron skin: for 5 reps, only critical hits do full damage. |

<p align="center">
  <img src="docs/images/kettle-king.gif" width="480" alt="Kettle King swings his chain, gets iron skin and is beaten">
</p>

## How a fight works

1. Lean the phone upright, about 2 meters away. On a chair or table for squats, on the floor for push-ups.
2. Once your whole body is in view, it counts down from 3.
3. Every rep is one hit. How hard it hits depends on your form:

| Form score | Hit | Damage |
|:---:|---|:---:|
| 85 to 100 | Critical | 20 |
| 60 to 84 | Normal | 10 |
| 0 to 59 | Weak | 5 |

Critical hits in a row build a **combo**. Each one adds 10% damage, up to 50%, and any other hit ends it. So 18 clean reps beat Snooze Slime, 26 beat Couch Golem if you don't take long breaks, and 34 beat Kettle King.

A won fight gives **100 XP plus your form score**. Squats level up your legs, push-ups your arms.

## Install it

You need a phone with Android 9 or newer and a front camera.

1. Download the APK from the [releases page](https://github.com/dhafer123/repraid/releases).
2. Open it on your phone. Android may ask you to allow installing apps from your browser or file manager.
3. Allow the camera when the app asks for it.

## Privacy

- The video is looked at on the phone, picture by picture, and never saved.
- The app has no internet permission, so it can't send anything.
- Only the results of won fights and your settings are saved. If you use Android's own backup, they can be part of it.

## How it's built

```mermaid
flowchart LR
    A[Front camera<br>CameraX] --> B[33 body points<br>MediaPipe]
    B --> C[Joint angles<br>and rep counter]
    C --> D[Form score<br>0 to 100]
    D --> E[Fight rules<br>damage, combo, boss moves]
    E --> F[Screen, sound<br>and vibration]
    E --> G[(Won fights<br>Room)]
```

- **Finding the body:** MediaPipe's Pose Landmarker finds 33 points in each picture, on the phone. When it's busy, older pictures are skipped, so the app never lags behind you.
- **Counting:** a squat counts when the knees bend below 115° and straighten above 140° again. For push-ups it's the height of the shoulders above the hands.
- **Scoring:** up to 70 points for depth, 20 for posture and 10 for going down in control.
- **Fighting:** the rules are plain Kotlin without any Android code. Bosses are plain data, so a new one needs no new screen.

| What | With |
|---|---|
| Language and UI | Kotlin, Jetpack Compose, Navigation 3 |
| Camera and body tracking | CameraX, MediaPipe Tasks Vision |
| Saving | Room |
| Dependency injection | Hilt |
| Tests | JUnit, Robolectric, Compose UI tests |

### Where to find things

Everything is in `app/src/main/java/com/dhafer/repraid/`:

| Folder | What's inside |
|---|---|
| `camera` | The camera, its permission, and the fight screen |
| `pose` | Body points, joint angles and the skeleton |
| `reps` | Counting, form scores and the countdown |
| `fight` | Fight rules, bosses, animations and effects |
| `bosses`, `hero`, `home`, `setup`, `welcome` | The screens around the fight |
| `history`, `levels`, `card` | Past fights, XP and the victory card |
| `sound`, `ui`, `di` | Music and sounds, shared UI pieces, Hilt modules |

## Build it yourself

You need a version of Android Studio that supports Android Gradle Plugin 9.5, and the Android SDK 37.

```bash
git clone https://github.com/dhafer123/repraid.git
cd repraid
./gradlew :app:installDebug        # puts "Rep Raid debug" on a connected phone
./gradlew :app:testDebugUnitTest   # runs all tests, without a phone or emulator
```

On Windows, write `.\gradlew` instead of `./gradlew`. The body tracking needs a real camera, so a phone works better than an emulator.

More than 300 tests run on the computer. Some of them replay real sets of squats, saved as body points without any video, and check that every rep is counted.

## Credits

- **Idea and app:** [Dhafer](https://github.com/dhafer123)
- **Characters:** made with an AI image generator, then cut and cleaned up for the game
- **Music and sounds:** generated with code for this game, so there are no samples
- **Font:** [Barlow Condensed](https://github.com/jpt/barlow) by Jeremy Tribby, under the [SIL Open Font License](app/src/main/assets/licenses/BarlowCondensed-OFL.txt)
- **Body tracking:** [MediaPipe](https://github.com/google-ai-edge/mediapipe) by Google, under the Apache License 2.0
