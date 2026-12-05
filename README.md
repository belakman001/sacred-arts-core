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

**Iron → Jade — implemented (Dec 4, 2026).** The three advancement
methods are now in the core as a state machine (`rules/IronToJade`):
CONDENSE (max Iron level 20, full madra, 20s internal cycle), PILL
(any Iron level, stage only, 1-minute green-particle window for the
20s cycle), CONTRACT (Jade+ beast, aura must match the Path; a pathless
pure artist takes the Path matching the beast's aura, and a Sylvan
River Seed keeps them on a pure Path). Shared spiral effects (nausea,
darkness, blindness, slowness) and completion effect (night vision,
2 minutes) are modeled; Jade grants Jade Sight and a spiraling core,
pool 60 → 80, cap 20 → 25 (from `Stage`, not hardcoded).

Also implemented:
- `model/PathRegistry` — all 11 launch Paths with affinities, Goldsigns
  (flagged as proposal where DESIGN.md says so), techniques, and perks
  (Aspect Shift, Emerald Wings, Copper Sight, Ore Sense).
- `model/Aura` / `model/MadraType` — the 12 aura types (no pure ambient
  aura; pure madra is a madra type, not an aura) and the madra types
  scales are typed by.
- `rules/ScaleDrops` — Remnant scale drop table (max 1–12 by stage),
  25/50/25 roll, "some" ≈ 2/3 of max, Copper edge case, and the Jade
  pill scale rule (4 matching, pure scales work for anyone).
- `rules/BeastStages` — sacred beast stage weights (total exactly 100%)
  and the Jade-or-higher contract minimum.
- `Verify` — headless main (`com.sacredarts.core.Verify`) asserting the
  invariants above. Run `./compile.sh`, then
  `java -cp out com.sacredarts.core.Verify`.

Still open (DECISION NEEDED markers in code — Kaleb to rule):
- Rounding for "some" = 2/3 of max when the max isn't divisible by 3
  (e.g. Iron, max 2). Provisional: floor.
- What happens if the pill's 1-minute window runs out before the 20s
  of cycling are done (expiry currently = failed attempt, no advancement).
- Whether the Purge gate still holds for an early pill below level 20
  (currently assumed yes).
- Which Path a pathless artist takes when bonding a beast whose aura is
  shared by several Paths (currently requires an explicit choice).
- Self-compression scale method (exact method TBD in DESIGN.md).
