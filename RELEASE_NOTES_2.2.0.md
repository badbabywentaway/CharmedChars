# CharmedChars v2.2.0 — Integrare Library Extraction & Glassing Beds Persistence

## Release Date
2026-12-20

## Overview

v2.2.0 extracts all four custom-item-provider integrations (ItemsAdder, Oraxen, Nexo, Native) out of CharmedChars and into the shared [Integrare](https://github.com/badbabywentaway/Integrare) library (`1.0.0`), so provider fixes and features are written once and shared instead of duplicated per-plugin. Glassing Beds gets a real design change — per-player activation now survives disconnects and full server restarts — plus fixes for two scoring bugs on providers with reversed event order (ItemsAdder's NativePackets line), a new admin give-item command, and a new player-facing activation-status command. Also verified against the newly-released Minecraft 26.4: three of four providers already work there.

---

## Verified Platforms

| Mode | MC 26.3 | MC 26.4.x |
|------|---------|-----------|
| Native | ✅ | ✅ |
| Oraxen `1.220.0`+ | ✅ | ✅ (`1.222.1`+ required — `1.220.0` broke hand-held icons) |
| Nexo `1.29.1`+ | ✅ | ✅ (`1.32`+ Discord beta required — `1.29` broke all armor) |
| ItemsAdder `4.1.0-beta-nativepackets+` | ✅ | ❌ no working build yet (upstream, not ours) |

---

## New Features

### Integrare Extraction
- All provider setup (items, blocks, recipes, slot numbering) now runs through the shared [Integrare](https://github.com/badbabywentaway/Integrare) library instead of CharmedChars-local code — see its [1.0.0 release](https://github.com/badbabywentaway/Integrare/releases/tag/1.0.0) for what moved
- New `/charmedcharsitem <item-id> [player]` admin command, backed by Integrare's shared `CatalogGiveCommand`

### Logo Block via `/charblock`
- `/charblock <player> <color> <text containing @>` now gives a logo block wherever `@` appears — previously only obtainable from the Ender Dragon reward

### Glassing Beds Activation Status Command
- New `/glassingbedsactivation` (aliases `gbedsactive`, `myglassingbeds`) — a player checks their *own* activation status, distinct from the admin-only `/glassingbeds status` (the server-wide feature toggle)

### Event-Order Debug Logging
- New `debug.event-order` config option (off by default) logs block click/damage/break event ordering, to help diagnose future provider quirks

---

## Design Change

### Glassing Beds Activation Now Persists
- Per-player activation used to live in memory and reset on disconnect — including an accidental drop or a server restart mid-Nether-visit
- Now stored on the player's `PersistentDataContainer`: survives reconnects and full restarts
- Still resets the same way as before: leaving the Nether, or dying/respawning

---

## Fixes

### Word Scoring Dropped the Scored Block (`ItemManager.kt`)
- On providers that fire `BlockBreakEvent` before the interact/damage events (ItemsAdder's NativePackets line), scoring a word removed the letter blocks from the board but let the break event finish anyway, dropping the block as a physical item
- Fix: the break event is cancelled whenever it scored a word

### Logo Block Didn't Transform on the Same Providers (`LogoBlockListener.kt`)
- Same cause: broken and dropped before the handler that turns it into a shulker box ever ran
- Fix: the listener now also transforms on `BlockBreakEvent`

### Stale Glassing-Beds Click Tracker on Disconnect (`GlassingBedsListener.kt`)
- A bed-click-to-player mapping was never cleared if the player disconnected before the bed exploded
- Fix: cleared on disconnect

### Stale Native Resource Pack on Redeploy
- Redeploying in Native mode could leave a previous pack zip in place instead of regenerating it

---

## Dependency Updates

| Library | Previous | New | Notes |
|---------|----------|-----|-------|
| Integrare | *(local code)* | `1.0.0` (JitPack) | Extraction — see Integrare's own changelog |

---

## Upgrade Instructions

**From v2.1.0:**
1. Stop the server
2. Replace the existing CharmedChars JAR with `CharmedChars-2.2.0.jar`
3. Start the server
4. No provider reconfiguration needed — Integrare generates identical output to what CharmedChars wrote directly before

**No database or world migration needed** — drop-in replacement. Existing Glassing Beds activation state for currently-online players is unaffected; the new persistence only changes what happens on the *next* disconnect.

---

## Compatibility

- ✅ Minecraft 26.3 (primary target)
- ✅ Minecraft 26.4.x on Native, Oraxen `1.222.1`+, and Nexo `1.32`+ (beta) — **not yet on ItemsAdder**, which has no working 26.4 build upstream
- ✅ Java 25+
- ✅ Depends on Integrare `1.0.0`
- ✅ 100% backward compatible — no config or database changes required
