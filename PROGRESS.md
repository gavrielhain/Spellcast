# Big update – progress

A checklist for the big update (9 parts). Every finished sub-step is committed and pushed to `main`
and ticked here, so a new session can read this file and continue exactly where work stopped.

Rules: GitHub Actions must be green before moving to the next part. Never break saved progress
(migrate DataStore data). New text in Hebrew (and English once part 6 lands).

## Part 1 – Remove Wind Blade and Water Wave
- [x] 1a. Remove both spells from the game (enum, recognizer, visuals, sounds, haptics, AI, group bots), their 6 signature combos (Electric Storm, Quicksand, Tsunami, Blade Storm, Tempest, Sky Spear) and the engine code for them; Siren now unlocks Bubble early
- [x] 1b. Save migration: drop the two spells from saved loadouts and fill the slots with other unlocked spells; drop their combos from the discovered list
- [x] 1c. Tests updated, confusion + benchmark + balance re-run, CI green (17193ce)

Notes: ids 10 and 11 are never reused (`Spell.REMOVED_IDS`); arrays indexed by id use `Spell.ID_SLOTS`.
Saves are versioned: `ProfileRepository.SAVE_VERSION` / `migrate()` (version 2 = this part).
Recognizer after removal: easy 96.9% ok / 0.27% wrong, normal 95.5% / 0.15%, precise 91.0% / 0.08%.

## Part 2 – Magic Shop (spell upgrades)
- [x] 2a. Data: "נקודות קסם" balance (earned with XP, starting balance from total XP), upgrade levels per spell, daily free reset; DataStore migration
- [x] 2b. Rules: 5 levels per spell, a fitting bonus per spell, rising cost, cap ~+28%, combos get half; engine applies it
- [x] 2c. "חנות הקסם" screen (shows exact effect before buying, reset once a day)
- [x] 2d. "קרב הוגן" (on by default, host decides, shown in lobby) for local and group PvP
- [x] 2e. Balance: campaign beatable without upgrades, Hard Mode assumes some; CI green

Notes: rules in `game/Upgrades.kt` (`SpellUpgrades`, `UpgradeSet`); `Wizard.upgrades` is set from
`profile.upgrades` for AI duels, bosses, Boss Rush and Survival (daily challenges use those screens).
Repo: `buyUpgrade`, `resetUpgrades`, `setFairPlay`; save version 3 gives existing players XP/2 points.
Fair play: the duel `Hello` and group `Join`/`Roster` carry upgrades + the host's choice as trailing
fields; upgrades count only when the host turned it off AND every phone is new enough
(`NetMsg.upgradesCount`, `Roster.upgradesCount`). Group casts set the stand-in foe's upgrades per caster.
Balance: campaign numbers unchanged (balanced without upgrades). Sim: Ice Witch Hard 8/20 bare → 16/20
with level-3 upgrades; Shadow Lord normal 7/20 → 16/20. Hard Mode intro suggests the shop when bare.

## Part 3 – Mega bosses
- [x] 3a. Framework: mega boss per chapter, optional, map gate, phases (4-5), giant HP bar with phase markers, intro cinematic, music intensity
  - [x] 3a-1. Engine: 9 mega bosses appended to `Boss` (after the 54 campaign bosses; `Boss.campaign`, `Boss.megas`), `MegaMech` with 18 abilities (each with a warning), `MegaSpecs` (phases, ability names, lines), art (`MegaBossArt`), taunts; first balance pass
  - [x] 3a-2. Save (mega win = its stars, campaign untouched), glowing skull gate under each chapter path, intro cinematic, giant HP bar with skull phase markers, war-drum music that builds each phase
- [x] 3b. Mega bosses chapters 1-3 (6+ abilities each, art, warnings) – built in 3a-1; `MegaSpecTest` checks 4-5 phases, 6+ named abilities, lines
- [x] 3c. Mega bosses chapters 4-6 (same)
- [x] 3d. Mega bosses chapters 7-9 (same)
- [x] 3e. Rewards (XP, title, gear, color effect, "Mega Slayer"), Mega Rush, balance 15-25%; CI green
  - [x] 3e-1. Each mega: XP, its own title, a gear item (3 hats, 3 robes, 3 staffs, new art), a special staff glow; "קוטל הענקים" for all 9 (title + profile line); "💀 קרב ענקים" (Mega Rush) on the map once 2 are beaten
  - [x] 3e-2. Final balance check: the simulated smart player (no upgrades) wins 3-7 of 30 against each mega (about 18% overall, noisy), median fight 4-6 min; full test run green

## Part 4 – Unique boss abilities
- [x] 4a. Audit: every campaign boss already had its own mechanic (BossMech), but the normal attacks were generic. New: `BossSignatures` – named signature attacks built from 12 patterns (fan, chain, zigzag, pincer, spiral, snipe, heavy, delayed, rain, cross, wave, orbit) in each boss's own shot look; a test checks no two bosses share a name or pattern+look
- [x] 4b. Chapters 1-5: 2 signatures per boss, 3 per final (named tell + warning + ring/shake/sound); a signature replaces about 1 normal attack in 4 with the same damage, spread over its shots, from the same lane
- [x] 4c. Chapters 6-9 (same); mega bosses have 7-14 named abilities each (Part 3); balance re-checked with the sim
- [x] 4d. Bestiary "📖 ספר המפלצות" (from the campaign map): bosses met so far, their attacks with tips, how to win, key spells; unknown ones are shadows (linked from the guide in Part 8)

## Part 5 – A special effect for every combo
- [x] 5a. Procedural combo effect system (shape/motion/blend/impact seeded by the pair) for generated combos — `ComboMotif`: 8 shapes × arms × spin × particle kind × color order × echo, unique for all 287 generated pairs
- [x] 5b. Signature + triple combos: spectacular moments (slow-mo, shake, bloom), sound + haptic per combo; quality setting respected (no slow-mo online, less on Medium, shake only on Low)

## Part 6 – Language setting (Hebrew / English)
- [x] 6a. Infrastructure: locales_config, AppCompat per-app locales, language option in Settings, layout direction from locale (`Lang`, `tr()`, `tools/l10n.py` moves Hebrew literals into strings.xml; Hebrew stays the default)
- [x] 6b. Move menu/settings/shop/guide text to strings.xml (en + iw)
- [x] 6c. Spells, combos, bosses, lines, gear to resources
- [x] 6d. HUD, multiplayer, remaining screens; each player sees own language (boss lines, mechanics, scenes, AI, recognizer: 3061 strings); full test run green. Balance fix found on the way: the Snow Giant and Lava Demon (chapter openers) hit too hard since Part 4 — damage ×0.7 / ×0.6

## Part 7 – Local multiplayer reliability
- [x] 7a. Handshake (versionCode + protocol version) with a clear Hebrew "update" message — says which phone is older; "Check for an update" on the older one
- [x] 7b. Reliable ordered channel: sequence numbers, acks, resend, dedupe (`ReliableLink`: cumulative acks, backoff resends, in-order delivery, epoch reset if the other app restarted)
- [x] 7c. Host-authoritative snapshots twice a second + on request after a reconnect (HP, mana, game over); the guest snaps HP, glides the host's mana, applies a missed game over
- [x] 7d. Heartbeats (5 s silence = drop), 15 s auto-reconnect with countdown, the duel resumes instead of restarting; background / screen off / calls freeze both phones; radio off shows the reason and retries; a player who leaves on purpose gets "the duel ended" instead of a reconnect
- [x] 7e. Simulated lossy transport tests (30-40% loss, duplicates, reordering, a 6 s outage, app restart); "דווח על בעיה" copies the connection log (lobby + overlays); full test run green. Group battles keep their own protocol (unchanged)

## Part 8 – Guide
- [x] 8a. Guide screen with topics + search, from Settings and main menu
- [x] 8b. 20 topics with animated illustrations and "נסה עכשיו"; a page per spell with its shape drawn again and again (Hebrew + English)
- [x] 8c. Bestiary in the guide; "?" buttons on 15 main screens open the matching topic; tests + snapshots green

## Part 9 – Better graphics, same look
- [x] 9a. Before snapshots (`GraphicsSnapshotTest`, 3 moments × 3 qualities); the arena layers render at full resolution on high (0.75 → 1.0), anti-aliased / dithered paints
- [x] 9b. Three-pass bloom (haze, glow, core); 128 px Gaussian glow and smoke sprites (softer, smoother particles)
- [x] 9c. Soft contact shadow under wizards and a casting glow on the robe; spells light the walls and floor as they fly (medium/high); menus zoom in softly
- [x] 9d. `QualityGovernor` lowers the quality one step for the fight when FPS stays under 42 for 4 s (never raises mid-fight); after snapshots compared (`docs/graphics_before_after.png`, same look); full test run + release build green

## Final
- [x] README (Hebrew + English), summary

# Upgrade shop update – progress

## Change 1 – Unlimited spell upgrades
- [x] 1a. No level limit: bonus = cap × (1 − 0.9^level) (main stat +40%, mana −10%, cooldown −10%; Utility/Nova cooldown −20%), price 100 × 1.3^level; shop shows level, exact bonus, next level and the next five levels; old saves keep their levels and get back what the old prices cost above the new ones (save version 4); daily reset kept
- [x] 1b. Upgrades count with friends (1v1, 2v2, free-for-all): every phone sends its upgrades in the handshake and the host applies them (HP and the outcome are the host's); total upgrade level shown in the duel lobby and on every wizard card in the group room; the group host also applies the attacker's upgrades when a bot is hit; "קרב הוגן" is now off by default (a saved choice of the host is kept); guide, shop text and README updated
- [x] 1c. Balance simulation at 0 / 10 / 25 / 50 / 100 total levels (`BossBalanceTest.upgradeLevelsHelpButNeverTrivialize`). Chapter finals and mega bosses adapt to `UpgradeSet.strength()` (HP +35%, damage +15% of it); Hard Mode HP 1.3 → 1.2 and no adaptation (expects moderate upgrades); campaign without upgrades unchanged. Wins /20 at 0→10→25→50→100 levels: finals about 8→11→14→16→15, mega bosses 4→5→9→12→12, Hard (Ice Witch) 3→4→9→9→13

# Attack effects and gear update – progress

## Part 1 – Attack VFX and SFX
- [x] 1a. Sound: separate sliders for music, effects and voices in Settings (old on/off switches become 0 or the default volume; the engine follows the slider while dragging and plays a sample). Layered sounds for each of the 11 elements: a charge-up on cast, a flight whoosh and two impact variants (fire roar and crackle, ice chime and shatter, lightning zap and thunder, earth boom and gravel, shadow whisper, light shimmer and choir, arcane hum, water splash, air gust, nature crunch, time bell and ticks), random pitch and volume on every sound, a low boom under strong hits, and the music ducks for a moment on big hits. New wordless voices (formant synthesis): boss roar, growl and laugh, wizard effort and pain, a cheer, and muttering under speech bubbles
- [x] 1b. Impact feel: strong hits freeze the action for 50–80 ms (hit-stop; offline the whole fight waits, in a network duel only the picture, so the two phones stay in step); screen shake, flash, vibration and voice scale with the hit's strength; damage numbers jump out of the hit, land with a bounce and wobble in size (big hits are bigger and golden)
- [x] 1c. Every attack in three stages (`fx/AttackFx`), for the player, the AI, bosses and combos: cast – a rune circle spins open at the hand (its star has 3–7 points by element), motes gather into it and a glow swells; travel – a pulsing outer halo, a white-hot core, element motes shed behind (embers, frost glints, sparks, dust, shadow smoke) and the arena takes on the shot's tint as it passes; impact – white flash and colored bloom, a fast shockwave and a ring along the floor, sparks and smoke, and the element's remains (embers and a scorch, ice spikes and frost, jumping electric arcs, flying rocks and cracks, splash and a puddle, gusts, leaves, a dark pool, light rays, an arcane rune, a clock winding back). Shields show ripples on the side that was hit with sparks skidding off (a reflect also flings a streak back); misses and fizzles make a small poof. Snapshots: `AttackStagesSnapshotTest`
- [x] 1d. Boss telegraphs: every big boss attack (all chapters and mega bosses) shows a glowing warning zone where it will land, hazard rings closing in, a fill line for the charge and chevrons running down from the boss, pulsing faster as it fills; a rising charge-up sound stretched to the wind-up, a roar, and an impact burst when it lands. Performance: particles and attack effects live in fixed pools (no allocation in a fight); the share of particles made follows the graphics quality (55% / 80% / 100%) and halves when the pool is nearly full; the existing `QualityGovernor` still lowers the quality for the fight when FPS stays low

## Part 2 – More detailed gear
- [x] 2a. Catalog: 24 hats, 24 robes and 24 staffs (7 + 8 + 6 new; old ids and unlocks kept), four rarities (common / rare / epic / legendary), 12 matching sets, shop prices by rarity (400 / 1,200 / 3,000 magic points, weighed against spell upgrades; legendaries are never sold) and new unlock goals: finishing a chapter, 3 stars on N bosses, hard mode, the full boss rush, all the giants. Bought items are saved as `gear_owned`; old saves keep everything they had
- [x] 2b. Drawing: cloth shading and folds that sway with the hem; trims by rarity (silver for rare, gold with embroidery for epic, glowing runes woven into the hem for legendary) and a collar with a glowing gem; staff crystals pulse in the staff's own tip color, with sparks circling epic and legendary ones; legendary gear has runes orbiting the wizard and rising motes; a full set adds a turning two-colored ring and rising aura flames. In a fight the staff flares its tip color at the hand and leaves its own sparkle along the spell (dots, diamonds, stars, wisps, snow, bubbles, leaves, sand, zaps, embers, feathers, runes); legendary gear adds a golden ring on cast and a two-strand spiral trail. All looks only
- [x] 2c. The Magic Shop has two tabs; "ארון בגדים" has a big animated preview, try-on of any item, a buy button (the item is worn right away), how to get every earned item, the daily deal (3 shop items at 25–50% off, new each day) and filters by type, rarity and mine / locked. The wardrobe screen shows rarities too. The full outfit already travels in the Hello message (1 vs 1 and group battles), and auras, runes and staff trails come from the item ids, so friends see all of it
