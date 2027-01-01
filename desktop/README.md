# Rhythm for Windows

A desktop version of the Rhythm Android player: lossless playback and word-by-word lyrics.

    npm install
    npm run setup    # once
    npm start        # run
    npm test         # unit tests
    npm run e2e      # drives the real app with a separate profile
    npm run dist     # builds dist/Rhythm-Setup-<version>.exe

`npm run setup` copies the shared fonts, icon and AutoEQ data from the Android app and downloads a pinned, checksum-verified mpv build.
Needs Windows 10 or later and Node.js 22 or later.

| File | Role |
| --- | --- |
| `src/main/engine.js` | Controls mpv, exclusive mode, equalizer |
| `src/main/player.js` | Queue, repeat, shuffle, sleep timer, listening history |
| `src/main/library.js` | Folder scanning, tags, artwork |
| `src/main/lyrics.js`, `lyrics-parse.js` | Finding, matching and parsing lyrics |
| `src/renderer/` | Interface |

Shortcuts: Space play/pause, arrows seek, Ctrl+arrows previous/next and volume, L lyrics, F full-screen lyrics, Q queue, O output, H like, Ctrl+F search, Esc back.
