# Guardians of Eras

A single-player tower defense game for Android. Hold the castle through 50 waves, from the first archers to laser towers. Play offline on 12 maps and choose from four [difficulty levels](docs/guide.md#enemies-and-difficulty), from Easy to Nightmare.

| Sun Temple | Battle | Skill tree |
|:---:|:---:|:---:|
| ![Two roads at the temple](docs/screenshots/temple.png) | ![Towers defending the castle](docs/screenshots/battle.png) | ![Five upgrades across three paths](docs/screenshots/skills.png) |

## Language

The game follows the primary system language. English is the default when that language is unsupported. Tap the globe on the [home screen](docs/screenshots/home.png) or [pause screen](docs/screenshots/pause.png) to [pick a language](docs/screenshots/languages.png). Choose **System default** to follow the device again.

| Available languages | Android language codes |
|---|---|
| English, Русский, Español, Deutsch | `en`, `ru`, `es`, `de` |
| Français, 简体中文, 日本語 | `fr`, `zh` (Simplified), `ja` |

Regional variants use their base language. Android 13 and later share the selection with the system’s per-app language settings. Older devices keep the choice in the game. Changing the language keeps your campaign and manual saves.

## Your first campaign

1. Open **Select map**, choose a difficulty and pick a [map](docs/screenshots/maps.png). Start with Valley for a single winding road.
2. Tap a free site marked **+** and choose a tower. A Trapper slows the group, letting an Onager deal 50% extra damage.
3. Check **Scout** before starting each wave. Choose an optional objective or inspect the enemy lanes. During combat, you can issue one order per wave.
4. New ages unlock at waves 5, 9 and 13. Select a tower and open **Ages** to change its weapon without losing skills. Spend up to five upgrades across area damage, slowing and piercing.

[Maps, towers and wave guide](docs/guide.md) · [Artwork and 3D rendering](docs/art.md)

## Saving a game

Each map and difficulty has an autosave and an independent manual save. Open the pause menu or the home screen during a campaign.

- **Save** records the current state, including enemies already on the road. Confirm before overwriting a different save.
- **Continue** resumes the current campaign.
- **Start over** returns to wave 1 on this map and difficulty. The [confirmation screen](docs/screenshots/restart.png) tells you whether a manual save will remain.
- **Load** restores the manual save, replacing current progress. To load another campaign, select its map and difficulty first.

## Build and test

The game requires Android 8.0 or later and OpenGL ES 3.0. Use JDK 25 and Android SDK Platform 37 to build it. Open the project root in Android Studio and select the `app` module. For the command line, set `JAVA_HOME` and either `ANDROID_HOME` or `sdk.dir` in your local `local.properties`.

**Windows PowerShell**

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

**Linux and macOS**

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

The first build downloads dependencies. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Run `:app:installDebug` to install it on a connected device, or `:app:connectedDebugAndroidTest` to run the device tests.

## Project layout

- [Battle simulation](app/src/main/java/com/example/tower_game/Battle.kt) handles movement, combat and rewards. [Campaign](app/src/main/java/com/example/tower_game/Campaign.kt) defines wave rules and difficulty.
- [Arsenal](app/src/main/java/com/example/tower_game/Arsenal.kt) and [training](app/src/main/java/com/example/tower_game/Training.kt) handle weapons, age transitions and skills.
- [GameView](app/src/main/java/com/example/tower_game/GameView.kt) handles input and the game loop. [ManualSave](app/src/main/java/com/example/tower_game/ManualSave.kt) stores independent snapshots.
- [Language selection](app/src/main/java/com/example/tower_game/Language.kt) uses [English resources](app/src/main/res/values/strings.xml) and six localized resource directories. [Language tests](app/src/test/java/com/example/tower_game/LanguageTest.kt) check language fallback, reward migration and formatting placeholders.
- [Diorama](app/src/main/java/com/example/tower_game/Diorama.kt) renders the 3D scene. [GameAudioStream](app/src/main/java/com/example/tower_game/GameAudioStream.kt) mixes sound effects and handles audio recovery.
