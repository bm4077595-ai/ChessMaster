# ChessMaster (Phase 1)

A premium, fully offline chess app for Android: Kotlin, Jetpack Compose, Material 3.
Phase 1 delivers complete chess rules and local two-player play on one device.

> **Build status:** verified on GitHub Actions on 2026-12-15. The Kotlin chess-core unit tests passed and
> `:app:assembleDebug` completed successfully. A debug APK was uploaded as the
> `ChessMaster-debug-apk` workflow artifact. This verifies compilation and packaging; installation and gameplay
> still need to be checked on a physical Android device.

## Features

- Interactive board (tap a piece, then a highlighted square), legal-move dots, capture rings, last-move and check highlights
- Complete rules: legal movement, check, checkmate, stalemate, castling, en passant, promotion (piece chooser)
- Draws: stalemate, insufficient material, fivefold repetition and 75-move rule (automatic); threefold repetition and
  50-move rule (claimable); draw by agreement; resignation
- Move history in standard algebraic notation (SAN, with disambiguation, `+`, `#`, `O-O`, `=Q`)
- Undo (also withdraws a resignation or claimed draw), restart, flip board, optional auto-rotate
- Captured pieces and material advantage for each side
- App theme (system/light/dark) and five board themes (three light, two dark); preferences stored locally
- Portrait and landscape layouts. No `INTERNET` permission is declared.

## Requirements

- JDK 17 (JDK 21 also works), Android SDK with platform 34 (set `ANDROID_HOME` or `local.properties` `sdk.dir=...`)
- Android 8.0+ (API 26) device or emulator

## Build and test

```sh
./gradlew :chess-core:test        # rules unit tests (pure JVM, no Android SDK needed)
./gradlew :app:assembleDebug      # APK at app/build/outputs/apk/debug/app-debug.apk
```

**About the Gradle Wrapper:** the binary `gradle-wrapper.jar` could not be generated offline, so `./gradlew` here is a
bootstrap script: it downloads Gradle 8.7 (needs `curl`/`wget` and `unzip`) and runs it. To produce the official wrapper,
run once: `./gradlew wrapper --gradle-version 8.7` and commit the generated files. On Windows install Gradle 8.7+ and use
`gradle ...`, or use WSL.

## Install

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
Or copy the APK to the phone, open it, and allow installs from that source.

## GitHub Actions

`.github/workflows/build-debug-apk.yml` runs the unit tests, builds the debug APK and uploads it (and the test report) as
workflow artifacts. It installs Gradle itself, so it works without the wrapper jar.

## Architecture

| Module | Purpose | Status |
|---|---|---|
| `:chess-core` | Pure-Kotlin rules, FEN, SAN, game state, draw logic. No Android dependencies. | Implemented + tested |
| `:app` | Compose UI, ViewModel, settings. | Implemented |
| `:engine-api` | `ChessEngine` contract for an offline UCI engine (Stockfish). | Interfaces only |
| `:analysis-api` | Move classification and game analysis contracts. | Interfaces only |
| `:academy-api` | Mentor/lesson contracts and planned roster names. | Interfaces only |
| `:puzzles-api` | Puzzle repository contract. | Interfaces only |
| `:history-api` | Game record, statistics and repository contracts. | Interfaces only |

The `*-api` modules contain only contracts so later phases can plug in without touching the rules or UI. The app does not
depend on them yet and exposes no UI for them in Phase 1. They exchange FEN and UCI strings, so they are independent of
`:chess-core`. `Notation.fromUci` and `Fen` are the bridge for engine integration.

### Mentor roster (future)
Planned names: Witty_Alien, GothamChess, Magnus Carlsen, Hikaru Nakamura, and others to be selected. These are listed only
to record scope. ChessMaster is **not affiliated with or endorsed by** any of them, and any future mentor content must be
original or properly licensed; no copyrighted videos, courses, text or likenesses will be reproduced.

## Known limitations (Phase 1)

- Moves are made by tapping; drag-and-drop is not implemented.
- Pieces are drawn with Unicode chess glyphs, so their look depends on the device font.
- The game is not saved across process death (rotation is fine). Persistent history belongs to a later phase.
- No clocks, no PGN export, no computer opponent (all later phases).


## Crownfall feature work
- Offline minimax opponent with three difficulty levels.
- Saved active games and AI match statistics.
- Daily mate-in-one and tactical practice puzzles.
