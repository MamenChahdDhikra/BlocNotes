# BlocNotes

[![Android CI](https://github.com/MamenChahdDhikra/BlocNotes/actions/workflows/android-ci.yml/badge.svg)](https://github.com/MamenChahdDhikra/BlocNotes/actions/workflows/android-ci.yml)
[![Release](https://img.shields.io/github/v/release/MamenChahdDhikra/BlocNotes)](https://github.com/MamenChahdDhikra/BlocNotes/releases)

A professional Android notes app built with **Kotlin** and **Jetpack Compose**, following the **Bloc/MVI** architecture (Unidirectional Data Flow).

![BlocNotes screenshot](docs/screenshot.png)

## Features

- Create / edit / delete notes
- Instant search across title and content
- Pin and archive notes
- Categories: Personal · Work · Study · Ideas
- 6 custom colors per note
- Persistent local storage via **Room** (offline-first)
- Responsive Material 3 grid UI
- Cloud sync layer ready to plug in (`CloudSyncDataSource` → **Firebase Firestore**)

## Architecture (Bloc Pattern)

```
UI (Compose) ──Event──> Bloc ──reduce──> State ──> UI
                              │
                              └──> Repository ──> Room DB
                                                   └──> Firestore (sync)
```

- `NotesBloc` — manages the notes list (search, category, archive, pin, delete)
- `EditorBloc` — manages the note editor draft state (save, delete, dismiss)
- `NotesReducer` / `EditorReducer` — pure, unit-testable functions
- `NoteRepository` — single data source interface; Room is the source of truth,
  Firestore syncs in the background (last-write-wins by `updatedAt`)

## Tech Stack

Kotlin · Jetpack Compose · Material 3 · Room · Navigation Compose ·
Kotlinx Coroutines · Firebase Firestore · Gradle Kotlin DSL · JUnit4

## Getting Started

```bash
./gradlew assembleDebug      # build APK
./gradlew testDebugUnitTest  # run unit tests
./gradlew installDebug       # install on a connected device/emulator
```

Requires Android SDK (compileSdk 35) — path configured in `local.properties`.
Firebase config is provided via `app/google-services.json`; Firestore rules
are in `firestore.rules` (deploy with `firebase deploy --only firestore:rules`).

## Tests

7 unit tests covering:

- Search / category / archive filtering
- Pin-first then recency sorting
- Reducer state transitions
- Bloc ↔ Repository integration (pin / delete / emission)

Result: **7/7 passing** — see `app/build/reports/tests/testDebugUnitTest/index.html`
