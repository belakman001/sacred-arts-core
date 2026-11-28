# Sacred Arts Core

The pure-Java heart of the Sacred Arts mod — the rules, with no platform
attached.

Sacred Arts is a Cradle-inspired cultivation mod for Minecraft (Forge
1.20.1). The full mod lives in `belakman001/sacred-arts-v1`. This repo holds
only the **core**: the game logic as plain Java, written so it can run
anywhere — inside the mod, in a standalone game, or in a test harness.

## The split

- **Core (this repo):** pure Java. Stages, Paths, techniques, advancement
  rules, cycling math, strain, damage numbers. It never imports Forge,
  Minecraft, or any game engine. It talks to the outside world only through
  small interfaces in `com.sacredarts.core.api`.
- **Adapter (the mod repo):** the Forge code that plugs the core into
  Minecraft — capabilities, events, packets, entities, particles, GUIs,
  commands. The adapter implements the core's interfaces with Forge and
  translates both ways.

Why split it this way: the core is where the design lives, and it can be
built and checked headless, without launching Minecraft or spending a
metered agent's quota. The adapter is the only part that knows about
Minecraft.

## Rules for this repo

1. No `net.minecraft.*`, no `net.minecraftforge.*`, no engine imports.
   Pure JDK only.
2. The core never reaches into the game directly. Everything it needs from
   the world comes through an interface in `com.sacredarts.core.api`.
3. The design canon lives in `DESIGN.md` in the mod repo. The core
   implements it; it does not reinvent it.

## Layout

- `src/main/java/com/sacredarts/core/api/` — the seams: interfaces the
  adapter implements (world view, entity view, effects).
- `src/main/java/com/sacredarts/core/model/` — data: artist state, stages,
  Paths, techniques.
- `src/main/java/com/sacredarts/core/rules/` — logic: advancement,
  cycling, strain, combat math.
- `src/main/java/com/sacredarts/core/` — shared types (e.g. `Stage`).

## Building

Requires a JDK 17+. (Proven with Temurin 17.0.21.)

```sh
./compile.sh
```

That compiles everything under `src/` into `out/`. A Gradle build will
replace this if the core grows past a handful of files.

## Pilot

**Iron → Jade** (chosen Nov 28, 2026). The three options are designed at a
high level but need building out — see the design-session brief in the goal
workspace (`iron-to-jade-design-session.md`). The core grows one system at a
time; nothing lands here until its design is settled in `DESIGN.md`.
