# Project context for AI coding agents — nerocompanion

> Modrinth is temporarily being removed from the upload and is no longer being referenced. Avoid making references to modrinth.

> `AGENTS.md` and `CLAUDE.md` are kept byte-identical; update both together.

## The mod

- **NeroCompanion** — part of the Neroland sci-fi Minecraft mod ecosystem, built on **Neroland Core**.
  This repository holds the first content release: seven companion types (drones, bots, the Scrapling pet),
  chips, chargers, recovery ledger, death salvage, bond/personality, skins and hats, quests, privacy controls and
  the NeroLink link module. Player docs live in `wiki/`; `README.md` maps the source; `USING-CORE.md` and
  `USING-NEROLINK.md` describe the Core and link contracts. Built and unit-tested on all 27 cells; in-game
  runtime verification is still pending, and nothing is tagged.
- Mod id: **`nerocompanion`** (matches the registry namespace + every loader manifest). Package root:
  `za.co.neroland.nerocompanion`. Author: **Neroland**.
- Version: **0.17.1** (`mod_version`; Core pin 1.41.1). 0.17.0 gives block textures the Neroland block
  style. 0.16.0 adds squads (`squad/`): pure `OrderEngine` over `OrderList`
  (first rule that fits wins, once a second in the scheduler pass), `SquadOrders` (an overlay on one companion; its saved
  mode is never changed) and the player-keyed store `SquadLedger` (erased, exported, retained with the rest). Rules only
  choose between existing modes and every action still goes through `authority/`: never add a power there. Callsigns and
  colours are fixed lists, so no player text is stored; an Order Card holds rules only. Items change bots through
  `CargoOps.handOver` in one step. Mouse buttons: compare with `InputConstants.MOUSE_BUTTON_*`, whose numbers changed in
  26.3. 0.15.0 adds `demo/NeroCompanionDemoModule`, the exhibit for Core's
  Nero Mods Demo world (`>=26.3` only). Its companions are ownerless displays whose pose is saved
  (`CompanionDeployer.placeExhibit`, `CompanionEntity.markExhibit`) and its Bay holds ownerless records
  (`CompanionBayBlockEntity.parkExhibit`); neither ever enters the Recovery Ledger. After a change to a companion,
  charger or Bay, check it with `:fabric:26.4.1:captureDemo`. Pushing `gradle.properties` to `main` publishes a release.
- Targets **MC 1.20 through 26.4.1** (`mc_versions`) on **NeoForge (1.20.2+), MinecraftForge/Forge (all but 1.20.5, which
  Forge has not released), and Fabric** → **60 cells**. **Java 17** for 1.20-1.20.4, **Java 21** for
  1.20.5-1.21.x, **Java 25** for 26.x.
  Mappings = official Mojang names (26.x ships de-obfuscated; 1.21.x Fabric is remapped). Source is written
  for 26.x; older lines use `//?` blocks and the `legacyRenames` list in `stonecutter.gradle.kts`.

## Working rules

- **Keep responses concise and direct** — minimal verbosity, minimal formatting.
- **POPIA & GDPR**: keep all logging/telemetry/scripts compliant — only public version strings, never
  personal data; minimise data, set retention limits, support export/erasure and opt-out.
- **NEVER commit or push automatically.** Leave changes **staged**; the developer reviews and commits
  with native git (the source of truth).
- **Use relative paths only** — never hard-code machine-specific absolute paths in committed files.
- **Never run commands against production databases.** Treat any DB command as illustrative.

## Repo layout — flattened cross-loader build

- **The build IS the repo root.** `common/` (shared source spliced into every node), `neoforge/`
  (ModDevGradle), `forge/` (ForgeGradle), `fabric/` (Fabric Loom). Root build files: `settings.gradle.kts`,
  `stonecutter.gradle.kts` (the REAL root build script — Stonecutter repoints `buildFileName` here; the
  root `build.gradle.kts` is a comment-only file kept for Dependabot), `gradle.properties`, `gradlew`, `gradle/`. Every build script is **Kotlin DSL**
  (`.gradle.kts`); each loader's `build.gradle.kts` is the central script for all of its nodes.
- **Version/loader axis = Stonecutter.** Each loader×MC is a real node `:<loader>:<mc>`
  (`:fabric:26.1.2 :fabric:26.2 :fabric:26.3 :neoforge:26.1.2 :neoforge:26.2 :neoforge:26.3 :forge:26.1.2 :forge:26.2 :forge:26.3`). `common` is
  NOT a node — its source is spliced via `rootProject.ext.commonJava` / `commonResources`. Dependency pins
  live in `gradle.properties` as `*_version_<mc>` keys; `mc_versions` lists all twenty Minecraft versions.
- **Version-specific code in `common/`.** Non-active nodes run `common/` through Stonecutter (`stonecutterProcessCommon`), so shared code uses the same `//? if >=26.3 {` blocks as the loader `src/` trees. Keep the files in the vcsVersion state, and never put a `*/` inside a disabled block. Datapack files whose format differs by version go in `common/src/main/resources-<mc>/`, which is merged over `common/src/main/resources` for every node at or above `<mc>` (`mergeCommonResources`).

- **Shared build conventions.** The scripts apply the `za.co.neroland.*` convention plugins from
  [neroland-gradle](https://github.com/Neroland/neroland-gradle) (`settings`, `controller`, `neoforge`, `forge`,
  `fabric`) and hold only what this mod does differently, through the `neroland { }` extension. Change shared build
  behaviour in neroland-gradle, not here; plugin and loader-tool versions are pinned there.

## Build & verify

- Build the cells with the Gradle wrapper, e.g. `./gradlew :fabric:26.4:build` or all nine:
  `:neoforge:26.1.2:build :neoforge:26.2:build :neoforge:26.3:build :forge:26.1.2:build :forge:26.2:build :forge:26.3:build
  :fabric:26.1.2:build :fabric:26.2:build :fabric:26.3:build`.
- Static analysis: `./gradlew :fabric:26.4:ecjCheck` (the VS Code Problems panel, via `tools/ecj.prefs`).
  The task only FAILS on errors.
- A Cowork agent sandbox cannot decompile Minecraft — run builds natively (or via the local gradle MCP)
  on the developer's machine.
- **Verify the cells build before marking a task done.** Never sign off on an uncompiled change.

## Conventions (cross-loader)

- **Resources are HAND-AUTHORED in `common/src/main/resources`** — the multiloader does not run datagen.
  Validate JSON after edits.
- **Block textures are finished by `tools/neroland_style.py`** (`save_block` in a generator, `--check` to verify; the
  same file in every mod, never edit it here). It keeps every pixel's colour and only changes shading, and leaves natural
  blocks and glow layers (`_glow`) as drawn. Never run a hue change over a block.
- **Platform seams via ServiceLoader (no Architectury).** Put loader-agnostic code in `common/`; ship one
  impl per loader plus a `META-INF/services` entry. Keep `common/` free of `net.neoforged.*` /
  `net.fabricmc.*` / `net.minecraftforge.*` imports.
- **Client sends.** NeoForge throws when a payload goes to a server without the mod. `sendToServer` on NeoForge checks
  `hasChannel` first (0.17.1, MC-NEROSPACE-1H), because keys work on any server; keep that check.
- Loader entry points: `NeroCompanionFabric` (+ `NeroCompanionFabricClient`), `NeroCompanionForge`,
  `NeroCompanionNeoForge` — each calls `NeroCompanionCommon.init()` during construction.
- NeoForge/Forge debug tasks use `-PnerocompanionDebug`; Fabric Loom honours Gradle `--debug-jvm`.

## IDE (VS Code) run & debug

- Workspace: **`nerocompanion.code-workspace`** (single-root `"."`). Import the Stonecutter nodes as **static
  Eclipse projects**: `./gradlew eclipse` (live Buildship/Loom import is disabled —
  `java.import.gradle.enabled=false`). Re-run `./gradlew eclipse` after dependency changes, then reload
  VS Code. Per-node Eclipse project names are `nerocompanion-<loader>-<mc>`.
- **Run/Debug** a cell from `tasks.json` / `launch.json`.

## Wiki — keep `wiki/` updated

- This mod has its own **dedicated wiki** in `wiki/` at the repo root: the player- and
  contributor-facing docs for NeroCompanion (features, blocks/items, machines, progression, recipes, FAQ).
- **Whenever you add, change, or remove a feature, update `wiki/` in the same change** — treat the
  wiki as part of "done"; code without a matching wiki update is incomplete.
- One page per topic; keep `wiki/Home.md` as the index that links every page, with relative links
  between pages. Validate Markdown via the gradle MCP `markdown_check` (honours `.markdownlint.json`).
- The wiki is **per-mod** — document only NeroCompanion here; cross-mod / ecosystem concepts belong in the
  relevant other mod's own wiki.

## DO NOT

- Commit or push automatically — leave changes staged for the developer.
- Hard-code absolute machine paths in committed files.
- Add loader-specific code to `common/` — use the platform seams.

## Translation workflow

English is the source language for new and changed text. Community translations are intended to be contributed through Weblate; other-language translations are not required when implementing a feature. Preserve existing translations. This supersedes older instructions that require translating every change.
