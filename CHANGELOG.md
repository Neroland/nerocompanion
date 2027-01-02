# Changelog

All notable changes to **NeroCompanion** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.18.0] - 2027-01-02

### Added

- The **Robot Workshop** for NeroColonies 2.0.0 and later: a garage with a robot's face in three levels. Its Mechanic mends
  companions and iron golems with the colony's iron, and its Charging Pads run on the colony's shared power.

### Changed

- Requires Neroland Core 1.44.0.
- Builds against NeroColonies 2.0.0, Nerospace 2.26.0, NeroEconomy 0.17.0, NeroFactions 0.17.0 and NeoForge
  26.4.1.9-beta on Minecraft 26.4.1.

### Fixed

- For contributors: `tools/launch.py`, which the Run, Debug and Server tasks use, also starts on Python 3.8.

## [0.17.1] - 2026-12-30

### Fixed

- Pressing the Squad screen key on a server without NeroCompanion no longer crashes the game on NeoForge.
- Crash reports no longer blame NeroCompanion when another mod stops the game from loading.

### Changed

- Requires Neroland Core 1.41.1.
- Builds against NeroEconomy 0.16.0, NeroSpace 2.25.0, NeroFactions 0.16.0, NeroColonies 1.12.0, NeroLogistics 0.21.0,
  NeroSecurity 0.19.0, NeoForge 21.1.269 and the latest Forge versions.

## [0.17.0] - 2026-12-28

### Changed

- The Charging Pad, Companion Bay, Hand Crank Charger and Squad Beacon have new, slightly brighter shading. Every block keeps its own colours.
  The Charging Pad's lit ring, the Companion Bay's status lights and the Hand Crank Charger's contact light are unchanged.
- Requires Neroland Core 1.39.2.
- For contributors: block textures are finished by `tools/neroland_style.py` (`--check` verifies them).
- For contributors: the Run, Debug and Server tasks in the workspace now build the Neroland mods they need before the game
  starts, through `tools/launch.py`, and the Fabric jars Gradle asks for whichever loader you start. They also cover
  Minecraft 26.4.1.

## [0.16.0] - 2026-12-27

### Added

- **Squads.** Group your companions into up to three squads, each with a callsign and a colour. Go, Hold, Stand down and
  Recall work on the whole squad, and a squad takes one line on the companion strip. Press N for the Squad screen.
- **Orders.** Give a squad up to eight orders such as "Cargo full: Unload" or "Battery < 20%: Go home". Companions read
  them from the top and follow the first that fits. Orders only use what a companion can already do.
- **Hand-over.** A Carry Bot fetches the load of a Mining Bot in its squad, so the miner keeps digging. A Repair Bot mends
  squad mates before your gear.
- **Order Card.** Copy a squad's orders to a card, keep it or give it to a friend.
- **Squad Beacon.** Raises the companion limit from four to six near it.
- NeroLink: a `squads` section and a `squad` action (Go, Hold, Stand down).
- Server settings under `squads.`; `squads.enabled=false` switches the feature off.
- The gallery and the demo exhibit show the Squad Beacon and a written Order Card.

### Changed

- Updated the Neroland build plugins to 0.6.3.

## [0.15.1] - 2026-12-26

### Changed

- Requires Neroland Core 1.38.1.
- Updated the Neroland build plugins to 0.6.2.
- Builds against NeroEconomy 0.15.0, Nerospace 2.23.0, NeroFactions 0.15.0, NeroColonies 1.9.0, NeroLogistics 0.19.0,
  NeroSecurity 0.17.0 and NeoForge 26.4.1.7-beta.

### Fixed

- Companions no longer have white outlines around their eyes and lights on Minecraft 1.21.9 and newer, and their glow
  shows their state again: amber or red eyes on a low charge, dim lights when asleep and a slow pulse while charging.
- Crash reports no longer blame NeroCompanion for another mod's broken mixin.

## [0.15.0] - 2026-12-24

### Added

- A NeroCompanion exhibit in Neroland Core's demo world (Singleplayer, Nero Mods Demo) on Minecraft 26.3 and newer: all
  seven companions on Charging Pads, a stand of skins and hats, a powered Companion Bay and Hand Crank Charger, and a
  barrel stocked to deploy your own, each with a short sign.

### Changed

- Requires Neroland Core 1.37.3.
- Updated the Neroland build plugins to 0.6.1.
- Builds against NeroEconomy 0.14.1, Nerospace 2.21.0, NeroFactions 0.13.0, NeroColonies 1.7.1, NeroLogistics 0.16.0 and
  NeroSecurity 0.16.0.

### Fixed

- The creative inventory no longer crashes when a Forge client joins a server without NeroCompanion.

## [0.14.1] - 2026-12-24

### Fixed

- Forge 26.4 and 26.4.1: the game no longer crashes on launch with "missing corresponding provider registration" for
  one of this mod's particles.
- **Forge 26.4 and 26.4.1:** the Capsule and Scrap Egg show their icons again instead of the missing-model cube.

### Changed

- Crash reports name two tags differently (`mc_side` and `build`), because Sentry reserves the old names. They carry
  the same values as before.
- Requires Neroland Core 1.37.1.
- Dependencies: NeoForge 26.4.1.5-beta, Forge 1.20.6-50.2.17, 1.21.1-52.1.22, 1.21.11-61.2.6, 26.1.2-64.1.8,
  26.2-65.1.10, 26.3-66.1.13 and 26.4.1-68.0.2, Fabric API 0.170.0 for 26.3 and 0.170.1 for 26.4.1, NeroEconomy 0.14.0, NeroColonies 1.7.0, NeroFactions 0.13.0,
  NeroLogistics 0.16.0, NeroSecurity 0.16.0, Nerospace 2.21.0.
- Rewritten store page description: shorter, current, with a first-hour guide.

## [0.14.0] - 2026-12-20

### Added

- Minecraft 26.4.1 on NeoForge, Fabric and Forge.

### Changed

- The Minecraft 26.4 builds now declare 26.4 only; 26.4.1 has its own builds.
- Requires Neroland Core 1.37.0.
- Updated NeoForge for 26.4 to 26.4.0.34-beta and Forge for 26.4 to 26.4-67.0.8.
- Updated the Neroland build plugins to 0.6.0.

## [0.13.2] - 2026-12-17

### Added

- Gallery images in `art/gallery/`, taken by the new `captureGallery` Gradle task (a Fabric 26.4 client game test that
  builds the gallery scene and saves 1920x1080 screenshots; see `art/gallery/README.md`).

### Changed

- Builds against Neroland Core 1.35.2, NeroEconomy 0.13.2, Nerospace 2.19.3, NeroFactions 0.12.3, NeroColonies 1.5.2, NeroLogistics 0.15.1, NeroSecurity 0.15.3. Neroland Core 1.35.2 or newer is now required.

## [0.13.1] - 2026-12-14

### Changed

- Build: Gradle 9.9.4 and the Neroland convention plugins 0.5.0 (Stonecutter 0.10.1, Fabric Loom 1.20.2,
  ForgeGradle 7.0.42).
- Dependencies: NeoForge 26.4.0.31-beta, Forge 26.2-65.1.8, Fabric API 0.155.5+26.1.2, Fabric API 0.161.2+26.2, Fabric
  API 0.169.4+26.3, Fabric API 0.169.4+26.4, Neroland Core 1.35.1, NeroColonies 1.5.0, NeroLogistics 0.15.0,
  NeroSecurity 0.15.1, Nerospace 2.19.0, Sentry 8.68.0.
- CI: every GitHub Action now follows its latest major tag, so fixes and minor updates arrive without a change here.
- Tooling: markdownlint 0.42.2 for the local Gradle helper server.

## [0.13.0] - 2026-12-12

### Added

- Hovering an empty chip slot on the **Companion screen** now lists the chips that companion accepts, grouped by
  category (stat, capability, cosmetic), in the same style as the upgrade-slot hints across the Neroland mods.
  The Scrapling's slot lists only the cosmetic chips.

### Changed

- Requires Neroland Core 1.35.0.
- Dependencies: NeoForge 26.4.0.24-beta, Forge 26.4-67.0.4, NeroColonies 1.4.0, NeroEconomy 0.13.1,
  NeroLogistics 0.14.1, NeroSecurity 0.14.0, NeroSpace 2.17.1.

## [0.12.4] - 2026-12-11

### Changed

- The Blank Chip is now called the **Blank Companion Chip**, so its name no longer clashes with NeroArcade's own
  Blank Chip. Only the English name changed: the item id, its recipe and every recipe that uses it are the same,
  so existing items and worlds are unaffected. The wiki uses the new name.
- Dependencies: Neroland Core 1.32.1, NeroColonies 1.3.4, NeroFactions 0.12.2, NeroSecurity 0.13.2, NeroSpace 2.15.2.
- Build: the main development target is now Minecraft 26.4 (settings plugin 0.4.0); older lines are backports.

## [0.12.3] - 2026-12-11

### Fixed

- NeoForge 26.4: the game no longer crashes at startup on current NeoForge 26.4 builds. NeoForge renamed its HUD
  layer classes (gui layers became hud layers) during the 26.4 beta, and the companion HUD strip was registered
  through the old name.

### Changed

- Dependencies: NeoForge 26.4.0.16-beta, Forge 26.4-67.0.2, NeroColonies 1.3.2, NeroEconomy 0.12.1, NeroFactions 0.12.1, NeroLogistics 0.13.2, NeroSecurity 0.13.1, NeroSpace 2.15.1.

## [0.12.2] - 2026-12-10

### Fixed

- Minecraft 26.4: creating or loading a world no longer stops on "Preparing for world creation". Minecraft 26.4
  accepts only its own command argument types, and this mod's commands used Brigadier's text and number arguments,
  which crashed the command setup. They now use Neroland Core's `CommandArguments`, which picks the right type for
  each Minecraft version; the commands work as before.
  Tab completion goes through `CommandArguments.suggest` too, since 26.4 also rejects Brigadier's own suggestion
  providers.

### Changed

- Dependencies: Neroland Core 1.32.0, NeroEconomy 0.12.0, NeroColonies 1.3.0, NeroFactions 0.12.0, NeroLogistics 0.13.0, NeroSecurity 0.13.0, NeroSpace 2.14.0.
- Store page: the NeroLink app is out of beta, so the description now links to the app instead of the beta sign-up.

## [0.12.1] - 2026-12-10

### Changed


### Fixed

- Crash reporting could crash the game: when another mod logged an error whose exception chain loops back on
  itself, the log listener followed the loop until the stack overflowed and the log call threw. It now walks each
  chain once, stops after 64 exceptions, and never lets its own failure reach the code that was logging.
- The check that skips other mods' mixin failures stops after 32 causes, so a looping cause chain cannot hang it.

### Changed

- Dependencies: Neroland Core 1.31.1.

## [0.12.0] - 2026-12-08

### Added

- Minecraft 26.4 on NeoForge, Fabric and Forge.
- The code is updated for the Minecraft 26.4 API (block sound sets, menu slot sections, the new screen, command permission and client registry calls).

### Changed

- Dependencies: Forge 26.4-67.0.0, NeoForge 26.4.0.4-beta, Fabric API 0.169.3+26.4, Neroland Core 1.31.0, Forge 26.2-65.1.7, Forge 26.3-66.1.11, JEI 29.54.0.123 (26.1.2), JEI 31.25.0.136
  (26.3), NeroColonies 1.2.0, NeroEconomy 0.11.0, NeroLogistics 0.12.0, NeroSecurity 0.12.0, Nerospace 2.13.0, the
  Neroland convention plugins 0.3.0.

## [0.11.0] - 2026-12-05

### Added

- Battery range on the map (Neroland Core 1.27.0 map API): a map mod such as NeroMaps can draw how far your
  active companion with the lowest charge in your dimension can still travel on its battery: charge left divided by
  its drain for what it is doing now, times its travel speed (its own speed, capped at your walking pace, since a
  following companion keeps beside you). The warning starts at the low-battery level; your own Bays and Charging
  Pads (the ones your companions call home or are parked in) are the places to recharge, the four nearest listed.
  The range is labelled with the companion's type, never its name.
- Located alerts: when a companion is lost (destroyed, or unseen long enough to count as stranded) or runs low on
  battery, its owner's map pins the spot, beside the existing app alert. The pin clears when the companion is found
  or reclaimed, or once it is charged again (or recalled or parked). Only the owner gets it, and nothing is stored.
- Marker cards: clicking one of your companions on the map shows its row of the link module's `roster` section
  (type, charge, mode, bond level). The `roster` section takes an optional `companion` parameter for this (one of
  your own companion ids; anyone else's gives an empty list). The schema version stays 1.
- Create compatibility (optional data, loaded only when Create is installed): the Companion Bay is tagged
  `create:non_movable`. The recovery ledger records parked companions by their Bay's position, so a contraption
  may no longer carry a Bay and its parked companions away from that record. See the wiki page
  *Create compatibility*.

### Changed

- The companion strip keeps its place in Neroland Core's shared HUD notification stack: while it sits in the
  top-left or top-right corner, other Nero mods' notifications stack below it instead of over it.
- Requires Neroland Core 1.28.0 (the map API additions arrived in 1.27.0).
- Dependencies: the optional sibling APIs move to their latest releases (NeroColonies 1.0.0, NeroEconomy 0.10.0,
  NeroFactions 0.10.3, NeroLogistics 0.11.0, NeroSecurity 0.11.0, Nerospace 2.11.0); build pins updated to the
  newest NeoForge, Forge and Fabric API patch builds on each Minecraft line.

## [0.10.2] - 2026-12-03

### Changed

- Build: the Gradle scripts use neroland-gradle 0.2.0. Maven Central dependencies are fetched through Google's
  mirror first, so release builds stall less often when Maven Central is slow (`-Pneroland.centralMirror=false`
  turns the mirror off).
- Build: the shared plugins now know which JEI Fabric artifacts exist for each Minecraft line, so the
  `jei_fabric_<mc>=false` overrides in `gradle.properties` are gone.
- The GitHub wiki copy of each page now opens with a link to the same page on nerolandmc.net (wiki publish workflow only; the mod is unchanged).

## [0.10.1] - 2026-12-02

### Changed

- Build: the Gradle scripts now use the shared Neroland convention plugins (`za.co.neroland.*` from
  [neroland-gradle](https://github.com/Neroland/neroland-gradle)), so they hold only what NeroCompanion does
  differently.

### Fixed

- The 26.x jars now declare an upper Minecraft bound (for example `[26.3,26.4)` on NeoForge, `>=26.3 <26.4` on
  Fabric), so they no longer claim to load on newer Minecraft versions they were never built for.
- Forge: the bundled Sentry is the same version (8.64.0) the mod compiles against instead of 8.45.0.
- Forge 1.20-1.20.4: the jar manifest now names the mixin config (with its refmap), as Forge before 1.20.5
  expects.
- Fabric 1.20.6: the build compiles against JEI's common API only, since JEI publishes no Fabric intermediary
  artifacts for that line.

## [0.10.0]

### Added

- Minecraft 1.21.3, 26.1 and 26.1.1 on Fabric, Forge and NeoForge.
- Minecraft 1.20.2 and 1.20.3 on NeoForge (20.2.93 and 20.3.8-beta).

### Fixed

- Build: a comment-only root `build.gradle.kts` is back so Dependabot's Gradle updates work again; Gradle never
  evaluates it.

## [0.9.1] - 2026-12-01

### Changed

- Build: every Gradle script is now Kotlin DSL (`settings.gradle.kts`, `stonecutter.gradle.kts` and each loader's
  `build.gradle.kts`). The conversion is one to one: the jars, their contents and the build tasks are unchanged. The
  unused root `build.gradle` is gone.

## [0.9.0] - 2026-11-28

### Added

- **Suit Tender Chip** (Blank Chip + iron chestplate), a new capability chip. While you are online, in the same
  dimension and within 32 blocks of the companion (the server's `throttleDistance`), it tops up the powered
  chestplate you are wearing from the companion's own battery, a trickle of up to 400 FE a second. It works with any
  chestplate that stores Neroland energy, only ever touches your chest slot, and only adds energy: nothing about
  you is written onto the item. The companion keeps 20 % more than its low-battery level for itself, so tending
  never sends it home or to sleep, and it stops while the companion is asleep.

### Fixed

- Companions now use up battery while idle and working, as designed. Before this fix their battery never ran down, so expect to recharge them at a Pad, Bay or Hand Crank.

## [0.8.1]

- Fabric supports Minecraft 1.20 through 1.20.6. Forge supports 1.20 through 1.20.4 and 1.20.6. NeoForge supports 1.20.4 through 1.20.6, with the Forge jar for legacy NeoForge 1.20.1.
- Use the matching Neroland Core build. Minecraft 1.20.x builds require Core 1.23.0 or newer, and NeoForge 1.20.5 requires Core 1.24.0 or newer. Both require Core below 2.0.

## [0.8.0] - 2026-11-22

### Added

- NeroCompanion's data now appears in Neroland Core's `/neroland data exportme` (Core 1.20.1): the same document as `/nscomp export`, delivered by Core instead of written to a file.
- Companions respect land claims from any claims mod registered with Neroland Core: before a bot breaks, places or opens a block for you, Core's claim checks must let you interact there. With no claims mod installed nothing changes.
- With NeroLogistics installed, carry and mining bots bound to a terminal or conduit (not only a drive bay) now unload into that item network.

### Changed

- Requires Neroland Core **1.20.1** or later.
- NeroSecurity and NeroLogistics support now uses their public APIs (`SecurityAccess`, `NeroLogisticsStorage`) instead of their internal classes, so it no longer breaks when their internals change. Needs NeroSecurity **0.7.2** / NeroLogistics **0.7.6** or later when installed; older versions are refused at load.

### Fixed

- Error reports no longer go missing when another mod also uses Sentry: NeroCompanion now has its own Sentry client instead of the shared global one, which the last mod to start used to take over.

## [0.7.2] - 2026-11-26

### Added

- New player milestone `nerocompanion:bond_max`, opened when one of your companions reaches the top bond level, and a **Soulbound** quest in the Companion Log chapter that reads it (the chapter now has 15 quests). NeroTrophies can award a trophy from it. Only the owner's UUID goes into Core's progression store, as for the other milestones.

## [0.7.1] - 2026-11-21

### Changed

- Hovering a gauge now shows what it is, how much, and the rate.

- Transitioning to stable versions: the alpha/beta label is dropped from the version number, so this release is **0.7.1** (previously 0.7.1-beta.1). Nothing else changes with the version label.

## [0.7.1-beta.1] - 2026-11-16

Your companions and Bays on a Neroland map. Requires **Neroland Core 1.19.0**.

### Added

- Two map layers through Neroland Core's map API, both shown only to the owner: `nerocompanion:companions`
  (companions out in the world where they stand, or where they were last seen if out of range, and lost
  companions at their last-known spot) and `nerocompanion:home_bays` (the Bays your companions are parked in or
  call home, numbered as in the NeroLink app). Positions are read on each request and not stored. Salvage has
  no position and is not on the map.

### Dependencies

- Updated Neroland Core from 1.17.4 to 1.19.0 (map API).
- Updated NeroEconomy from 0.5.0-beta.1 to 0.5.1-beta.1.
- Updated NeroColonies from 0.6.1-beta.1 to 0.8.0-beta.1.
- Updated NeroFactions from 0.7.0-beta.1 to 0.7.0-beta.2.
- Updated Nerospace from 2.0.0-beta.1 to 2.2.0.
- Updated Fabric Loader from 0.19.5 to 0.20.1.
- Updated Fabric API (Minecraft 1.21.1) from 0.116.17+1.21.1 to 0.116.18+1.21.1.
- Updated Fabric API (Minecraft 26.3) from 0.162.0+26.3 to 0.166.2+26.3.
- Updated NeoForge (Minecraft 1.21.1) from 21.1.265 to 21.1.266.
- Updated NeoForge (Minecraft 26.1.2) from 26.1.2.116 to 26.1.2.126.
- Updated NeoForge (Minecraft 26.2) from 26.2.0.90 to 26.2.0.93.
- Updated NeoForge (Minecraft 26.3) from 26.3.0.76 to 26.3.0.103.
- Updated Forge (Minecraft 1.21.1) from 1.21.1-52.1.20 to 1.21.1-52.1.21.
- Updated Forge (Minecraft 1.21.11) from 1.21.11-61.2.4 to 1.21.11-61.2.5.
- Updated Forge (Minecraft 26.1.2) from 26.1.2-64.1.4 to 26.1.2-64.1.6.
- Updated Forge (Minecraft 26.2) from 26.2-65.1.4 to 26.2-65.1.6.
- Updated Forge (Minecraft 26.3) from 26.3-66.0.11 to 26.3-66.1.8.
- Updated JEI (Minecraft 26.1.2) from 29.47.0.109 to 29.53.0.115.
- Updated JEI (Minecraft 26.2) from 30.42.0.236 to 30.48.0.244.
- Updated JEI (Minecraft 26.3) from 31.12.0.65 to 31.17.0.113.
- Updated the EMI port for Minecraft 26.3 to build+62 on Fabric and NeoForge.
- Updated Stonecutter from 0.9.8 to 0.10.
- Updated the Gradle distribution from 9.8.1 to 9.9.1.
- Updated the Sentry Java SDK from 8.60.0 to 8.64.0.

## [0.7.0-beta.1] - 2026-11-14

### Changed

- **NeroFactions 0.7.0-beta.1 or later.** The Combat Bot's "never attack your own faction" check now reads
  faction membership through NeroFactions' public API, built against 0.7.0-beta.1. An older NeroFactions is
  treated as installed but unreachable: combat bots play safe and do not attack other players or their companions,
  and the server log says so once. Without NeroFactions nothing changes.

## [0.6.0-beta.1] - 2026-11-08

### Fixed

- **Left-clicks did nothing in any NeroCompanion screen on Minecraft 26.3.** Minecraft 26.3 numbers mouse buttons
  differently, so the Companion screen, the Remote's radial menu, the Skin Studio and the Companion Bay ignored
  left-clicks (the Skin Studio button looked missing because it never responded). Every button works again on
  26.3, and older Minecraft versions are unaffected.
- The Skin Studio keeps the look you just applied selected instead of jumping to a different card.
- Text no longer overlaps or gets cut mid-word: the type line and Energy label on the Companion screen, the Bay's
  column headers and empty-list hint, Skin Studio card names, descriptions and scroll arrows, the radial's job
  description and Recall button, and companion names on the HUD.
- An unnamed companion's title shows its type once ("Helper Drone", not "Helper Drone — Helper Drone").
- Chip hints read "Needs the Guard Protocol Chip." instead of "…Chip chip."
- The Companion Bay only says a parked companion is charging when the Bay has power; otherwise it says it is
  parked without power.
- The Remote's radial menu no longer closes when you let go of the Remote before choosing. Hold the Remote, let
  go, then left-click a job (or the centre for "Come here", or Recall); holding, aiming and letting go still works,
  and so do the number keys. Clicking the job the companion already has now closes the menu instead of doing
  nothing, and a click away from the ring closes it.

### Changed

- The Companion screen has one **Skin Studio** button in place of the separate Skin and Hat buttons. Skins and
  hats are the two tabs of the Studio.
- The showcase gallery moved from `/nscomp gallery [clear]` to `/nerocompanion gallery [clear]` (same rules:
  operators in creative, nobody else within 96 blocks). The client screenshot pass moved from
  `/nscompgallery capture` to `/nerocompanion_capture capture`.
- The gallery now shows everything the mod adds on a stage sized to fit: every skin and every hat on every
  type that may wear it, the poses (asleep, napping, working, charging, energy levels, bond levels) and a back wall
  of every item, Capsule variant and Scrap Egg stage. Display companions stay frozen and no longer count toward
  the companion limits. The capture harness frames the new layout.

## [0.6.0-beta.1] - 2026-11-08

The first content release: seven companions, chips, chargers, recovery, death salvage, personality and bond, skins
and hats, quests, privacy controls and the NeroLink app module. Requires **Neroland Core 1.17.4** or later.

### Requirements

- **Neroland Core 1.17.4** or later (below 2.0). The loader refuses an older Core.
- **Minecraft** 1.21.1, 1.21.4, 1.21.5, 1.21.8 (also runs on 1.21.7), 1.21.10 (also runs on 1.21.9), 1.21.11, 26.1.2,
  26.2 and 26.3, on NeoForge, Forge and Fabric (Fabric also needs Fabric API). Java 21 for 1.21.x, Java 25 for 26.x.
- **Optional**, never required, each one adds something when it is installed (see the Compatibility wiki page):
  NeroEconomy (0.3.0-beta.1 or later; built against 0.5.0-beta.1), NeroColonies (built against 0.6.1-beta.1),
  NeroFactions (0.6.1-beta.1), NeroSecurity (0.5.0-beta.1), NeroLogistics (0.7.0-beta.1), Nerospace (2.0.0-beta.1),
  NeroCreatures, NeroQuests and the NeroLink bridge. Everything works on Neroland Core alone.

### Added

- **Seven companions.** Craft a Helper Drone, Scout Drone, Mining Bot, Carry Bot, Repair Bot or Combat Bot as a
  new Capsule (glass, a Blank Chip, iron, redstone and one reagent per type) and use it on a block to activate it.
  The Scrapling hatches from a **Scrap Egg** incubated for 5 minutes on a Charging Pad or in a Companion Bay.
  - Helper Drone: follows and perches on your right shoulder, picks up what you can't carry (8 slots), scouts,
    lights the way with a Lamp chip.
  - Scout Drone: flies ahead and marks ores and hostile mobs for you only; warns you when a hostile is behind you.
  - Mining Bot: mark an area with the Remote (sneak-use two corners, up to 9 x 9 x 9 by default) and it digs it
    out, block by block, only where you may build, and delivers the drops.
  - Carry Bot: picks up dropped items and delivers them to a container you bind with the Remote (sneak-use it).
  - Repair Bot: mends your worn armour and hotbar items for energy.
  - Combat Bot: guards you (or its post in Stay) against hostile mobs; fragile, and heals only on a Charging Pad.
  - Scrapling: a pet that follows, perches, fetches your Fetch Ball, plays and naps on its pad. It never fights.
- **Modes**: Follow, Stay, Guard, Mine, Carry, Repair, Scout and Sleep, each offered only by the companions that
  can do it. Companions sleep (no thinking, no battery use) when their owner is offline, in another dimension or
  far away, and head home to charge at a low battery.
- **Chips**: 18 kinds in 30 items, crafted from a cheap Blank Chip plus one reagent each. Six stat families in
  tiers I-III (Speed, Efficiency, Range, Capacity, Armour, Vitality), eight capability chips (Guard Protocol,
  Ore Filter, Auto-Deposit, Cargo Rack, Lamp, Salvage, Silent Running, Radiation Shielding) and four cosmetic
  chips (Chatterbox, Hush, Emote Pack, Sparkle Trail). Hold a chip and click a slot on the Companion screen, or
  right-click your companion with it. Speed, Efficiency, Range and Capacity chips count as Neroland Core upgrade
  modules. Some chips cannot be fitted together (Lamp and Silent Running, Chatterbox and Hush, Speed and Armour);
  packs can change that list with `data/<namespace>/chip_rules/exclusive.json`.
- **Charging Pad**: takes energy from any side and charges the companion standing on it (400 FE/t) and up to four
  more within 3 blocks (100 FE/t each).
- **Companion Bay**: park up to four companions (they sleep inside, charge at 200 FE/t each and stop counting
  toward your limit); the Bay becomes their home, and its ports show each parked companion's Capsule. Breaking a
  Bay hands every parked companion back as a Capsule.
- **Hand Crank Charger**: right-click to crank 60 FE into the companion standing on it. Needs no power mod.
- **Companion Remote**: tap your companion for its screen, hold for the job radial, sneak-use to recall it.
  **Fetch Ball**: a throwable toy for pet companions.
- **Screens**: the Companion screen (name, job, energy, bond, chips, look, recall), the Remote's job radial, the
  Bay screen, the Skin Studio, and the HUD companion strip (`hud.*` options; keys "Open companion screen" (K) and
  "Show / hide companion strip").
- **Personality and bond.** Every companion has one of six traits (Curious, Grumpy, Loyal, Show-off, Shy, Sleepy)
  that shape its idle behaviour and chatter (speech bubbles). Time together, pats and finished jobs raise its bond
  (levels 1-4, cosmetic only); level 3 adds a trick and a heart by its name, level 4 a coloured nameplate.
- **Recovery.** The server keeps a recovery ledger of every companion: out in the world, in a Capsule, parked or
  lost. A companion that is killed, or stays unseen in an unloaded area for `lostAfterMinutes` (30) while you are
  online, is **lost**: reclaim it from any Companion Bay's Lost list or with `/nscomp recover [name]` as a Capsule
  with its chips, bond, name and looks (its cargo stays where it was). Reclaiming is free unless the server sets
  `reclaimCost` and runs an economy mod (`/nscomp recover` then asks you to confirm the price). A companion unseen
  for `lostAfterOfflineDays` (30) is lost even if its owner never returns. Operators can release a stuck companion
  with `/nscomp admin release`. The companion limits are counted from the ledger, so they hold across restarts, and
  a copied Capsule can never bring out a second copy of a companion.
- **Death salvage.** Carry Bots, and any companion with a Salvage Chip, near where you die gather your dropped
  items for a minute (`salvageWindowTicks`) and hold them for you; talk to the companion within
  `salvageHoldMinutes` (60) to get them back, or they drop where it is. Never with `keepInventory`, never another
  player's drops; `salvage.enabled` turns it off. While your salvage window is open, other players' Carry Bots and
  drones leave your dropped items alone, even on servers that turn salvage off.
- **Art, animation and sound.** Every companion has its own model, textures and animations (hover, walking, head
  look, work loops, sleep, perch and charging poses, pet and emote bounces, trait tricks) and eyes that change
  colour with the battery. 30 original sounds with subtitles and five particles. The Capsule shows which companion
  is inside; the Scrap Egg cracks as it incubates.
- **Skins and hats.** 10 unlockable skins (including the Aurora skin for every type, a quest reward) and 10 hats,
  chosen in the Skin Studio with a live preview. Each locked look says how to unlock it: a bond level, an
  advancement, an item used on it (Hazard Decal, Scrap Shell, Hard Hat, Sun Visor, Headlamp), a quest, a shop
  price (with NeroEconomy) or the server's `season` setting. Looks never change what a companion can do. Skins and
  hats are data (`data/<namespace>/skins/`, `hats/`), so packs can add their own.
- **Companion types are data.** `data/<namespace>/companion_types/*.json` sets each chassis' stats, battery,
  modes, chip slots and work goals; `/nscomp types` lists what loaded and any problems in the files.
- **Companion Log quests.** The NeroQuests chapter now has 14 quests that follow what you actually do: deploy,
  charge, fit a chip, mine, deliver, repair, guard, hatch a Scrapling, reach bond level 3, reclaim a lost companion
  and fill out a squad. Each is credited to the companion's owner when it happens, even if they are offline.
- **Works alongside the other Neroland mods, all optional.** With Nerospace: flying companions fly a little faster
  on light worlds and slower on heavy ones, and radiation powers a companion down unless it carries the Radiation
  Shielding chip. With NeroLogistics: carry and mining bots can deliver into a network drive bay. With
  NeroEconomy: shop skins can be bought in the Skin Studio and stay unlocked, and `reclaimCost` can be charged.
  With NeroColonies or NeroSecurity: companions never break, open or enter where their owner could not. With
  NeroFactions: a combat bot never attacks a member of its owner's faction. With NeroCreatures: taming a creature
  counts for the *Pet Adopted* quest.
- **NeroLink companion app.** With the NeroLink bridge installed, the app shows your own companions (type, name,
  mode, battery, bond, look, a rough "near you / at home / away" hint and the dimension name, never coordinates),
  your lost and parked ones, your salvage hold and the Bays they call home. From the app you can change a
  companion's mode, recall it to its home Bay, reclaim a lost one into its home Bay and rename it (same filter and
  limit as in game; at most 10 actions a minute). Push notifications for low battery, lost, back, salvage held and
  bond levels 2-4 are off by default and at most one per kind per companion a minute.
- **Alerts** for a low battery, a lost companion, a companion that is back, held salvage and bond levels go to
  Neroland Core's alert list. They name the companion's type and name only, never where it is.
- **Privacy controls.** `/nscomp export` writes everything the mod holds about you to one file in the world folder
  (your data only, deleted after 7 days). `/nscomp privacy names|chatter|push on|off` lets each player hide their
  companions' names from others, turn chatter off and turn push notifications and alerts off; `privacy.allowNames`
  hides every name server-wide. A player who has not played for `privacy.ledgerRetentionDays` (default 180) has all
  their companion data deleted, in every store and its backup; a partly failed clean-up is retried a minute later.
  Neroland Core's erasure command removes a player's companion data along with everything else. Error reports
  also mask player ids, names, positions and world names. See PRIVACY.md.
- **Showcase gallery** for test worlds: `/nscomp gallery [clear]` (operators in creative) and the client
  `/nscompgallery capture` screenshot pass.
- Creative-only spawn eggs for every companion type; operator commands `/nscomp budget`, `/nscomp types` and
  `/nscomp debug spawn <n> [type|mixed]` / `/nscomp debug clear` for measuring server cost.

### Changed

- Now requires Neroland Core **1.17.4** (was 1.17.0).
- A Capsule item carries only the shareable part of its companion. The owner, home position and job data wait on
  the server until the Capsule is deployed, so a Capsule seen in someone's hand reveals nothing personal.
- The Companion Log chapter grew from 6 to 14 quests; the *Blueprint* quest asks for a crafted Capsule.
- On Forge, the mod now asks for at least the Forge build it was built against. An older Forge build of the same
  Minecraft version shows an "update Forge" message instead of crashing while the game starts.
- The Helper Drone's item pickup now checks claims like the Carry Bot does: it never collects where you could not go.
- A Scrap Egg can only be set on a Charging Pad or Companion Bay you are allowed to use. Someone else's egg on a Pad
  or Bay you may use can be popped out (sneak-use twice with an empty hand); it keeps its progress.
- If NeroColonies, NeroSecurity or NeroFactions is installed but cannot be reached (for example after an
  incompatible update), companions play safe: they do not break, place, open or attack where that mod would have
  decided, and the log says so once.

### Not in this release

These were planned and are left for a later version:

- A through-wall outline for scout marks (marks are particles on the marked blocks).
- An unbind button for a carry bot's container on the Companion screen (bind another container to replace it).
- A button to make a companion show its trick (it plays on its own while idling at bond 3+).
- Double chests as carry targets (one half is used).
- A glowing bond-4 nameplate (level 4 colours the name instead).
- NeroCreatures pets in the NeroLink app, and companion features for them (perching, fetch, Bay parking,
  recovery, hats).
- Carry and mining bots as NeroLogistics network endpoints (they deliver into a drive bay only).
- Wireless charging from Nerotech (Pads take Nerotech energy by cable like any other source).
- Drone fleets, programmable behaviour and a drone camera.
- Scrapling breeding or evolution.
- Repair-material, ranged-attack and melee-tier chips (combat bots fight at one tier).
- Remote recall and reclaim from the app need the companion's home Bay; they never put an item into your inventory.

### Known limitations

- On Fabric the Pad and Bay connect only to Neroland Core-compatible energy sources (Fabric has no common FE
  standard yet); the Hand Crank works everywhere.
- Companions respect vanilla protection, Neroland Core gates and the optional Neroland mods above. Third-party
  claim mods are not consulted.
- A companion that cannot find a path to you inside its leash may stay behind until you come back or it
  teleports when you move further away.
- Companions that travel through a portal keep working; a mod that re-creates entities with new ids on teleport
  can make the arrived copy count as lost.
- Bukkit/Paper hybrid servers are not supported.

## [0.5.1-alpha.2] - 2026-10-31

### Changed

- Release uploads now target CurseForge and GitHub Releases only.
- Removed automatic project description and gallery uploads.
- Renamed the website overview source to `art/description.md` and refreshed public documentation links.

## [0.5.0-alpha.1] - 2026-10-30

Builds for Minecraft 1.21.x. Requires Neroland Core 1.17.0.

### Added

- **Minecraft 1.21.x builds** on NeoForge, Fabric and Forge, next to the 26.1.2, 26.2 and 26.3 builds: one
  build each for 1.21.1, 1.21.4, 1.21.5, 1.21.8 (also runs on 1.21.7), 1.21.10 (also runs on 1.21.9) and
  1.21.11. The 1.21.x builds need Java 21. Everything works the same on every version; the optional NeroEconomy link needs
  NeroEconomy 0.5.0-beta.1 or later.

### Changed

- Now requires Neroland Core 1.17.0 or later.
- The optional NeroEconomy link is compiled against NeroEconomy 0.5.0-beta.1.

## [0.4.0-alpha.1] - 2026-10-11

Quest pack and milestone seams. Requires Neroland Core 1.15.0. Still no blocks, items or recipes: the quests
become completable once companions exist.

### Added

- **NeroQuests quest pack.** Ships chapter `nerocompanion:companion_log` "Companion Log", 6 quests
  (`blueprint`, `first_deploy`, `first_chip`, `pet_adopted`, `full_squad`, `companion_keeper`), that appears in
  the quest book when NeroQuests is installed; inert otherwise, no dependency in either direction. Until the
  companion items and entities land, the quests are visible but cannot be completed.
- **Milestone gates** (player-scope Core record gates, no `requires`, never checked for access):
  `nerocompanion:first_deploy`, `first_chip`, `pet_adopted` and `full_squad`.
  `progression/CompanionMilestones` has one `record...` call per gate for the companion code to make when the
  matching thing happens (online owner, or offline owner by UUID through Core 1.15.0).
- **Skin hook gates** `nerocompanion:hook/skin/<id>` (shipped: `aurora`, rewarded by *Companion Keeper*).
  `progression/QuestHooks` listens on Core's progression events; the open gate is the permanent unlock
  record, so the future skin picker reads `QuestHooks.isSkinUnlocked` as a display check. For now the only
  visible effect is a chat line when the gate opens for an online player; the skins themselves land with the
  companion content.
- `QuestPackTest` (JUnit 5, plain JVM) checks the pack against the quest-mod format and that every gate the
  code names is shipped as a player-scope record. Run with `gradlew :neoforge:26.2:test`.

### Changed

- Neroland Core floor raised to **1.15.0** (offline-capable `ProgressionGates.open(server, uuid, gate)`).
- No threshold channels are published: a companion count is about one owner, so there is no world milestone
  that would not hint at a specific player (POPIA/GDPR). Milestones live only in Core's player-scope gate
  store, which Core's privacy document covers.

## [0.3.0-alpha.1] - 2026-10-11

Optional NeroEconomy seams. No blocks, items or recipes yet.

### Added

- **NeroEconomy seams** (NeroEconomy stays optional; NeroCompanion builds, loads and runs without it):
  `economy/CompanionEconomy.chargeCosmetic` charges reason `cosmetic_purchase` with the purchase id as the
  replay-safe key, and `askPrice`, `bidPrice` and `remainingToday` give companions Merchant House prices
  and the player's own daily allowance.
- The carry-bot rules (no feeding from creative or spectator players, no chunk loading), documented in the
  README and the new wiki page *NeroEconomy integration*.

### Changed

- NeroEconomy is declared as an optional dependency on every loader (Fabric `suggests`, NeoForge
  `optional`, Forge `mandatory = false`, floor `0.3.0-beta.1`) and compiled `compileOnly`.
- Neroland Core (floor 1.13.0) is now a required dependency, and NeroCompanion ships anonymous, opt-out
  crash reporting (see PRIVACY.md).

## [0.2.0-alpha.1] - 2026-09-24

EMI compatibility. No gameplay, id, tag or config change.

### Added

- **EMI support.** NeroCompanion adds no recipes of its own, so nothing needed a plugin. The build now
  compiles against the community EMI Unofficial Port (Unstable), the only EMI build for Minecraft 26.x,
  and dev clients load it with `-PwithEmi` (default runs stay JEI-only). EMI stays optional.

## [0.1.0-alpha.1] - 2026-09-20

Minecraft **26.3** support. No gameplay, id, tag or config change.

### Added

- **Minecraft 26.3** as a new Stonecutter node on every loader — NeoForge `26.3.0.7-beta`,
  Forge `26.3-66.0.2` and Fabric (fabric-api `0.161.0+26.3`, NeoForm `26.3-1`) — built alongside
  26.1.2 and 26.2, so every release now ships **nine** loader × version jars.

### Changed

- VS Code run/debug configurations (`.vscode/launch.json`, `.vscode/tasks.json`) gain the three
  26.3 cells; the "Build all" task now builds all nine.
- CI (`multiloader.yml`, `publish.yml`) builds, attaches and publishes the 26.3 jars.
- JEI pins moved to the newest published builds on each Minecraft version: `29.40.0.101` (26.1.2), `30.35.0.223` (26.2) and `31.3.0.18` (26.3). Compile-time API only — JEI remains a soft dependency and the shipped jar gains no hard requirement.

### 26.3 port notes

- Build: the shared `common/` Java source is now preprocessed by Stonecutter for every non-active node (`stonecutterProcessCommon`), so common code can carry `//? if >=26.3 {` blocks, and `common/src/main/resources-<mc>` overlay folders are merged over the shared resources for matching nodes (`mergeCommonResources`). The active node still compiles the raw `common/` folder.
- Build plugins aligned with Neroland Core: ModDevGradle `2.0.147` (the older 2.0.141 cannot set up NeoForge 26.3), ForgeGradle `7.0.40`, Stonecutter `0.9.8`.

