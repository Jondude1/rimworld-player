# RimWorld Player

An Android app that lets **Hermes on Athena** play your RimWorld colony in **RimDroid**, on the same phone, while you watch.

When RimWorld is open with a colony loaded, the app looks at the colony every 45 seconds (you can change this), asks Hermes what to do, checks Hermes's answer against a list of fair moves, and carries out the moves in the game. A small panel floats over the game showing what Hermes is thinking and each move it made. Hermes's thought also shows as a line of text right inside RimWorld.

## Set it up once

1. **RimDroid:** have RimWorld running in RimDroid as usual.
2. **Mods:** in RimDroid's mod screen, add **Harmony** and **RIMAPI version 1.12** (from the Steam Workshop or GitHub, `IlyaChichkov/RIMAPI`, tag `v1.12.0`). Turn both on, Harmony first. RIMAPI 2.0 and later only work on RimWorld 1.7, so use 1.12 for RimWorld 1.5 or 1.6.
3. **Hermes:** Athena's Hermes API server must be running, and your phone must be on Tailscale. The app uses the same address ATLAS uses, `http://100.67.98.121:8642/v1`.
4. **RimWorld Player:** install the APK from the newest release. Open it and, under Settings, paste the Hermes API key (the same key ATLAS gets from the hub).
5. Tap **Check the game** and **Check Hermes** in the setup list, then **Allow the panel** and **Allow notifications**.

## Play

- Tap **Play RimWorld with Hermes**, or long-press the app icon and pick **Play with Hermes**. It starts Hermes and opens RimDroid.
- Load a colony. Once the game answers, Hermes starts taking turns.
- Use the floating panel or the notification to **Pause** or **Stop**. Drag the panel by its title; tap the title to fold it.
- Write what you'd like Hermes to aim for under **Goals** (for example, "a stone base before winter").
- The app's log shows every turn, each move, whether it worked, and Hermes's reason.

## What Hermes can and can't do

Hermes plays fairly, through the same orders you'd give with your fingers:

- game speed (paused, normal, fast, superfast)
- work priorities and colonist schedules
- choosing research
- adding bills at work tables
- marking areas to mine, harvest, hunt or deconstruct
- placing blueprints for walls, buildings and floors (colonists still have to build them)
- growing zones and stockpiles
- tending the wounded and bed rest
- unforbidding items
- pointing the camera at a colonist (off by default)

The app refuses everything else, even if Hermes asks for it: spawning items, editing pawns, dev mode, triggering events, drop pods, changing weather or goodwill, instant building, loading or quitting games. At most 8 moves a turn, and areas are at most 40 by 40 cells.

## The RimWorld guide

Hermes has a playbook on how to play RimWorld, in `app/src/main/assets/rimworld_guide.md`. It covers the first day, each stage of a colony, food and farming, building, power, work priorities, schedules, research order, raids and defence, other events, mood, health, temperature, storage, crafting, animals and emergencies, plus what Hermes can't do so it tells you instead.

Hermes only reads it when it needs to. Each turn it sees a one-line index of the sections. When it's unsure or meets something new, it asks for up to 3 sections by name, the app sends just those, and Hermes then makes its moves in the same turn. The log and the panel show "Read the guide: …" whenever it looks something up. To change the advice, edit that file; the next release ships it.

## Updates

The app updates itself. Each change merged to `main` is built by GitHub Actions and published as a release. The app checks for a new release when you open it and shows an **Update** banner. Settings also has **Check for updates**.

## How it's built

- `game/RimApi.kt` talks to the RIMAPI mod at `http://127.0.0.1:8765`.
- `game/Moves.kt` is the list of allowed moves and the checks on each.
- `brain/` sends the colony to Hermes's OpenAI-style `/chat/completions` endpoint and reads back a JSON plan. `brain/Guide.kt` serves the playbook sections Hermes asks for.
- `pilot/` runs the turns in a foreground service and keeps the log.
- `overlay/Panel.kt` is the floating panel over the game.
- `update/Updater.kt` is the self-updater.

The tests in `app/src/test` cover the move checks, the replies from Hermes, the requests sent to the game, the guide lookups and a whole turn.
