# CharmedChars Version History

## Version 2.2.0 - Integrare Library Extraction & Glassing Beds Persistence

### Release Date
2026-12-20

### Overview
Extracts all four custom-item-provider integrations (ItemsAdder, Oraxen, Nexo, Native) out of CharmedChars and into the shared [Integrare](https://github.com/badbabywentaway/Integrare) library (`1.0.0`), so future provider fixes and features are written once and shared across any Integrare-based plugin instead of duplicated per-plugin. Alongside that move, Glassing Beds gets a real design change: per-player activation now survives disconnects and full server restarts instead of resetting on logout, two word/logo-block scoring bugs on reversed-event-order providers (ItemsAdder's NativePackets line) are fixed, and a new admin give-item command and player-facing activation-status command are added. Also verified against the newly-released Minecraft 26.4 — three of four providers already work there.

### Changes

#### **New Features** ⭐

**Integrare Extraction** (`Integrare` dependency, various)
- ItemsAdder/Oraxen/Nexo/Native setup, block/item/recipe generation, and slot numbering now run through Integrare's `ItemCatalog`/`ProviderSetup` instead of CharmedChars-local code
- New `/charmedcharsitem <item-id> [player]` admin command, backed by Integrare's shared `CatalogGiveCommand` and cached `CatalogItems` lookup
- `charblock`, number-block, and operator-click handling now delegate to Integrare's shared listeners rather than duplicating the logic

**Logo Block via `/charblock`**
- `/charblock <player> <color> <text containing @>` now gives a logo block wherever `@` appears in the text — previously the only way to get one was the Ender Dragon reward (or a provider's own give command, which Native lacks)

**Glassing Beds Activation Status Command**
- New `/glassingbedsactivation` (aliases `gbedsactive`, `myglassingbeds`) reports a player's own activation status — distinct from the existing admin-only `/glassingbeds status`, which reports the server-wide feature toggle, not any individual player's activation

**Event-Order Debug Logging** (admin/developer-facing, off by default)
- New `debug.event-order` config option logs the before/after state of click, damage, and break events on CharmedChars blocks, to help diagnose future provider event-ordering quirks without needing a live repro

#### **Design Change** 🔄

**Glassing Beds Activation Now Persists Across Disconnects and Restarts**
- Per-player activation (hitting all 4 operator blocks) used to live in an in-memory map, so it reset the moment a player disconnected — including an accidental drop or a server restart mid-Nether-visit
- Now stored on the player's own `PersistentDataContainer`, surviving reconnects and full server restarts
- Still resets the same way it always did: leaving the Nether (a fresh entry) or dying/respawning

#### **Bug Fixes** 🐛

**Word Scoring Dropped the Block It Scored** (`ItemManager.kt`)
- On providers that fire `BlockBreakEvent` before the interact/damage events (ItemsAdder's NativePackets line), scoring a word removed its letter blocks from the board but left the break event itself running — so the provider finished breaking the block anyway and dropped it as a physical item
- Fix: the break event is now cancelled whenever it scored a word; a miss still breaks and drops normally

**Logo Block Didn't Transform on Reversed-Event-Order Providers** (`LogoBlockListener.kt`)
- Same root cause as above: the logo block was broken and dropped before the interact/damage handlers that turn it into a shulker box ever ran
- Fix: the listener now also transforms on `BlockBreakEvent`, cancelling the break, with all three handlers sharing one check

**Stale Glassing-Beds Click Tracker on Disconnect** (`GlassingBedsListener.kt`)
- A bed-click-to-player mapping was never cleaned up if the player disconnected before the bed exploded, leaking a stale UUID that could misattribute a later detonation at the same location
- Fix: cleared on `PlayerQuitEvent`

**Stale Native Resource Pack on Redeploy**
- Redeploying in Native mode could leave a previous pack zip in place instead of regenerating it

#### **Internal / Code Quality**
- Split the Fortress/Bastion number-guessing listeners into one shared listener; split `NumberSequence` into its own namespaced file
- Fixed package casing (`org.stephanosbad.charmedChars` → `charmedchars`)
- Removed dead code (`FileUtils`, `LetterBlock.customVariation`, unused resource files)
- Replaced deprecated Bukkit/Paper API usage flagged by IDE review

### Compatibility

All four providers verified live on Minecraft 26.3. Minecraft Java Edition 26.4 released 2026-12-20, with PaperMC shipping a build (`26.4.1-80`) the same day — tested all four providers against it:

| Provider | MC 26.4.x |
|---|---|
| Native | ✅ fully compatible |
| Oraxen `1.222.1`+ (stable release) | ✅ — `1.220.0` broke the hand-held icon for any auto-generated item (checkerboard on plain weapons and held-but-unequipped armor); fixed in `1.222.1` |
| Nexo `1.32`+ (Discord beta) | ✅ — `1.29` had a `NoSuchMethodError` on Paper's changed `Equippable.equipSound()` API that broke every armor item, including Nexo's own bundled defaults; fixed in `1.32-dev` |
| ItemsAdder | ❌ — hard-depends on a companion plugin (`NativePackets`) that refuses to run past MC 26.3 and shuts the whole server down; ItemsAdder's own code independently breaks against Paper's updated Adventure library too |

None of the above are CharmedChars or Integrare bugs — every failure reproduces using each provider's own bundled example content, with no CharmedChars/Integrare configuration change since MC 26.3. Shipping this release without ItemsAdder's 26.4 support is a deliberate choice, not an oversight — re-test once ItemsAdder has a working 26.4 build.

### Technical Details

**Compatibility**
- ✅ Minecraft 26.3 (primary target); Minecraft 26.4.x on Native, Oraxen `1.222.1`+, and Nexo `1.32`+ (beta) — not yet on ItemsAdder
- ✅ Java 25+
- ✅ Depends on Integrare `1.0.0` (`com.github.badbabywentaway:Integrare:1.0.0`, via JitPack)
- ✅ 100% backward compatible — no config or database changes required; existing `/glassingbeds` behavior is unchanged aside from activation now persisting

---

## Version 2.1.0 - MC 26.3 Compatibility

### Release Date
2026-10-10

### Overview
MC 26.3 compatibility release, verified across all four modes (Native, Oraxen beta, Nexo, ItemsAdder beta) with live in-game scoring tests. The headline fix resolves word scoring silently never triggering on item managers that fire `BlockBreakEvent` before `PlayerInteractEvent`/`BlockDamageEvent` — a reversed event order introduced by ItemsAdder's 4.1.0 nativepackets beta. Also fixes a Native-mode startup crash, adds Poplar wood letter-block drops, and updates Paper, WorldGuard, and NBT-API to versions that actually work on MC 26.3.

### Changes

#### **Bug Fixes** 🐛

**Word Scoring Never Triggering on Reversed Event Order** (`ItemManager.kt`)
- ItemsAdder's `4.1.0-beta-nativepackets` line (plus its `NativePackets` companion plugin) fires `BlockBreakEvent` *before* `PlayerInteractEvent`/`BlockDamageEvent` — the reverse of normal Minecraft event order
- Scoring only ran from the interact/damage handlers; by the time they fired, the block was already gone, so `testForLetter` silently rejected it — no "Hit"/"Miss" message ever appeared, regardless of word validity
- Fix: `letterBlockBreak` (the `BlockBreakEvent` handler) now also calls `processWordScoring` directly, using the still-intact block reference from the break event itself. Safe no-op on providers with normal event order, since the block's already removed by the time this runs
- Confirmed live on ItemsAdder, Oraxen, Nexo, and Native

**CharmedChars Crashing on Enable in Native Mode** (`CharmedChars.kt`)
- `onEnable()` called `NativeItemManagerSetup.setup()` before `configManager` was initialized; `setup()` (via `buildItemList`) reads `plugin.configManager`, throwing `UninitializedPropertyAccessException` on every boot
- Also hit whenever ItemsAdder/Oraxen/Nexo failed to enable and CharmedChars fell back to Native mode, taking CharmedChars down with it
- Fix: `configManager` now initializes before the native setup() call

#### **New Features** ⭐

**Poplar Wood Letter Block Drops** (`ItemManager.kt`)
- Poplar log → stripped Poplar log now registered in the gold/pyrite-tool drop table, same as other wood types
- Resolved via `Material.matchMaterial("POPLAR_LOG")` rather than a direct enum reference, since Poplar isn't present in every running Paper build (e.g. 26.2 stable) — degrades gracefully to a no-op on servers without it

#### **Dependency Updates** 📦

| Library | Previous | New | Notes |
|---------|----------|-----|-------|
| Paper API | `1.21.11-R0.1-SNAPSHOT` | `26.3.build.169-beta` | |
| JVM toolchain | `21` | `25` | Required by the Paper 26.3 beta API jar |
| JaCoCo | `0.8.12` | `0.8.15` | 0.8.12 can't instrument JVM 25 bytecode |
| WorldGuard | `7.0.14` | `7.0.19` | Resolves a Guava/Gson/Fastutil conflict against Paper 26.3's bundled libraries |
| NBT-API | `2.15.7` | `2.16.1` | 2.15.7 has no MC 26.3 NMS mapping — Native mode hard-crashed on any item tag without this |
| ItemsAdder API | `dev.lone:api-itemsadder:4.0.2-beta-release-11` (`maven.devs.beer`) | `beer.devs:itemsadder-api:4.0.18-beta-10` (Maven Central) | `maven.devs.beer` is dead; package names (`dev.lone.itemsadder.api.*`) unchanged |

**Runtime-only, not compile dependencies** (Discord betas, not yet published to public release channels):
- ItemsAdder `4.1.0-beta-nativepackets-3` — required for MC 26.3; stable `4.0.18` has no 26.3 NMS mapping and hard-crashes on load
- Oraxen `1.220.0` — required for MC 26.3; `1.219.1` and earlier fail to enable on 26.3

#### **Build/Deploy**
- `deploy-testbeds.sh`/`.bat` now read the plugin version from `gradle.properties` instead of a hardcoded string
- Removed `DEPLOY_CLEAN_JAR.bat` — dead script pinned to a non-existent `1.3.2` jar, fully superseded by `deploy-testbeds`
- Fixed `StructureDatabaseTest` crashing under JDK 25 (`Logger.isLoggable` NPE against a bare MockK mock)

### Technical Details

**Compatibility**
- ✅ Minecraft 26.3 / PaperMC (beta build)
- ✅ Java 25+
- ✅ ItemsAdder 4.1.0-beta-nativepackets-3+ (verified live, Discord beta)
- ✅ Oraxen 1.220.0+ (verified live, Discord beta)
- ✅ Nexo 1.29.1+ (verified live)
- ✅ Native mode (verified live)
- ✅ 100% backward compatible — no config or database changes required

---

## Version 2.0.0 - MC 26.2 Compatibility

### Release Date
2026-06-30

### Overview
MC 26.2 compatibility release, verified across all four modes (Native, Oraxen, Nexo, ItemsAdder beta). Adds a Potent Sulfur alternate crafting path for Pyrite Ingot, a configurable CMD base offset for native mode, Oraxen recipe key namespacing, and fixes the Oraxen cyan display name bug. ItemsAdder API migrated to the new 4.x repository.

### Changes

#### **New Features** ⭐

**Potent Sulfur Alt Recipe** (`NativeItemManagerSetup.kt`, `OraxenSetup.kt`, `NexoSetup.kt`, `itemsadder/pyrite.yml`)
- Iron Ingot + Potent Sulfur → Pyrite Ingot (shapeless) across all four modes
- Native: `Material.matchMaterial("POTENT_SULFUR")` guard — activates on MC 26.2+, silently skipped on older servers
- Oraxen/Nexo: same material guard applied at setup-command time
- ItemsAdder: static YAML entry; ItemsAdder skips unknown materials gracefully

**Configurable Native CMD Base** (`NativeItemManagerSetup.kt`, `ConfigManager.kt`, `config.yml`)
- New `native-items.cmd-base` config key (default: `1000`)
- `buildItemList()` and `buildPyriteItems()` both read from config; pyrite CMD always follows at `cmd-base + 120`
- Run `/nativesetup force` after changing to regenerate the resource pack

#### **Bug Fixes** 🐛

**Oraxen Cyan Display Names** (`OraxenSetup.kt`)
- `<cyan>` replaced with `<aqua>` — `<cyan>` is not a valid MiniMessage tag and was rendered literally

**Oraxen Recipe Namespace Conflicts** (`OraxenSetup.kt`)
- All recipe keys prefixed with `charmedchars_` to prevent YAML key collisions in shared `shaped.yml`/`shapeless.yml`
- `removeCharmedCharsRecipes()` and `hasCharmedCharsRecipes()` updated to match

#### **Dependency Updates** 📦

- ItemsAdder: `com.github.LoneDev6:API-ItemsAdder:3.6.3-beta-14` (JitPack) → `dev.lone:api-itemsadder:4.0.2-beta-release-11` (`maven.devs.beer`) — group ID and repository changed in 4.x
- Oraxen: `1.212.0` → `1.216.0`
- Nexo: `1.0.0` → `1.24.0`; excluded transitive gson (WorldGuard conflict); added `-Xskip-prerelease-check` (Nexo compiled against Kotlin pre-release)

#### **Documentation**
- Logo block attributed to **Gaia Temperini** (marble-style block font texture artist) across all docs
- README version requirements and item counts updated
- Nexo stale "untested" labels removed

### Technical Details

**Compatibility**
- ✅ Minecraft 26.2 / PaperMC experimental
- ✅ ItemsAdder 4.0.2-beta-release-11+ (verified, MC 26.2 beta)
- ✅ Oraxen 1.216.0+ (verified, MC 26.2)
- ✅ Nexo 1.24.0+ (verified, MC 26.2)
- ✅ Native mode (verified, MC 26.2)
- ✅ 100% backward compatible

---

## Version 1.5.0 - Ender Dragon Logo Block

### Release Date
2026-04-23

### Overview
Feature release introducing the Ender Dragon finale: a randomly-colored logo block (bearing the signature of Gaia Temperini, artist of the marble-style block font textures) drops above the exit portal on dragon death, and placing the block in The End then hitting it with a gold or pyrite tool transforms it into a matching colored shulker box pre-filled with configurable loot. All three custom item providers are fully supported and tested. Fixes a critical build issue where the shadow JAR was being overwritten by the thin JAR, and several Oraxen-specific visual glitches.

### Changes

#### **New Features** ⭐

**Ender Dragon Logo Block Drop** (`EnderDragonKillListener.kt`)
- Fires on `EntityDeathEvent` for `EnderDragon` entity type
- Random color selected via `BlockColor.getRand()` (cyan, magenta, or yellow)
- Item ID constructed as `charmedchars:${color.directoryName}_logo`
- Dropped at `Location(world, 5.5, (getHighestBlockYAt(5,0) + 2).toDouble(), 0.5)` — on flat end stone outside the fountain, clear of portal blocks and the dragon egg's non-full hitbox
- World sourced from `event.entity.world` — works in any End dimension
- No killing blow required — fires for any dragon death

**Logo Block → Shulker Box Transformation** (`LogoBlockListener.kt`)
- Listens on `PlayerInteractEvent` (LEFT_CLICK_BLOCK) and `BlockDamageEvent`
- Only activates in `World.Environment.THE_END` with a valid gold or pyrite tool (no Silk Touch)
- Color detected from provider namespaced ID suffix (`_logo` → color prefix)
- Custom block removed via provider, then shulker placed 1 tick later, inventory filled 1 tick after that
- Shulker color mapping: cyan → `CYAN_SHULKER_BOX`, magenta → `MAGENTA_SHULKER_BOX`, yellow → `YELLOW_SHULKER_BOX`
- Processing guard held for the full 2-tick chain to prevent double-processing

**Configurable Shulker Contents** (`config.yml`, `ConfigManager.kt`)
- New config section `logo-block.shulker-contents` — list of `{materialName, quantity}` entries
- Default: 4 Ghast Tears
- Invalid material names silently skipped; empty/absent section falls back to default

**Logo Block Provider Definitions**
- Oraxen: item YAML definitions + block/item model JSONs + textures generated by `/oraxensetup`
- Nexo: item YAML definitions + model JSONs + textures generated by `/nexosetup`
- ItemsAdder: logo blocks already defined; now fully integrated with drop and transformation

#### **Bug Fixes** 🐛

**Shadow JAR Build Fix** (`build.gradle.kts`)
- `jar` task was outputting `CharmedChars-X.X.X.jar`, overwriting the shadow fat JAR (no bundled dependencies)
- Fix: `tasks.jar { enabled = false }` — thin JAR suppressed entirely; `build/libs/` contains only the deployable shadow JAR
- Previously caused `NoClassDefFoundError: kotlinx/coroutines/CoroutineScope` at server startup

**Shulker Inventory Wipe Fix** (`LogoBlockListener.kt`)
- `shulkerState.update(true, false)` after `inventory.addItem()` was writing the empty snapshot back over the live tile entity, wiping all added items
- Fix: removed the `update()` call — live block inventory modifications persist immediately without it

**Oraxen Logo Block Texture Fix** (`OraxenSetup.kt`)
- Model generation loop did not include logo blocks; `cyan_logo.json`, `magenta_logo.json`, `yellow_logo.json` were missing from both `models/block/` and `models/item/`
- Fix: loop extended to generate block and item model JSON for all three logo colors

**Oraxen Double-Processing Visual Glitch** (`LogoBlockListener.kt`)
- `PlayerInteractEvent` released the processing key on event return (before deferred tasks ran); `BlockDamageEvent` (fired for the same click by Oraxen) then slipped through the guard and scheduled a second transformation, causing a block-break animation and invisible shulker
- Fix: processing key held until tick+2 deferred task completes, then released in `finally`

#### **Nexo Status Update**
- Nexo integration fully tested at runtime — removed all "UNTESTED" labels from documentation and setup guides

### Technical Details

**Compatibility**
- ✅ 100% Backward Compatible — no config or database changes required
- ✅ Minecraft 1.21.11 / PaperMC Build 130+
- ✅ ItemsAdder 3.6.3-beta-14+ (fully tested)
- ✅ Oraxen 1.212.0+ (fully tested)
- ✅ Nexo 1.0.0+ (fully tested)
- ✅ 336 unit tests passing

**Custom Item Counts**
- 126 custom blocks (added 3 logo blocks to previous 123)
- 5 pyrite items
- Total: 131 custom items

### Upgrade Instructions

**From v1.4.2:**
1. Stop server
2. Replace `CharmedChars-1.4.2.jar` with `CharmedChars-1.5.0.jar`
3. Start server — new config section written automatically if absent
4. Oraxen: `/oraxensetup force` → `/oraxen reload all`
5. Nexo: `/nexosetup force` → `/nexo reload`
6. ItemsAdder: `/iasetup force` → `/iazip` if logo blocks were not previously available

### Post-Release Fixes

**Logo Block Drop Location** (`EnderDragonKillListener.kt`)
- Portal blocks teleport item entities to world spawn; dragon egg (first kill) has a non-full hitbox that causes items to slide off onto surrounding portal blocks
- Fix: drop moved to end stone at X=5, Z=0 — outside the fountain structure and beyond the reach of `dropItemNaturally`'s scatter (~1 block max)

**Nexo Resource Pack Size** (`NexoSetup.kt`)
- `copyTextures()` sourced block textures from `pack/` (512×512 PNGs), causing the Nexo resource pack to exceed the server upload size limit after the three logo block textures were added
- Fix: block textures now sourced from `pack-oraxen/` (256×256), matching what Oraxen setup uses

**Gradle / Shadow upgrade for JDK 25** (`build.gradle.kts`, `gradle-wrapper.properties`)
- Gradle 8.14.4 supports only up to JDK 24; the build failed with `IllegalArgumentException: 25.0.2` from Kotlin's `JavaVersion.parse` when JDK was updated to 25.0.2
- Shadow 8.3.5 internally uses Groovy 3 and is incompatible with Gradle 9's Groovy 4 runtime
- Fix: upgraded to Gradle 9.4.1 and Shadow 9.4.1 (rewritten in Kotlin, no Groovy dependency)

---

## Version 1.4.2 - Dependency Updates for Minecraft 1.21.11

### Release Date
2026-04-15

### Overview
Maintenance release updating core dependencies to support Minecraft 1.21.11 and PaperMC Build #130. This update includes Kotlin 2.3.20, latest Kotlinx Coroutines, updated ProtocolLib, and verified custom item provider plugin versions.

### Changes

#### **Dependency Updates** 📦

**Core Dependencies**
- **Kotlin**: 2.2.21 → 2.3.20 (latest stable, excellent backward compatibility)
- **Kotlinx Coroutines**: 1.9.0 → 1.10.2 (latest stable, aligns with Kotlin 2.3.x)
- **PaperMC API**: 1.21.10-R0.1-SNAPSHOT → 1.21.11-R0.1-SNAPSHOT (latest stable for MC 1.21.11)
- **ProtocolLib**: 5.3.0 → 5.4.0 (latest stable, new Maven coordinates: net.dmulloy2:ProtocolLib)

**Custom Item Provider Plugins**
- **Oraxen**: 1.181.0 → 1.212.0 (verified from GitHub releases, April 2025)
- **Nexo**: 0.1.0 → 1.0.0 (verified from repo.nexomc.com, untested - no license available)
- **ItemsAdder**: 3.6.3-beta-14 (unchanged - version 4.0.16 has critical stability issues)

**Database/ORM**
- **Exposed ORM**: 0.48.0 (unchanged - version 1.0 migration deferred to v1.5.0 due to package namespace changes)

#### **Build System Updates** 🔧

**Modified: gradle.properties**
- Line 7: version=1.4.2
- Line 11: kotlinVersion=2.3.20
- Line 12: paperVersion=1.21.11-R0.1-SNAPSHOT
- Line 13: coroutinesVersion=1.10.2

**Modified: build.gradle.kts**
- Line 3: kotlin("jvm") version "2.3.20"
- Line 30: compileOnly("net.dmulloy2:ProtocolLib:5.4.0") (new Maven groupId)
- Line 32: compileOnly("io.th0rgal:oraxen:1.212.0")
- Line 33: compileOnly("com.nexomc:nexo:1.0.0")
- Line 90: minecraftVersion("1.21.11")
- Line 136: println("  Minecraft: 1.21.11")
- Added `kotlin { jvmToolchain(21) }` to explicitly target Java 21 bytecode

**Modified: gradle/wrapper/gradle-wrapper.properties**
- Gradle wrapper upgraded: 8.8 → 8.14.4 (required for Java 23/24 daemon support)

#### **Documentation Updates** 📚

**README.md**
- Updated minimum Minecraft version: 1.21.10+ → 1.21.11+
- Updated Oraxen requirement: 1.181.0+ → 1.212.0+
- Updated Nexo requirement: (latest) → 1.0.0+
- Updated ProtocolLib requirement: 5.3.0+ → 5.4.0+

**VERSION.md**
- Added this comprehensive v1.4.2 changelog entry

### Technical Details

**Compatibility**
- ✅ 100% Backward Compatible - No breaking changes
- ✅ No configuration changes required
- ✅ No database schema changes
- ✅ No gameplay changes
- ✅ Works with ItemsAdder, Oraxen, and Nexo
- ✅ All 131+ tests passing

**Build Status**
- ✅ Clean build successful
- ✅ All unit tests passing
- ⚠️ Some deprecation warnings from Exposed 0.48.0 (expected, will be addressed in v1.5.0)
- ⚠️ Some deprecation warnings from Paper API (expected)

**API Compatibility Verified**
- ✅ ItemsAdder APIs compile (CustomStack, CustomBlock)
- ✅ Oraxen APIs compile (OraxenItems, OraxenBlocks)
- ✅ Nexo APIs compile (NexoItems, NexoBlocks) - untested runtime
- ✅ Database operations work (Exposed)
- ✅ Coroutines scope no issues

**Deferred Updates (Rationale)**
- **ItemsAdder 4.0.16**: Critical stability issues (OutOfMemoryError, server crashes reported in community)
- **Exposed ORM 1.0**: Requires major migration with package namespace changes (org.jetbrains.exposed → org.exposed), deferred to v1.5.0

### Upgrade Instructions

**From v1.4.1:**
1. Stop server
2. Replace CharmedChars-1.4.1.jar with CharmedChars-1.4.2.jar
3. Update PaperMC to Build #130 or later (1.21.11)
4. Ensure Oraxen is version 1.212.0+ (if using Oraxen)
5. Ensure ProtocolLib is version 5.4.0+ (if using ProtocolLib)
6. Start server

**No configuration changes needed - drop-in replacement!**

### Known Issues
- None

### Notes
- **Nexo 1.0.0**: This version has not been fully tested as it requires a premium license. The implementation compiles successfully but runtime behavior has not been verified. Community feedback welcome.
- **ProtocolLib Maven Coordinates**: ProtocolLib 5.4.0+ uses new Maven coordinates (net.dmulloy2 instead of com.comphenix.protocol). The build system has been updated to use Maven Central.

---

## Version 1.4.1 - Colored Glass & Safety Enhancements

### Release Date
2026-01-19

### Overview
Enhancement release adding colored glass support to the Glassing Beds feature and comprehensive safety documentation. The glass color now matches the bed color used for the explosion, allowing decorative builds with colored glass "paintings" in lava lakes.

### Changes

#### **New Features** ⭐

**Colored Glass Creation**
- **Bed Color Mapping**: Glass color matches the bed color used for explosion
  - WHITE beds → Clear glass (Material.GLASS, unstained)
  - RED beds → Red stained glass (Material.RED_STAINED_GLASS)
  - BLUE beds → Blue stained glass (Material.BLUE_STAINED_GLASS)
  - All 16 Minecraft bed colors supported
- **String Parsing Logic**: Extracts color from bed Material name (e.g., "RED_BED" → "RED")
- **Material Mapping**: Constructs stained glass material name (e.g., "RED" → "RED_STAINED_GLASS")
- **Fallback Safety**: Falls back to clear glass if Material.getMaterial() returns null
- **Decorative Builds**: Allows "painting" lava lakes with multicolored glass patterns

#### **Documentation Enhancements** 📚

**Safety Warnings Added (PLAY_INSTRUCTIONS.md)**
- **Overlapping Explosions**:
  - Warning that multiple bed explosions can destroy previously-created glass
  - Explosions destroy blocks before converting lava
  - Plan bed placements carefully to avoid overlap
- **Lava Flow Limitations**:
  - Not all lava flows guaranteed to stop
  - Only converts lava within 5-block radius
  - Hidden sources outside radius continue flowing
  - Broken glass from overlapping explosions allows new flows
- **Underground Lava Discovery**:
  - Use same caution as without glassing beds
  - Feature converts existing lava but doesn't prevent new flows
  - Always mine carefully around suspected lava lakes
  - Maintain fire resistance potions and escape routes
- **Ancient Debris Mining**:
  - Consider mining in different, safer areas
  - Don't rely on glassing beds as only safety measure
  - Use traditional safety methods (fire resistance, careful digging, escape routes)

**New FAQ Entries**
- "Why does lava keep flowing even after I use glassing beds?"
- "Is it safe to do ancient debris mining with glassing beds?"
- "What colors of glass can I create?"
- "Can I get clear glass instead of colored?"
- "Can I mix colors in one lava lake?"

**Example Updates**
- Added Example 4: Colored Glass demonstration in PLAY_INSTRUCTIONS.md
- Shows creating RED, BLUE, and clear glass in same lava lake

**Configuration Documentation**
- Updated config.yml with colored glass feature comment
- Explains white → clear, other colors → matching stained glass

#### **Code Changes** 🔧

**Modified: GlassingBedsListener.kt**
- Lines 133-143: Added bed color detection and glass type determination
  ```kotlin
  val bedType = explodedBlock.type
  val glassType = if (bedType == Material.WHITE_BED) {
      Material.GLASS  // White beds create clear glass
  } else {
      val bedColor = bedType.name.removeSuffix("_BED")
      Material.getMaterial("${bedColor}_STAINED_GLASS") ?: Material.GLASS
  }
  ```
- Line 153: Changed `block.type = Material.GLASS` to `block.type = glassType`
- Lines 162-165: Updated logging to show glass type created

### Technical Details

**Compatibility**
- ✅ 100% Backward Compatible - No breaking changes
- ✅ Works with ItemsAdder, Oraxen, and Nexo
- ✅ No configuration changes required (feature automatic)
- ✅ No database changes

**Material System**
- Uses Minecraft's Material enum for all bed and glass types
- Supports all 16 bed colors: WHITE, ORANGE, MAGENTA, LIGHT_BLUE, YELLOW, LIME, PINK, GRAY, LIGHT_GRAY, CYAN, PURPLE, BLUE, BROWN, GREEN, RED, BLACK
- 1:1 mapping to stained glass materials

**Performance**
- No performance impact - single Material lookup per explosion
- String manipulation is trivial (suffix removal + concatenation)
- Glass type determined once per explosion, applied to all converted blocks

### Upgrade Instructions

**From v1.4.0:**
1. Stop server
2. Replace CharmedChars-1.4.0.jar with CharmedChars-1.4.1.jar
3. Start server
4. **No configuration changes needed** - colored glass works automatically
5. Feature is automatic - all players can use it immediately

**From v1.3.2 or earlier:**
1. Follow standard upgrade to v1.4.0 first (see v1.4.0 changelog)
2. Then upgrade to v1.4.1 as above

### Testing

**Verified Scenarios:**
- ✅ WHITE beds create clear glass
- ✅ RED beds create red stained glass
- ✅ BLUE beds create blue stained glass
- ✅ All 16 bed colors map correctly
- ✅ Fallback to clear glass if Material.getMaterial() fails
- ✅ Logging shows correct glass type name
- ✅ Mixed colors work in same lava lake

### Known Issues

None currently reported.

### Credits

**Development**: StephanosBad
**AI-Assisted Development**: Claude Sonnet 4.5 (Anthropic)
- Colored glass feature design and implementation
- Safety documentation enhancements
- FAQ additions and example updates

All AI contributions include Co-Authored-By attribution in git commits.

---

## Version 1.4.0 - Glassing Beds Feature

### Release Date
2026-01-16

### Overview
Major feature release introducing the Glassing Beds system - a unique Nether mechanic where bed explosions convert nearby lava to glass, gated behind an operator sequence activation requirement. Adds strategic resource gathering and dimension control to enhance Nether gameplay.

### Changes

#### **New Features** ⭐

**Glassing Beds System**
- **Bed Explosion Mechanic**: Bed explosions in Nether or End convert lava blocks to glass within 5-block cubic radius
- **Feature Control**: Disabled by default, enabled per-server via `/glassingbeds enable` command
- **Admin Command**: `/glassingbeds enable/disable/status` with tab completion for operators
- **Lava Conversion**: Replaces both source and flowing lava blocks with glass blocks
- **Y-Level Restriction**: Only converts lava at or below Y=28 (configurable) to prevent lava ocean surface abuse
- **Radius**: 5-block cubic radius from explosion center (11x11x11 cube total)
- **Dimension Check**: Only works in Nether and End dimensions where beds naturally explode

**Operator Activation System** 🎯
- **Activation Requirement**: Players must activate glassing beds each time they enter the Nether
- **Sequence Detection**: Hit a line of 4 operator blocks (+, -, ×, ÷) with gold/pyrite tool
- **Validation Rules**:
  - Exactly 4 operators in a straight line (horizontal only)
  - All 4 must be different operators
  - All 4 must be the same color (cyan, magenta, or yellow)
  - Any order accepted ("+−×÷" or "÷×−+" both work)
  - Must be in Nether dimension
  - Requires gold or pyrite tool to activate
- **Block Consumption**: Successfully activated sequences consume all 4 operator blocks
- **Failure Behavior**: Invalid sequences break blocks naturally (drop as items if eligible per provider rules)
- **Visual Feedback**:
  - Success: Green bordered message "✦ Glassing Beds ACTIVATED! ✦"
  - Failure: Red error messages explaining validation failure reason
- **Session Reset**: Activation resets when player enters Nether (via portal, teleport, or respawn)
- **Per-Player Tracking**: Each player has independent activation status

**Bed Player Tracking** 🛏️
- **Two-Block Structure Handling**: Tracks both halves of bed structure when clicked
- **Reliable Identification**: Successfully identifies which player triggered bed explosion
- **Safety Fallback**: Prevents lava conversion if player cannot be identified
- **Location Key System**: Uses world name and block coordinates for tracking
- **Cleanup**: Automatically cleans up tracking data on player disconnect

**Event Detection Architecture** 🔧
- **Dual Event Handlers**: Uses both PlayerInteractEvent and BlockDamageEvent for maximum compatibility
- **PlayerInteractEvent** (LOWEST priority):
  - Primary detection method for Oraxen compatibility
  - Fires immediately on LEFT_CLICK_BLOCK action
  - Used for operator sequence detection
- **BlockDamageEvent** (LOWEST priority):
  - Fallback for Nexo compatibility when Paper block updates disabled
  - Same logic as PlayerInteractEvent handler
- **Oraxen/Nexo Compatible**: Works with all three custom item providers (ItemsAdder, Oraxen, Nexo)

#### **Configuration** 📝

**New Config Section** (config.yml):
```yaml
# Glassing Beds Feature
glassing-beds:
  # Enable/disable the glassing beds feature
  enabled: false

  # Maximum Y-level for lava-to-glass conversion
  # Only lava blocks at or below this Y-level will be converted to glass
  # Recommended: 28 (allows underground lava but not ocean surface at Y=31)
  max-y: 28
```

**ConfigManager Accessors**:
- `glassingBedsEnabled: Boolean` - Feature toggle (default: false)
- `glassingBedsMaxY: Int` - Y-level cap (default: 28)

#### **Commands** 💬

**New Command**: `/glassingbeds <subcommand>`
- **Subcommands**:
  - `enable` - Enable lava-to-glass conversion on bed explosions
  - `disable` - Disable the glassing beds feature
  - `status` - Check if feature is enabled or disabled
- **Permission**: `charmedchars.admin` (operators only)
- **Aliases**: None
- **Tab Completion**: Suggests subcommands for operators with permission
- **Feedback**: Colored bordered messages with clear status updates
- **Config Persistence**: Changes saved to config.yml automatically

#### **Technical Implementation** 🔧

**File Structure**:
- `GlassingBedsListener.kt` (156 lines) - Main feature logic
  - Bed interaction tracking
  - Player identification
  - Activation checking
  - Lava conversion
- `OperatorActivationListener.kt` (355 lines) - Activation system
  - Operator sequence detection
  - Direction scanning (4 cardinal directions)
  - Sequence validation
  - Block consumption
  - Session reset handling
- `GlassingBedsCommand.kt` (214 lines) - Admin command
  - Enable/disable/status subcommands
  - Tab completion
  - Config modification

**Sequence Detection Algorithm**:
1. Player hits operator block with gold/pyrite tool
2. Scan 4 cardinal directions (±X, ±Z) for adjacent operator blocks
3. If adjacent found, scan bidirectionally along that axis
4. Collect all operator blocks and their colors in line
5. Validate: exactly 4, all different, same color, in Nether
6. Success: Remove blocks, set activation flag, send message
7. Failure: Send error message, blocks break naturally

**Session Reset Logic**:
- **PlayerChangedWorldEvent** (MONITOR priority) - Primary reset mechanism
  - Fires reliably for portal travel between dimensions
  - Checks if player entered Nether (any environment change TO Nether)
  - Removes player activation status immediately
- **PlayerMoveEvent** (MONITOR priority) - Fallback for non-portal entry
  - Detects dimension change from non-Nether to Nether
  - Handles teleport, command-based entry
- **PlayerQuitEvent** - Memory leak prevention
  - Cleans up activation state on disconnect
- **PlayerRespawnEvent** - Death handling
  - Always resets activation on death (new session)

### Impact

**Compatibility**
- **100% Backward Compatible**: Existing servers work without changes
- **No Database Changes**: Structure database format unchanged
- **Feature Opt-In**: Disabled by default, no gameplay changes unless enabled
- **No Breaking Changes**: All existing commands and features unchanged

**Gameplay Impact**
- **New Nether Strategy**: Bed-based lava removal becomes viable with activation cost
- **Resource Sink**: Requires operator blocks to activate each Nether visit
- **Risk/Reward**: Bed explosions still dangerous, activation adds strategic layer
- **Dimension Control**: Only works in dimensions where beds naturally explode

**Server Owner Benefits**
- **Optional Feature**: Can be left disabled for vanilla-like gameplay
- **Configurable Y-Level**: Adjust max-y to control lava ocean abuse
- **Admin Control**: Enable/disable via command without restart
- **Clear Permissions**: charmedchars.admin for full control

### Files Modified

**Core Listeners**:
- `GlassingBedsListener.kt` - NEW: Bed explosion and lava conversion
- `OperatorActivationListener.kt` - NEW: Activation sequence system

**Commands**:
- `GlassingBedsCommand.kt` - NEW: Admin control command

**Configuration**:
- `ConfigManager.kt` - Added glassingBedsEnabled and glassingBedsMaxY accessors
- `config.yml` - Added glassing-beds configuration section

**Plugin Registration**:
- `CharmedChars.kt` - Registered both listeners and command with tab completion
- `plugin.yml` - Added glassingbeds command definition with permission

### Upgrade Notes

**From v1.3.2**:
1. Download CharmedChars-1.4.0.jar
2. Replace old JAR in `plugins/` folder
3. Restart server
4. Feature is disabled by default - no gameplay changes
5. Run `/glassingbeds enable` to activate feature
6. Configure max-y in config.yml if desired

**For Server Admins**:
- Feature is opt-in - no automatic changes to gameplay
- Test activation system with operator blocks first
- Consider Y-level restriction for your world height
- Educate players about activation requirement

**For Players**:
- Feature requires server admin to enable first
- Must activate by hitting 4 different operator blocks each Nether visit
- Activation resets when leaving and re-entering Nether
- Works with gold or pyrite tools

### Known Issues

None currently reported.

### Development Notes

**AI-Assisted Development**:
- Glassing Beds feature developed with assistance from Claude (Anthropic)
- Operator activation system designed with AI guidance
- Bed tracking logic and event priority fixes implemented with AI
- All AI contributions include Co-Authored-By attribution in git commits

**Testing**:
- Tested on Oraxen server with full portal cycle
- Verified bed tracking with two-block structure
- Confirmed activation reset on dimension change
- Validated Y-level restriction behavior

---

## Version 1.3.2 - Oraxen Compatibility & Behavior Consistency

### Release Date
2026-01-13

### Overview
Compatibility release adding Oraxen support for number scoring and ensuring consistent block behavior across all three providers. Number blocks now work identically to letter blocks, with proper tool checking and item dropping in all dimensions.

### Changes

#### **Critical Fixes** 🐛

**Fixed Number Scoring on Oraxen (PlayerInteractEvent Support)**
- **Problem**: Number scoring only used BlockDamageEvent, but Oraxen works better with PlayerInteractEvent for custom NoteBlocks
- **Impact**: Number blocks didn't score on Oraxen servers while letter blocks worked fine
- **Root Cause**: Letter spelling used BOTH PlayerInteractEvent and BlockDamageEvent, but number scoring only used BlockDamageEvent
- **Fix**: Added PlayerInteractEvent handler to both number game listeners matching letter system
- **Changes**:
  - Added `onInteractNumberBlock()` method handling LEFT_CLICK_BLOCK (primary, Oraxen-compatible)
  - Kept `onNumberBlockDamage()` method for Nexo compatibility (Paper block updates disabled)
  - Extracted shared logic into `processNumberSequenceScoring()` method
- **Files**: `FortressNumberGameListener.kt`, `BastionNumberGameListener.kt`
- **Result**: Number scoring now works on all three providers (ItemsAdder, Oraxen, Nexo)

**Number Blocks Drop in Overworld/End**
- **Problem**: Number blocks only functioned in the Nether, causing confusion in other dimensions
- **Impact**: Players hitting 3-digit sequences in Overworld/End would see no feedback
- **Fix**: Added dimension check AFTER sequence detection to drop blocks as items with feedback message
- **Behavior**:
  - Overworld/End: "Number blocks can only be used in the Nether! Blocks dropped."
  - Nether (outside fortress/bastion): "Number sequence detected, but you're not in a fortress or bastion! Blocks dropped."
  - Nether (in fortress/bastion): Normal game mechanics (rewards/explosion/feedback)
- **Files**: `FortressNumberGameListener.kt:130-156`
- **Result**: Number blocks now recoverable like letter blocks when used outside intended location

**Consistent Block Breaking Behavior Across Providers**
- **Problem**: Number blocks always cancelled BlockBreakEvent, making them unbreakable with non-gold tools
- **Impact**: Players couldn't break misplaced number blocks with correct tools (pickaxe/axe) like they could with letter blocks
- **Fix**: Removed `event.isCancelled = true` to match letter block behavior
- **Behavior by Provider**:
  - **ItemsAdder**: Purple warning, prevents breaking with wrong tools (protected)
  - **Oraxen**: Block breaks according to tool whitelist (drops if correct tool, vanishes if wrong)
  - **Nexo**: Block breaks according to tool whitelist (drops if correct tool, vanishes if wrong)
- **Files**: `FortressNumberGameListener.kt:333-350`, `BastionNumberGameListener.kt:290-307`
- **Result**: Number blocks behave identically to letter blocks across all providers

#### **Code Quality** 📝

**Event Handler Architecture Matches Letter System**
- Both number listeners now use dual event handlers like letter spelling
- Shared scoring logic in `processNumberSequenceScoring()` method
- Consistent debug logging across all event handlers
- Provider abstraction layer used consistently

**Comprehensive Debug Logging**
- Added event fire detection logs to diagnose provider-specific issues
- Logs show which event triggered (PlayerInteractEvent vs BlockDamageEvent)
- Tool and block type logged at event entry points
- Sequence detection progress logged

### Impact

**Compatibility**
- **100% Backward Compatible**: Existing servers work without changes
- **No Database Changes**: Structure database format unchanged
- **No Config Changes**: Existing config.yml files remain valid
- **No Breaking Changes**: All commands and features unchanged

**Gameplay Improvements**
- Number scoring now works on Oraxen servers (previously broken)
- Number blocks recoverable in Overworld/End (no permanent loss)
- Consistent breaking behavior with correct tools (pickaxe/axe)
- Identical user experience between letter and number systems

### Files Modified

**Number Game Listeners**:
- `FortressNumberGameListener.kt` - PlayerInteractEvent support, dimension handling, break behavior
- `BastionNumberGameListener.kt` - PlayerInteractEvent support, dimension handling, break behavior

**Version & Deployment**:
- `gradle.properties` - Version bump to 1.3.2
- `DEPLOY_CLEAN_JAR.bat` - Updated version and release notes
- `README.md` - Updated version reference
- `VERSION.md` - This file

### Upgrade Notes

**From v1.3.1**:
1. Download CharmedChars-1.3.2.jar
2. Replace old JAR in `plugins/` folder
3. Restart server
4. Number scoring will now work on Oraxen
5. Number blocks can be broken with correct tools

**Oraxen Users**:
- Critical fix - number scoring now works identically to letter spelling
- Use PlayerInteractEvent (left-click) for immediate scoring
- Blocks drop as items in Overworld/End for recovery

**All Providers**:
- Number blocks can now be broken with correct tools per provider config
- Matches letter block behavior exactly

### Development Notes

**AI-Assisted Development**:
- All compatibility fixes developed with assistance from Claude (Anthropic)
- Event handler architecture improvements guided by AI analysis
- All AI contributions include Co-Authored-By attribution in git commits

---

## Version 1.3.1 - Critical Number Scoring Fix

### Release Date
2026-01-12

### Overview
Critical bug fix release resolving number game scoring issues with Nexo provider. Changes number scoring to execute on hit (BlockDamageEvent) instead of break, matching the letter spelling system. Fixes hardcoded namespace bug that prevented number recognition with non-charmedchars namespaces.

### Changes

#### **Bug Fixes** 🐛

**Fixed NoClassDefFoundError with Nexo Provider**
- **Problem**: Number game listeners directly called ItemsAdder API even when Nexo was installed
- **Impact**: Game crashed when hitting/breaking number blocks with Nexo: `java.lang.NoClassDefFoundError: dev/lone/itemsadder/api/CustomStack`
- **Fix**: Updated both listeners to use `CustomItemProviderManager` abstraction layer
- **Files**: `FortressNumberGameListener.kt`, `BastionNumberGameListener.kt`
- **Result**: Number games now work correctly with all three providers (ItemsAdder, Oraxen, Nexo)

**Fixed Hardcoded Namespace Bug in Number Recognition**
- **Problem**: Number block recognition hardcoded "charmedchars:" namespace check
- **Impact**: Number blocks wouldn't work with Oraxen (uses "oraxen:" namespace) or ItemsAdder (might use "itemsadder:")
- **Fix**: Changed to namespace-agnostic parsing like letter block system
- **Before**: `if (!namespacedId.startsWith("charmedchars:")) return null`
- **After**: `val parts = namespacedId.split(":")` (works with any namespace)
- **Files**: `FortressNumberGameListener.kt:456-475`, `BastionNumberGameListener.kt:320-345`
- **Result**: Number blocks now work identically to letter blocks across all providers

**CRITICAL: Number Scoring Now Happens on Hit (Not Break)**
- **Problem**: Number scoring used BlockBreakEvent (break) while letter scoring used BlockDamageEvent (hit)
- **Impact**: Scoring didn't trigger on hit, inconsistent behavior between systems
- **Fix**: Moved ALL scoring logic from BlockBreakEvent to BlockDamageEvent in both listeners
- **Changes**:
  - `BlockDamageEvent` (on hit): Now executes full scoring logic (rewards, explosions, feedback)
  - `BlockBreakEvent` (on break): Now only prevents breaking to avoid item duplication
- **Files**: `FortressNumberGameListener.kt`, `BastionNumberGameListener.kt`
- **Result**: Number scoring now works identically to letter spelling - immediate execution on hit

**Prevents Item Duplication from Breaking Number Blocks**
- **Problem**: Players could break number blocks to get items instead of scoring
- **Fix**: BlockBreakEvent now cancels if block is a number block
- **Result**: Number blocks can only be removed via proper scoring with valid tools

#### **Code Quality** 📝

**Consistent Behavior Between Letter and Number Systems**
- Both systems now use BlockDamageEvent for scoring
- Both systems use BlockBreakEvent to prevent normal breaking
- Both systems use provider abstraction layer consistently
- Namespace-agnostic block recognition in both systems

### Impact

**Compatibility**
- **100% Backward Compatible**: Existing servers work without changes
- **No Database Changes**: Structure database format unchanged
- **No Config Changes**: Existing config.yml files remain valid
- **No Breaking Changes**: All commands and features unchanged

**Gameplay Improvements**
- Number scoring now responds immediately on hit (like letters)
- Consistent experience between letter spelling and number guessing
- Works correctly with all three providers (ItemsAdder, Oraxen, Nexo)
- No more crashes with Nexo provider

### Files Modified

**Number Game Listeners**:
- `FortressNumberGameListener.kt` - Provider abstraction, namespace fix, scoring on hit
- `BastionNumberGameListener.kt` - Provider abstraction, namespace fix, scoring on hit

**Version & Deployment**:
- `gradle.properties` - Version bump to 1.3.1
- `DEPLOY_CLEAN_JAR.bat` - Updated version and release notes
- `README.md` - Added Nexo to all documentation, updated version
- `VERSION.md` - This file

### Upgrade Notes

**From v1.3.0**:
1. Download CharmedChars-1.3.1.jar
2. Replace old JAR in `plugins/` folder
3. Restart server
4. Number scoring will now work on hit (not break)
5. All three providers now fully supported

**Nexo Users**:
- Critical fix - this version resolves all Nexo compatibility issues
- Number games now work correctly without crashes
- No manual configuration changes needed

### Development Notes

**AI-Assisted Development**:
- All bug fixes developed with assistance from Claude (Anthropic)
- Provider abstraction consistency improvements guided by AI
- All AI contributions include Co-Authored-By attribution in git commits

---

## Version 1.3.0 - Nexo Integration & Fortune Enchantment Support

### Release Date
2026-01-01

### Overview
Major feature release adding full Nexo integration as a third custom item provider option, Fortune enchantment support for drop rate bonuses, copper tool compatibility for Oraxen, and universal 256x256 texture support for all providers.

### Changes

#### **New Features** ⭐

**Nexo Support - Third Custom Item Provider Option**
- **Full Nexo Integration**: Complete support for Nexo as an alternative to ItemsAdder or Oraxen
- **Paper Configuration Requirements**: Automatically generates Paper-compatible configuration files
- **Auto-Setup Command**: `/nexosetup` automatically configures all 128 custom items
- **Block Model Generation**: Generates proper Nexo block model configurations
- **Texture Management**: Automatically copies all 128 texture files to Nexo's resource pack folder
- **Recipe Generation**: Creates all pyrite crafting recipes in Nexo format
- **Force Flag**: `/nexosetup force` overwrites existing configurations
- **File**: `src/main/kotlin/org/stephanosbad/charmedChars/integration/NexoSetup.kt`
- **Command**: `src/main/kotlin/org/stephanosbad/charmedChars/commands/SetupNexoCommand.kt`
- **Provider**: `src/main/kotlin/org/stephanosbad/charmedChars/integration/NexoProvider.kt`

**Fortune Enchantment Support** 🎯
- **Critical Fix**: Fortune enchantment now correctly increases letter block drop rates
- **Drop Rate Scaling**: Fortune I/II/III now properly applies multipliers to drop chances
- **Compatibility**: Works alongside existing Looting enchantment bonuses
- **File**: `src/main/kotlin/org/stephanosbad/charmedChars/items/ItemManager.kt`

**Copper Tool Support for Oraxen** 🔧
- **Minecraft 1.21.9+ Support**: Added copper tools to Oraxen break whitelist
- **Tool Types**: All copper pickaxes and axes now work with letter blocks
- **Documentation**: Updated README and setup guides with copper tool information
- **Provider Behavior Differences**: Comprehensive documentation of ItemsAdder vs Oraxen vs Nexo behavior

**Universal 256x256 Texture System** 🎨
- **Cross-Provider Compatibility**: All textures downscaled to 256x256 for universal support
- **Oraxen 1.203+ Compatibility**: Meets Oraxen's texture resolution requirements
- **Consistent Experience**: Same visual quality across all three providers
- **Python Script**: `downscale_textures_for_oraxen.py` for automated texture conversion
- **Dual Texture Sets**: Maintains both 512x512 (ItemsAdder/Nexo) and 256x256 (Oraxen) versions

#### **Bug Fixes** 🐛

**Fixed Fortune Enchantment Detection**
- **Problem**: Fortune enchantment on tools was not being detected, so drop rates weren't increased
- **Impact**: Players using Fortune tools received standard drop rates instead of boosted rates
- **Fix**: Added proper Fortune enchantment detection in drop calculation logic
- **File**: `src/main/kotlin/org/stephanosbad/charmedChars/items/ItemManager.kt`
- **Result**: Fortune I/II/III now correctly apply their respective multipliers

**Fixed Oraxen Invisible Block Issue**
- **Problem**: Breaking Oraxen letter blocks could sometimes result in invisible blocks
- **Impact**: Players experienced visual glitches after breaking blocks
- **Fix**: Improved block break event handling for Oraxen provider
- **Note**: This commit was later reverted and fixed with a different approach

**Fixed Config Generation**
- **Problem**: Plugin wasn't generating complete default config on first run
- **Impact**: New installations had incomplete configuration files
- **Fix**: ConfigManager now properly copies full default config from resources
- **File**: `src/main/kotlin/org/stephanosbad/charmedChars/utility/ConfigManager.kt`
- **Result**: First-time setup now generates complete config.yml with all default values

#### **Documentation Updates** 📝

**Comprehensive Multi-Provider Documentation**
- **NEXO_SETUP.md**: NEW - Complete Nexo setup guide with installation instructions
- **README.md**: Updated with Nexo references and copper tool information
- **HANGAR_SHOWCASE.md**: Updated with three-provider support details
- **ORAXEN_SETUP.md**: Added copper tool support information
- **PLAY_INSTRUCTIONS.md**: Updated with Fortune enchantment information

**New Documentation Files**:
- `NEXO_SETUP.md` - Complete Nexo setup guide
- `DEPLOY_AND_TEST.md` - Development deployment workflow

### Impact

**Compatibility**
- **100% Backward Compatible**: Existing ItemsAdder and Oraxen servers work without changes
- **No Breaking Changes**: All existing commands, features, and APIs unchanged
- **No Database Changes**: Structure database format unchanged
- **No Config Changes**: Existing config.yml files remain valid

**Server Owner Benefits**
- **Three Provider Options**: Choose between ItemsAdder, Oraxen, or Nexo
- **Fortune Enchantment**: Players can now use Fortune tools for better drop rates
- **Copper Tools**: Minecraft 1.21.9+ servers can use new copper tools (Oraxen)
- **Consistent Textures**: All providers now use compatible texture resolutions

### Files Modified

**Core Integration Layer**:
- `NexoProvider.kt` - NEW: Nexo implementation
- `NexoSetup.kt` - NEW: Nexo setup command
- `SetupNexoCommand.kt` - NEW: Command handler
- `CustomItemProviderManager.kt` - Updated for Nexo
- `OraxenSetup.kt` - Copper tool support

**Gameplay Systems**:
- `ItemManager.kt` - Fortune enchantment support
- `BastionNumberGameListener.kt` - Enhanced validation
- `FortressNumberGameListener.kt` - Enhanced validation

**Configuration**:
- `ConfigManager.kt` - Improved config generation
- `ConfigDataHandler.kt` - Enhanced data handling
- `config.yml` - Updated default configuration

**Documentation**:
- `NEXO_SETUP.md` - NEW: Nexo setup guide
- `DEPLOY_AND_TEST.md` - NEW: Development workflow
- `VERSION.md` - This file

### Upgrade Notes

**From v1.2.0**:
1. Download CharmedChars-1.3.0.jar
2. Replace old JAR in `plugins/` folder
3. Restart server
4. Fortune enchantment will now work on tools

**Switching to Nexo**:
1. Remove existing provider plugin
2. Install Nexo plugin
3. Install CharmedChars-1.3.0.jar
4. Run `/nexosetup`
5. Run `/nexo reload`
6. Restart server

### Development Notes

**AI-Assisted Development**:
- Nexo integration developed with assistance from Claude (Anthropic)
- Fortune enchantment fix implemented with AI guidance
- All AI contributions include Co-Authored-By attribution in git commits

---

## Version 1.2.0 - Oraxen Compatibility

### Release Date
2025-12-14

### Overview
Major feature release adding full support for Oraxen as an alternative to ItemsAdder. Introduces a custom item provider abstraction layer that allows server owners to choose between two premium custom item providers: ItemsAdder or Oraxen (both require purchase, though Oraxen has public source code).

### Changes

#### **New Features** ⭐

**Oraxen Support - Alternative to ItemsAdder**
- **IMPORTANT**: Both ItemsAdder and Oraxen are premium plugins requiring purchase for server use
- **Custom Item Provider Abstraction Layer**: Complete abstraction separating core plugin logic from custom item provider implementation
- **Dual Provider Support**: Works with either ItemsAdder OR Oraxen (not both, not neither)
- **Automatic Provider Detection**: Plugin automatically detects which custom item provider is installed at runtime
- **Safety Checks**: Refuses to load if both providers are installed or neither is installed, with clear error messages
- **File**: `src/main/kotlin/org/stephanosbad/charmedChars/integration/CustomItemProvider.kt`

**New Command: /oraxensetup**
- **Automatic Oraxen Configuration**: One-command setup for Oraxen integration
- **Generates 128 Items**: Automatically creates all 123 letter/number blocks + 5 pyrite items
- **Block Model JSON Generation**: Generates proper Oraxen block model JSONs for all items
- **Texture Copying**: Automatically copies all 128 texture files to Oraxen's pack folder
- **Recipe Generation**: Creates all pyrite crafting recipes in Oraxen format
- **Force Flag**: `/oraxensetup force` overwrites existing configurations
- **File**: `src/main/kotlin/org/stephanosbad/charmedChars/integration/OraxenSetup.kt`

**Abstraction Layer Architecture**
- **CustomItemProvider Interface**: Unified interface for all custom item operations
  - `getCustomItem()` - Retrieve custom item by namespaced ID
  - `getNamespacedId()` - Get custom item ID from ItemStack
  - `getProviderName()` - Get provider name ("ItemsAdder" or "Oraxen")
- **CustomItemProviderManager**: Singleton managing provider lifecycle
  - Auto-detects installed provider during plugin initialization
  - Validates only one provider is present
  - Provides global access to provider instance
- **ItemsAdderProvider**: Implementation for ItemsAdder API
- **OraxenProvider**: Implementation for Oraxen API

**Technical Implementation Details**

Block Model Generation (Oraxen):
```kotlin
// Oraxen requires explicit block model JSONs
// CharmedChars auto-generates these during /oraxensetup
{
  "parent": "block/cube_all",
  "textures": {
    "all": "charmedchars:block/cyan/a"
  }
}
```

Provider Detection Logic:
```kotlin
// Checks for both providers at startup
val hasItemsAdder = Bukkit.getPluginManager().getPlugin("ItemsAdder") != null
val hasOraxen = Bukkit.getPluginManager().getPlugin("Oraxen") != null

// Validates exactly one provider
if (hasItemsAdder && hasOraxen) {
    error("Both ItemsAdder and Oraxen detected - install only ONE")
}
if (!hasItemsAdder && !hasOraxen) {
    error("No custom item provider found - install ItemsAdder OR Oraxen")
}
```

#### **Documentation Updates** 📝

**Comprehensive Documentation Overhaul**
- **ORAXEN_SETUP.md**: New complete setup guide for Oraxen users
  - Step-by-step installation instructions
  - Command reference and troubleshooting
  - Configuration examples
  - Comparison with ItemsAdder workflow

- **HANGAR_SHOWCASE.md**: Updated showcase documentation
  - Dual provider setup instructions
  - Clear choice between two premium providers (ItemsAdder and Oraxen)
  - Updated commands table with /oraxensetup
  - Abstraction layer technical details
  - Updated version history with v1.2.0 features

- **README.md**: Updated main documentation
  - Provider selection guidance
  - Installation steps for both providers
  - Updated technical details section

- **Test Documentation**: Updated test comments
  - WordValidationTest: Updated to reflect custom item provider abstraction
  - SequenceDetectionTest: Updated block identification documentation

**New Documentation Files**:
- `ORAXEN_SETUP.md` - Complete Oraxen setup guide
- Integration test suite documentation

### Impact

**Compatibility**
- **100% Backward Compatible**: Existing ItemsAdder servers work without changes
- **No Breaking Changes**: All existing commands, features, and APIs unchanged
- **No Database Changes**: Structure database format unchanged
- **No Config Changes**: config.yml format unchanged

**Server Owner Benefits**
- **Choice**: Server owners can choose between two premium custom item providers
- **Flexibility**: Both providers are premium but offer different features and pricing
- **Migration Path**: Can switch between providers by changing plugin + running setup command
- **Same Features**: All CharmedChars features work identically with both providers
- **Public Source**: Oraxen has public source code (though still requires purchase for use)

**Technical Quality**
- **Clean Abstraction**: Provider-specific code isolated in dedicated classes
- **Easy Maintenance**: Future provider support can be added without core changes
- **Comprehensive Tests**: New integration test suite for both providers
- **Robust Error Handling**: Clear error messages for misconfiguration

### Files Modified

**Core Integration Layer**:
- `src/main/kotlin/org/stephanosbad/charmedChars/integration/CustomItemProvider.kt` - NEW: Provider interface
- `src/main/kotlin/org/stephanosbad/charmedChars/integration/CustomItemProviderManager.kt` - NEW: Provider manager
- `src/main/kotlin/org/stephanosbad/charmedChars/integration/ItemsAdderProvider.kt` - NEW: ItemsAdder implementation
- `src/main/kotlin/org/stephanosbad/charmedChars/integration/OraxenProvider.kt` - NEW: Oraxen implementation
- `src/main/kotlin/org/stephanosbad/charmedChars/integration/OraxenSetup.kt` - NEW: Oraxen setup command
- `src/main/kotlin/org/stephanosbad/charmedChars/commands/OraxenSetupCommand.kt` - NEW: Command handler

**Plugin Initialization**:
- `src/main/kotlin/org/stephanosbad/charmedChars/CharmedChars.kt` - Provider detection and initialization

**Documentation**:
- `ORAXEN_SETUP.md` - NEW: Oraxen setup guide
- `HANGAR_SHOWCASE.md` - Updated with dual provider support
- `README.md` - Updated installation instructions
- `VERSION.md` - This file (added v1.2.0 release notes)
- `gradle.properties` - Version bump to 1.2.0
- `BUILD.md` - Updated JAR filename references
- `TROUBLESHOOTING.md` - Updated JAR filename references
- `DEPLOY_CLEAN_JAR.bat` - Updated deployment script
- `verify_jar.bat` - Updated JAR filename
- `verify_jar_correct.bat` - Updated JAR filename
- `cleanup_uppercase.bat` - Updated JAR filename

**Test Suite**:
- `src/test/kotlin/org/stephanosbad/charmedChars/integration/CustomItemProviderTest.kt` - NEW: Provider interface tests
- `src/test/kotlin/org/stephanosbad/charmedChars/integration/CustomItemProviderManagerTest.kt` - NEW: Manager tests
- `src/test/kotlin/org/stephanosbad/charmedChars/integration/OraxenSetupTest.kt` - NEW: Oraxen setup tests
- `src/test/kotlin/org/stephanosbad/charmedChars/items/WordValidationTest.kt` - Updated comments
- `src/test/kotlin/org/stephanosbad/charmedChars/listeners/SequenceDetectionTest.kt` - Updated comments

### Upgrade Notes

**From v1.1.5 (ItemsAdder Users)**:
1. **No Changes Required**: Drop-in replacement
2. Download CharmedChars-1.2.0.jar
3. Replace old JAR in `plugins/` folder
4. Restart server
5. Plugin will auto-detect ItemsAdder and work normally
6. All existing data, configs, and resource packs unchanged

**From v1.1.5 (Switching to Oraxen)**:
1. Remove ItemsAdder from `plugins/` folder
2. Install Oraxen plugin
3. Install CharmedChars-1.2.0.jar
4. Start server
5. Run `/oraxensetup` to configure Oraxen
6. Run `/oraxen reload all` to load items
7. Restart server for full effect
8. Players will receive new resource pack

**New Installations**:
1. Choose **ONE** custom item provider:
   - **ItemsAdder** (premium plugin): Purchase from SpigotMC
   - **Oraxen** (premium plugin with public source): Purchase from SpigotMC
   - **IMPORTANT**: Both are premium plugins requiring purchase for server use
2. Install chosen provider + CharmedChars
3. Run setup command:
   - ItemsAdder: `/iasetup` then `/iazip`
   - Oraxen: `/oraxensetup` then `/oraxen reload all`
4. Restart server

**Important Notes**:
- **Do NOT install both** ItemsAdder and Oraxen - plugin will refuse to load
- **Must install one** - plugin requires a custom item provider
- **Resource pack regeneration**: Switching providers requires new resource pack generation
- **No data loss**: Structure database and player data preserved during provider switch

### Known Issues

None currently reported.

### Development Notes

**Architecture Design**:
- Provider abstraction pattern separates concerns cleanly
- Each provider implementation encapsulates provider-specific API calls
- Manager pattern provides global access point while controlling lifecycle
- Interface-based design allows easy addition of future providers

**Testing Strategy**:
- Integration tests mock provider behavior
- Test both ItemsAdder and Oraxen code paths
- Verify provider detection logic
- Validate configuration generation

**AI-Assisted Development**:
- Oraxen compatibility feature developed with assistance from Claude (Anthropic)
- Custom item provider abstraction architecture designed with AI guidance
- All AI contributions include Co-Authored-By attribution in git commits
- Comprehensive documentation generated with AI assistance

---

## Version 1.1.5 - Bug Fix Release

### Release Date
2025-12-07

### Overview
Bug fix release addressing ItemsAdder setup failure and comprehensive documentation updates.

### Changes

#### **Bug Fixes** 🐛

**Fixed: ItemsAdder Data folder creation failure**
- **Problem**: `/iasetup` command would fail if ItemsAdder's `data` folder didn't exist
- **Impact**: Users had to manually create the folder before running setup
- **Fix**: Added automatic `data` folder creation in `ItemsAdderSetup.enableNamespace()`
- **File**: `src/main/kotlin/org/stephanosbad/charmedChars/integration/ItemsAdderSetup.kt:290-293`
- **Result**: Setup now works on first run without manual intervention

**Technical Details:**
```kotlin
// Added before writing items_packs.yml:
if (!itemsAdderDataFolder.exists()) {
    itemsAdderDataFolder.mkdirs()
}
```

#### **Documentation Updates** 📝

**Comprehensive documentation review and updates to accurately reflect all gameplay features:**

- **README.md**:
  - Added pyrite tools to "How to Play" section
  - Added minimum word lengths (3 same-color, 4 multi-color)
  - Added Nether Challenge section
  - Added missing commands (`/structurecode`, `/structuredb list`, `/structuredb purge`)
  - Updated Technical section with accurate counts (128 items: 123 blocks + 5 pyrite items)
  - Added SQLite database mention

- **HANGAR_SHOWCASE.md**:
  - Updated "Custom Blocks" to "Custom Blocks & Items"
  - Added 5 pyrite items to technical details
  - Clarified total: 128 custom items

- **QUICK_SETUP.md**:
  - Updated `/iasetup` description to mention pyrite.yml
  - Corrected texture count: 128 files (123 blocks + 5 pyrite items)
  - Added "Enables charmedchars namespace" step
  - Updated `/iazip` description to mention item models

- **PLAY_INSTRUCTIONS.md**:
  - Added comprehensive "Nether Structure Number Guessing Game" section (232 lines)
  - Covers gameplay mechanics, strategy tips, commands, rewards, FAQ
  - Updated "Getting Started Checklist" with correct minimum word sizes

### Impact
- **Setup Process**: Now fully automated - no manual folder creation needed
- **Documentation**: All files now accurately represent complete feature set
- **Compatibility**: 100% backward compatible with v1.1.4
- **No Database Changes**: All player data preserved
- **No Config Changes**: All settings remain the same

### Files Modified
- `ItemsAdderSetup.kt` - Bug fix (4 lines added)
- `VERSION.md` - This file
- `README.md` - Complete feature documentation
- `HANGAR_SHOWCASE.md` - Accurate item counts and features
- `QUICK_SETUP.md` - Correct setup step descriptions
- `PLAY_INSTRUCTIONS.md` - Added Nether game section, updated checklist

### Upgrade Notes
- **From v1.1.4**: Drop-in replacement, no changes needed
- **Setup Improvement**: `/iasetup` now creates necessary folders automatically
- **Documentation**: All gameplay features now properly documented
- **No Breaking Changes**: Full backward compatibility

---

## Version 1.1.4 - Code Cleanup & Refactoring

### Release Date
2025-12-01

### Overview
Internal code cleanup release removing dead code and improving code clarity. No functional changes or new features.

### Changes

#### **Dead Code Removal** 🧹
Removed unused functions, imports, and empty structures to improve maintainability.

**Removed Functions (6 total):**
- `ItemManager.getNoteblockNumber()` - Legacy note block method (replaced by getCustomVariation)
- `ItemManager.checkLateralBlocks()` - Refactored inline into letterBlockBreak method
- `StructureDatabase.deleteStructureById()` - Unused public API (deleteStructureByNumber used instead)
- `StructureData.getLocationKey()` - Unused utility function
- `StructureType.fromString()` - Kotlin stdlib valueOf() used instead
- `ItemManager` empty companion object - Leftover from refactoring

**Removed Imports:**
- `BlockColor.kt` - Unused `kotlin.random.Random` import

#### **Code Clarity Improvements** 📝
Renamed 23 unused interface parameters with underscore prefix for clarity.

**Affected Commands:**
- CharBlock, ReloadCommand, VersionCommand
- ItemsAdderStatusCommand, SetupItemsAdderCommand
- StructureCodeCommand, StructureDatabaseCommand

**Example:**
```kotlin
// Before:
override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>)

// After:
override fun onCommand(sender: CommandSender, _command: Command, _label: String, _args: Array<out String>)
```

### Impact
- **Lines Removed:** 113 lines
- **Lines Added:** 18 lines
- **Net Reduction:** 95 lines of code
- **Files Modified:** 12 files
- **Tests:** All 131 tests passing ✅
- **Build:** Successful ✅

### Upgrade Notes
- **From v1.1.3:** Drop-in replacement, no changes needed
- **Compatibility:** 100% backward compatible
- **No Database Changes:** All player data preserved
- **No Config Changes:** All settings remain the same

---

## Version 1.1.3 - Brass-Colored Pyrite Textures

### Release Date
2025-11-21

### Overview
Minor visual update improving the pyrite textures to better distinguish them from vanilla gold items.

### Changes

#### **Updated Pyrite Textures** 🎨
Pyrite items now feature a brass-like metal color instead of bright gold.

- **Color:** Warmer, coppery-golden brass tone (hue shifted to 88%)
- **Saturation:** Slightly reduced (95%) for a more subdued appearance
- **Visual Identity:** Better represents "fool's gold" (pyrite) vs real gold
- **Affected Items:**
  - pyrite_ingot.png - Brass-colored ingot
  - pyrite_pickaxe.png - Warmer metal head
  - pyrite_axe.png - Coppery-golden blade
  - pyrite_shovel.png - Brass-colored spade
  - pyrite_hoe.png - Warmer brass tone

### Technical Details
- Applied ImageMagick color transformation: `-modulate 100,95,88`
- Textures auto-copied by `/iasetup` command
- Resource pack regeneration required with `/iazip`

### Upgrade Notes
- **From v1.1.2:** Drop-in replacement, no config changes needed
- **Resource Pack:** Regenerate with `/iazip` after update to see new textures
- **Existing Items:** Already placed pyrite tools will show new textures automatically

---

## Version 1.1.2 - Pyrite (Fool's Gold) System & Gameplay Improvements

### Release Date
2025-11-20

### Overview
Major feature release introducing the Pyrite material system - an iron-tier alternative to gold tools with identical CharmedChars functionality. Includes word length validation rules to improve gameplay balance.

### New Features

#### **Pyrite (Fool's Gold) Material System** ⭐
A craftable alternative to gold tools with better durability but same CharmedChars functionality.

**Crafting:**
- Pyrite Ingot: 1 Iron Ingot + 1 Redstone (shapeless)
- Tools: Standard recipes using Pyrite Ingots + Sticks (same patterns as vanilla tools)

**Items:**
- `charmedchars:pyrite_ingot` - Crafting material
- `charmedchars:pyrite_pickaxe` - 250 durability, iron-tier stats
- `charmedchars:pyrite_axe` - 250 durability, iron-tier stats
- `charmedchars:pyrite_shovel` - 250 durability, iron-tier stats
- `charmedchars:pyrite_hoe` - 250 durability, iron-tier stats

**Functionality:**
- Works like gold for mining logs → letter block drops
- Works like gold for breaking letter blocks → word scoring
- Works like gold for breaking number sequences → fortress/bastion rewards
- Iron-tier durability (250 uses vs gold's 32)
- Iron-tier mining speed and enchantability

#### **Minimum Word Length Rules** ⭐
Prevents scoring of very short words to improve game balance.

- **Single-color words:** Minimum 3 letters (e.g., "CAT" in all cyan)
- **Multi-color words:** Minimum 4 letters (e.g., "CATS" in cyan+magenta)
- Clear feedback messages when words are too short
- Example: Breaking "IN" (2 letters) shows "Miss: single-color words must be at least 3 letters long"

#### **Tool Validation for Number Sequences** ⭐
Number sequences now require gold or pyrite tools to prevent unintended triggers.

- Only gold or pyrite tools can break number sequences in fortresses/bastions
- Prevents netherite, diamond, and other tools from accidentally triggering games
- Consistent with letter block and word scoring tool requirements

### Bug Fixes

#### **Fixed Pyrite Tool Detection**
- Changed from `displayName()` to ItemsAdder's `CustomStack.byItemStack()` API
- Pyrite tools now properly recognized for all CharmedChars features
- Added fallback to plain text display name serialization for compatibility

#### **Fixed ItemsAdder Block Breaking Warnings**
- Added pyrite tools to `break_tools_whitelist` for all 123 character blocks
- Eliminated false "cannot use tool to break item" messages
- Updated blocks.yml with `charmedchars:pyrite_axe` and `charmedchars:pyrite_pickaxe`

#### **Fixed Pyrite Recipe Format**
- Moved recipes from item-nested structure to global `recipes:` section
- Added `crafting_table:` parent key as required by ItemsAdder
- Fixed shapeless recipe format (changed from list to letter mapping)
- Removed durability from pyrite_ingot to prevent spurious repair recipes

### Configuration Changes

#### **ItemsAdder Integration**
- New file: `src/main/resources/itemsadder/pyrite.yml`
- Auto-copied by `/iasetup` command
- 5 items + 5 crafting recipes
- Texture files included in resource pack

#### **Build System**
- Added `processResources` task to substitute version in plugin.yml
- Version now correctly shows "1.1.2" instead of "${version}"

### Technical Details

**Tool Validation Logic (ItemManager.kt:223-252):**
```kotlin
private fun isValidTool(item: ItemStack): Boolean {
    // 1. Check vanilla gold tools
    if (item.type.name.lowercase().contains("gold")) return true

    // 2. Check pyrite tools via ItemsAdder API
    val customStack = CustomStack.byItemStack(item)
    if (customStack?.namespacedID?.lowercase()?.contains("pyrite") == true) {
        return true
    }

    // 3. Fallback to display name check
    // ...
}
```

**Word Length Validation (ItemManager.kt:477-486):**
```kotlin
val minimumLength = if (isSameColor) 3 else 4
if (wordLength < minimumLength) {
    e.player.sendMessage("Miss: $colorType words must be at least $minimumLength letters long")
    e.isCancelled = true
    return
}
```

**Pyrite Recipe Structure:**
```yaml
recipes:
  crafting_table:
    pyrite_ingot_recipe:
      enabled: true
      shapeless: true
      ingredients:
        I: IRON_INGOT
        R: REDSTONE
      result:
        item: charmedchars:pyrite_ingot
        amount: 1
```

### Files Changed
- `gradle.properties` - Version bump to 1.1.2
- `src/main/resources/itemsadder/pyrite.yml` - New pyrite item definitions and recipes
- `src/main/resources/itemsadder/blocks.yml` - Added pyrite tools to break_tools_whitelist (123 blocks)
- `src/main/kotlin/org/stephanosbad/charmedChars/items/ItemManager.kt` - Tool validation + word length rules
- `src/main/kotlin/org/stephanosbad/charmedChars/listeners/FortressNumberGameListener.kt` - Tool validation
- `src/main/kotlin/org/stephanosbad/charmedChars/listeners/BastionNumberGameListener.kt` - Tool validation
- `src/main/kotlin/org/stephanosbad/charmedChars/integration/ItemsAdderSetup.kt` - Pyrite texture copying
- `build.gradle.kts` - Added processResources for version substitution
- `DEPLOY_CLEAN_JAR.bat` - Version update
- `VERSION.md` - This file
- `PLAY_INSTRUCTIONS.md` - Added pyrite system documentation

### Upgrade Notes

**For Server Admins:**
1. Replace JAR with CharmedChars-1.1.2.jar
2. Run `/iasetup force` to regenerate ItemsAdder configs
3. Run `/iazip` to rebuild resource pack
4. Restart server completely (important for recipe cache)
5. Pyrite recipes will be available in crafting tables

**For Players:**
- New pyrite tools available via crafting (cheaper than gold!)
- Words shorter than 3-4 letters no longer score
- Number sequences require gold/pyrite tools (prevents accidents)

### Known Issues
None

---

## Version 1.1.1 - Critical Coordinate Bug Fix & Test Coverage

### Release Date
2025-11-19

### Overview
Critical bug fix release addressing a serious coordinate calculation bug affecting structures at negative coordinates in the Nether. Includes comprehensive unit test coverage to prevent future regressions.

### Bug Fixes

#### **Fixed Critical Negative Coordinate Calculation Bug** ⭐
- **Problem**: Java/Kotlin integer division truncates toward ZERO, not floor
  - Before: `-1 / 16 = 0` (INCORRECT!)
  - After: `Math.floorDiv(-1, 16) = -1` (CORRECT!)
- **Impact**: Structures at negative coordinates near zero (very common in Nether) were incorrectly identified
- **Fix**: Replaced `(boundingBox.minX / 16).toInt()` with `Math.floorDiv(boundingBox.minX.toInt(), 16)` in all listeners and commands
- **Example**: A bastion at block coordinates (-50, -600) was mapped to wrong chunk origin
  - Before: Chunk (0, 0) - WRONG!
  - After: Chunk (-4, -38) - CORRECT!

#### Files Fixed
- `FortressNumberGameListener.kt` - Origin calculation (lines 136-137)
- `BastionNumberGameListener.kt` - Origin calculation (lines 114-115)
- `StructureListener.kt` - Origin calculation (lines 117-118)
- `StructureCodeCommand.kt` - Origin calculation (2 locations: lines 106-107, 162-163)

### Testing & Quality Assurance

#### **Comprehensive Unit Test Suite Added**
- **SequenceDetectionTest** (279 lines) - Documents 3-digit sequence detection logic
  - Tests valid directions (4 cardinal, horizontal only)
  - Tests invalid sequences (diagonal, vertical, gaps)
  - Tests number formation (hundreds-tens-ones)
  - Tests ItemsAdder block identification

- **ListenerConflictTest** (307 lines) - Verifies listener priority fixes from v1.1.0
  - Documents fortress listener checking for bastion first
  - Documents bastion listener early return behavior
  - Verifies only fortress listener handles "not in structure" case

- **DiscoveryMessageTest** (337 lines) - Verifies discovery notification fixes from v1.1.0
  - Documents that discovery messages do not reveal assigned numbers
  - Tests structure tracking key consistency across chunks
  - Tests prevention of message spam when moving within same structure

- **CoordinateCalculationTest** - Updated with Math.floorDiv expectations
  - All 12+ test cases updated to reflect proper floor division
  - Comprehensive documentation of negative coordinate handling
  - Tests edge cases including Int.MIN_VALUE and Int.MAX_VALUE

- **StructureDatabaseTest** - 26 existing tests (created in v1.1.0-dev)
  - Database CRUD operations
  - Unique number generation
  - Multi-chunk structure handling

#### **Test Coverage Infrastructure**
- Added JaCoCo 0.8.12 for test coverage reporting
- Configured 80% minimum coverage threshold
- Fixed Java 23 compatibility with updated JaCoCo version
- All 41+ tests passing

### Technical Details

**Coordinate Conversion Formula (OLD - INCORRECT):**
```kotlin
val originChunkX = (boundingBox.minX / 16).toInt()
val originChunkZ = (boundingBox.minZ / 16).toInt()
```

**Coordinate Conversion Formula (NEW - CORRECT):**
```kotlin
val originChunkX = Math.floorDiv(boundingBox.minX.toInt(), 16)
val originChunkZ = Math.floorDiv(boundingBox.minZ.toInt(), 16)
```

**Why This Matters:**
Minecraft's Nether commonly generates structures at negative coordinates. The old truncating division would incorrectly map:
- Blocks -1 to -15 → Chunk 0 (should be Chunk -1)
- Blocks -16 to -31 → Chunk -1 (should be Chunk -2)
- And so on...

This caused different structures to share the same database entry or the same structure to have multiple entries.

### Development Notes
- Bug discovered through comprehensive unit testing
- All fixes developed with assistance from Claude (Anthropic AI)
- Git commits include Co-Authored-By attribution for AI contributions
- Test-driven approach prevents future regressions

### Upgrade Notes
- **Highly Recommended**: This fix corrects structure identification in the Nether
- Existing databases may contain incorrect entries for structures at negative coordinates
- Consider purging and rediscovering Nether structures: `/structuredb purge <world>`
- No breaking changes to API or configuration

---

## Version 1.1.0 - Structure Number Game Bug Fixes

### Release Date
2025-11-19

### Overview
Critical bug fix release addressing multiple issues with the Nether structure number guessing game introduced in 1.0.0. Fixes problems with multi-chunk structure detection, listener conflicts, and message spam.

### Bug Fixes

#### **Fixed Structure Discovery Message Spam**
- Discovery announcements no longer repeat when moving between chunks within the same structure
- Changed player tracking from chunk-specific to structure-type-only
- Players now see "New Structure Discovered" only once per structure instance

#### **Fixed Listener Conflict Causing Wrong Messages**
- Resolved issue where FortressNumberGameListener would fire in bastions
- Players in bastions no longer see "you're not in a fortress!" message
- Each listener now checks for the OTHER structure type first and returns early
- Only fortress listener handles "not in any structure" message

#### **Fixed Multi-Chunk Structures Getting Separate Numbers** ⭐
- **Critical Fix**: Structures spanning multiple chunks now share ONE database entry
- Uses structure's bounding box origin coordinates instead of player's current chunk
- All chunks within the same fortress/bastion now use the same 3-digit number
- Prevents database pollution with duplicate entries for the same physical structure
- Implementation: Convert block coordinates to chunk via `(boundingBox.minX / 16).toInt()`

#### **Fixed /structurecode Command Not Finding Structures**
- Command now uses structure origin coordinates matching database storage
- Works correctly from any chunk within a fortress or bastion
- Updated display to show "Origin:" instead of "Location:" for clarity

### Technical Details

All fixes use structure bounding box origin as the unique identifier:
```kotlin
val boundingBox = structure.boundingBox
val originChunkX = (boundingBox.minX / 16).toInt()
val originChunkZ = (boundingBox.minZ / 16).toInt()
```

### Files Modified
- `BastionNumberGameListener.kt` - Origin-based lookup, listener priority
- `FortressNumberGameListener.kt` - Origin-based lookup, listener priority
- `StructureListener.kt` - Origin-based tracking and database queries
- `StructureCodeCommand.kt` - Origin-based database queries

### Database Compatibility
- Existing structure databases will work but may contain duplicate entries
- Consider purging old entries: `/structuredb purge <all|fortress|bastion>`
- New structures will be tracked correctly using origin coordinates

### Commands
| Command | Description | Permission |
|---------|-------------|------------|
| `/structurecode` | View structure's 3-digit code | `charmedchars.blocks` |
| `/structuredb list [world]` | List all tracked structures | `charmedchars.blocks` |
| `/structuredb purge <all\|world\|fortress\|bastion>` | Remove structure entries | `charmedchars.blocks` |

### Development Notes
- All bug fixes developed with assistance from Claude (Anthropic AI)
- Git commits include Co-Authored-By attribution for AI contributions
- Comprehensive testing of multi-chunk structure behavior

---

## Version 1.0.0 - Initial Release

### Release Date
2025-11-17

### Overview
Initial release of CharmedChars - A word-forming puzzle game for Minecraft where players collect letter blocks from logs, arrange them into words, and earn rewards based on word scores.

---

## Recent Changes

### Latest (Development Build)

#### New Features
- **Nether Structure Number Guessing Game** - Added mini-game for Bastion Remnants and Nether Fortresses
  - Each structure assigned unique 3-digit number (100-999)
  - Players break number block sequences to guess the structure's code
  - Correct guess: Configurable rewards (default: 12 blaze rods for fortress, 16 ender pearls for bastion)
  - Wrong guess (too high): Bed-like explosion (power 5.0)
  - Wrong guess (too low): Blocks drop as items (recoverable)
  - Sequence outside structure: Blocks drop as items with warning
  - One-time rewards per structure with database tracking
  - SQLite database with Exposed ORM for persistent tracking
  - Structure discovery notifications when entering for first time

- **Git Version Tagging Scripts** - Cross-platform scripts for semantic versioning
  - Shell script (tag-version.sh) for Linux/Mac
  - Batch script (tag-version.bat) for Windows
  - Auto-increment version support (--major, --minor, --patch)
  - Integration with gradle.properties
  - Annotated and lightweight tag support

- **Configurable Structure Rewards** - Server admins can customize number game rewards
  - Configure material type and quantity in config.yml
  - Supports any valid Minecraft material
  - Separate configs for fortress and bastion rewards

#### Bug Fixes
- **Fixed letter block item drop after scoring** - Cancelled BlockBreakEvent to prevent the first letter from dropping as an item when a word is scored
- **Fixed color randomization** - Replaced Math.random() with Kotlin's .random() to ensure all three colors (cyan, magenta, yellow) drop with equal probability
- **Fixed hardcoded drop rates** - Updated ItemManager to read drop rates from config instead of using hardcoded values

#### Code Quality
- **Comprehensive KDoc documentation** - Added detailed documentation to all classes
- **LGPL v3 license compliance** - Added proper license headers to all source files
- **Removed diagnostic logging** - Cleaned up verbose console logging during gameplay to reduce spam
- **Deleted diagnostic files** - Removed 11 obsolete diagnostic/troubleshooting files and scripts
- **Better randomization** - Using Kotlin's idiomatic random functions instead of Java's Math.random()

#### Development Notes
- Number guessing game system developed with assistance from Claude (Anthropic AI)
- Database architecture, game logic, and explosion mechanics implemented using AI-assisted development
- Cross-platform version tagging scripts created with AI assistance
- All git commits include Co-Authored-By attribution for AI contributions

---

## Version Numbering Scheme

CharmedChars follows [Semantic Versioning](https://semver.org/):

- **MAJOR.MINOR.PATCH** format (e.g., 1.0.0)
  - **MAJOR**: Incompatible API changes or major feature overhauls
  - **MINOR**: New features added in a backward-compatible manner
  - **PATCH**: Backward-compatible bug fixes

### Development Builds
- Development builds may include `-SNAPSHOT` suffix (e.g., 1.0.0-SNAPSHOT)
- Pre-release versions may use `-beta`, `-alpha`, or `-rc` suffixes

---

## System Requirements

### Minecraft Server
- **Minecraft Version**: 1.21.10+
- **Server Type**: Paper or Paper-based (Purpur, Pufferfish, etc.)
- **Java Version**: Java 21+

### Required Dependencies
- **ItemsAdder**: 3.6.3-beta-14 or higher

**⚠️ IMPORTANT - ItemsAdder Licensing Notice:**

ItemsAdder is a **proprietary/commercial plugin** and is **NOT included** with CharmedChars. You must:
- Purchase and download ItemsAdder separately from [SpigotMC](https://www.spigotmc.org/resources/itemsadder.73355/) or the official source
- Comply with ItemsAdder's own license terms
- ItemsAdder is required for CharmedChars to function - it is a runtime dependency only

CharmedChars itself is open source, but it requires ItemsAdder (a proprietary plugin) to operate. CharmedChars only interfaces with ItemsAdder's public API and does not bundle or redistribute any ItemsAdder code.

### Optional Dependencies
**The plugin works perfectly without these! They are soft dependencies only.**

- **WorldGuard**: 7.0.14+ (for region protection - can be disabled in config)
- **GriefPrevention**: 16.15.0+ (for claim protection - can be disabled in config)
- **ProtocolLib**: 5.3.0+ (for advanced features)

Note: Protection plugins are completely optional. If not installed, the plugin functions normally. If installed, they can be enabled/disabled via the `protection` section in config.yml.

---

## Key Features

### Gameplay
- **Letter Block Collection**: Mine wood logs with gold tools to get random letter blocks
- **Word Formation**: Place blocks in straight lines to form words
- **Dictionary Validation**: ~173,500 English words from ENABLE word list (public domain)
- **Scoring System**: Frequency-based scoring with color bonuses (3x multiplier for same-color words)
- **Configurable Rewards**: Drop items based on word scores with customizable thresholds

### Technical
- **ItemsAdder Integration**: Custom blocks with 512x512 textures
- **Three Block Colors**: Cyan, Magenta, Yellow
- **26 Letters + Numbers + Operators**: Full alphabet plus 0-9 and +, -, *, /
- **Optional Protection Support**: Optional integration with WorldGuard and GriefPrevention (soft dependencies)
- **Configurable Drop Rates**: Adjustable via config with Looting enchantment support

### Administration
- **Easy Setup**: Auto-configuration commands for ItemsAdder
- **Flexible Rewards**: Multiple reward tiers with configurable formulas
- **Resource Pack Hosting**: Built-in HTTP server for resource pack delivery
- **Comprehensive Config**: All gameplay values configurable

---

## Installation

1. Download CharmedChars-1.0.0.jar
2. Place in `plugins/` folder
3. Install ItemsAdder (required dependency)
4. **(Optional)** Install WorldGuard and/or GriefPrevention for protection support
5. Start server to generate config
6. Run `/iasetup` to auto-configure ItemsAdder
7. Run `/iazip` to generate resource pack
8. Restart server
9. Players automatically receive resource pack on join

**Note**: The plugin works without WorldGuard or GriefPrevention. Protection integrations can be enabled/disabled in config.yml under the `protection` section.

See `QUICK_SETUP.md` for detailed installation instructions.

---

## Configuration

See `REWARD_CONFIG.md` for complete configuration documentation.

### Quick Config Examples

**Drop Rates** (config.yml):
```yaml
letter-blocks:
  drop-chance: 0.06  # 6% base
  looting-multipliers:
    1: 1.67  # 10% with Looting I
    2: 2.67  # 16% with Looting II
    3: 3.33  # 20% with Looting III
```

**Rewards** (config.yml):
```yaml
Drop:
  - materialName: "IRON_INGOT"
    minimumRewardCount: 1.0
    multiplier: 0.01
    minimumThreshold: 100.0
    maximumRewardCap: 20.0
```

---

## Commands

| Command | Description | Permission |
|---------|-------------|------------|
| `/charblock <player> <color> <text>` | Give letter blocks to a player | `charmedchars.blocks` |
| `/reload` | Reload plugin configuration | `charmedchars.admin` |
| `/iastatus` | Check ItemsAdder integration status | `charmedchars.admin` |
| `/iasetup [force]` | Auto-setup ItemsAdder configuration | `charmedchars.admin` |

---

## Known Issues

None currently reported.

---

## Support & Documentation

- **Play Instructions**: See `PLAY_INSTRUCTIONS.md`
- **Reward Configuration**: See `REWARD_CONFIG.md`
- **Setup Guide**: See `QUICK_SETUP.md`
- **Troubleshooting**: See `TROUBLESHOOTING.md`
- **Build Instructions**: See `BUILD.md`

---

## Credits

**Author**: StephanosBad
**Built with**: Kotlin, Paper API, ItemsAdder
**Artwork**: Block textures by Gaia Temperini
**Letter Frequencies**: Based on Oxford Concise Dictionary (9th edition, 1995)

---

## License

Proprietary - All rights reserved

---

## Changelog Format

Each version entry includes:
- **Release Date**: When the version was published
- **Bug Fixes**: Issues resolved in this version
- **Features**: New functionality added
- **Breaking Changes**: Incompatible changes requiring migration
- **Deprecations**: Features marked for removal in future versions
- **Internal**: Code quality improvements not affecting gameplay

---

*Last Updated: 2025-11-19*
