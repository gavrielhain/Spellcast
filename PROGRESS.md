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

# Big polish update – progress
Order: quick fixes first (10, 11, 12, 3, 2), then the rest. Every ticked line is committed and pushed.

## Part 10 – Remove the hidden bonus
- [x] 10a. The personal bonus is gone: its hash, its logic and its test. `SpellPower` now only applies shop upgrades; a test checks that every name (including the old one) gets exactly the same results for every spell

## Part 11 – "+0" heal numbers
- [x] 11a. Root cause: some bosses heal a little every frame and each crumb showed its own number (cut down to "+0"), and a heal at full HP showed the amount asked for, not the amount healed. Now heal events carry only what was really healed (none at full HP), small heals and every tick (heal or damage) are summed per side and kind and shown about every 0.6 s, numbers are rounded and never below 1 (damage, combo, expansion boss and group battle numbers too). Test: `NumberPopupTest`

## Part 12 – Boss Rush: invisible bosses
- [x] 12a. Root cause: nothing carries over between Rush fights (each one gets a fresh engine, brain and scene; a pixel test renders every boss with and without its drawing to prove it shows). The "invisible, still casting, can't be hit" bosses came from hiding moves with no guaranteed end or hint: a flying boss (Dragon, God of Chaos phase 1) is out of reach for long stretches when lightning isn't in the loadout, the giants' "dive" kept the boss fully drawn while every spell passed through, and copies could be left with no real boss among them. The scene's frame-rate hook is now re-bound for every new Rush fight as well
- [x] 12b. Safety rule: a boss can't stay hidden or untargetable for more than a few seconds by mistake; on-purpose hiding always has a visual hint and a limit. Test: the full Boss Rush and Mega Rush, every boss visible, on screen and hittable at the start and after every phase change. Done: `BossBrain.outOfReach` / `hiddenLeft`, a watchdog that brings the boss back (visible, landed, real figure, hiding ended, "הבוס נחשף" warning) after 8 s; every on-purpose hiding move reports its time left and a pale ring around the boss empties as it runs out; the giants' dive now fades them out. `BossRushVisibilityTest` (63 bosses, pixel checks every second and after every phase change, plus stuck-hiding, lost-copy and no-lightning-dragon cases)

## Part 3 – Retreating in survival counts as death
- [x] 3a. Quitting survival gives the score, XP, coins and records earned so far and shows the game over screen with stats. Done: the pause menu's "נסיגה" (with a note that it counts as a fall) and the back gesture both end the run with `SurvivalDirector.retreat()` / `DuelEngine.concede()`, from any moment (mid-wave, paused, while picking an upgrade); the game over screen records score, XP and leaderboard as usual and says "נסיגה מהקרב". Pause also works on the upgrade screen now. (Coins arrive with part 7.) Tests in `SurvivalTest`

## Part 2 – Survival never gets stuck
- [x] 2a. 60+ survival upgrades: stackable ones with diminishing returns and rare legendary ones. Done (`SurvivalUpgrades.kt`): 70+ upgrades from 54 perks, damage for every damaging spell and every element (only offered when the loadout has them), crits, execute, splash, banes per enemy kind, regeneration, armor, fizzle, thorns, mana, cooldowns, score perks, horde debuffs; 9 legendary ones from wave 5 (Phoenix Feather, High Magic, Master of Time, Chain Storm, Aegis, Midas Touch, Soul Harvest, Starfall, Everlasting). Each level adds 15% less than the one before; caps keep armor, crit, haste and the rest in check. Root cause of the wave-35 freeze: only 34 levels existed and `offers()` returned an empty list
- [x] 2b. Always 3 valid choices (fallbacks when the pool runs out), "דלג" (skip), limited rerolls, pause and exit at any moment including the upgrade screen. Done: weighted by rarity, bonus choices that never run out (full recovery, treasure, power shard) fill in; "דלג" gives points; 2 rerolls plus one every 10 waves; rarity colors and labels on the cards
- [x] 2c. Test: survival runs to wave 200 automatically and never gets stuck (`SurvivalUpgradeTest`, plus catalog, diminishing returns, maxed-out pool, skip / reroll and phoenix tests)

## Part 1 – Menus and UI redesign
- [x] 1a. Style kit: display font for titles with shadows and glow, ornate banner frames (metal/gold border, bevel, gradient, texture) with a theme per section, press animation. Suez One (titles) and Rubik (body), both OFL, licenses in assets/licenses. `ui/Ornate.kt`: `Fonts`, `TitleText`, `pressScale`, `ornateFrame`/`drawOrnateFrame`, `MagicBackdrop` (animated night sky with parallax motes, used by every FullScreenBox), `OrnateDivider`. MagicButton and Panel use the frame
- [x] 1b. Emblems drawn in code (layered, gradients, highlights, outlines, shadows) for every section. `ui/Emblems.kt`: `Emblem(EmblemKind)` with 16 animated emblems (daily hourglass on fire + trophy, training dummy + target, journey book, survival shield + swords, AI brain + crystals, duel phones + swords, group wizards + flags, spellbook, shop chest + money bag, wardrobe robe, settings gear, guide scroll, rank skull crown, gold coin with spin, play staff + sword, multiplayer hats + bolt). Test `EmblemSheetTest` (saves `emblems.png`)
- [x] 1c. Main screen: player header (avatar, name, title, level, wins, XP bar, rank emblem, coins) and big banners; bottom bar with Settings and Guide. `ui/Hubs.kt`: `PlayerHeader` (rank emblem with level badge, name, title, level and wins, glowing XP bar with a running light, magic points chip; the coin chip comes with Part 7), `SectionBanner` (themed ornate banner with light sweep, emblem and badge), `DailyBanner`, `BarButton`. Main screen: daily, campaign, the 4 hubs, Settings and Guide. Old `MenuScreen` removed from MenuScreens.kt
- [x] 1d. Fewer menus: hubs for Play, Multiplayer, Spellbook, Shop & Wardrobe; in-between screens merged. `Screen.Hub(HubKind)` + `HubScreen`: Play (training, survival, vs computer, daily), Multiplayer (local duel, group battle with spectating), Spellbook (loadout, spells and combos, spell upgrades), Shop & Wardrobe (magic shop, wardrobe, spell colors). Emblems ORB and PALETTE added. `UiFlowTest` walks the hubs (helpers `hub()`, `toMenu()`, `waitMenu()`); test tags `hub_PLAY/MULTI/SPELLBOOK/SHOP`, `menuDaily`, `menuCampaign`, `menuShop`, `menuGuide`. TitleText's shadow layer is hidden from accessibility
- [x] 1e. New style on the campaign map, shop, wardrobe, spellbook, settings and guide. Done: `ScreenHeader` takes the screen's emblem and tint and draws an ornate divider (14 screens); `Modifier.tabFrame` (ornate frame when selected, dark inset otherwise) on all tabs and choice chips (settings, spellbook, loadout, shop, wardrobe, spell colors, campaign chapters, bestiary, arenas, training, group lobby); campaign map nodes are metal medallions with studs (`Modifier.medallion`), glowing on the next boss. Full test run: 264 tests pass
- [x] 1f. New style on results, lobby, survival upgrade picker and dialogs; screen transitions and animated parallax backgrounds. Done: `ResultHeader` (emblem pops in over turning light rays or a red haze; trophy for a win, skull crown for a legendary win, shield for a loss) on duel, boss, survival and group results; survival upgrade cards are ornate frames in the rarity color with the icon in a medallion and rise in one by one; menu transitions slide by direction (forward or back, mirrored in Hebrew) with a slight zoom; `MagicBackdrop` got parallax scenery (moon, far ridge with a castle and lit windows, mist, nearer hills drifting faster). Emblem TROPHY added. Upgrade icons that need Android 9+ were swapped for older emoji. Test `ResultsShotTest` (results_headers.png, survival_upgrades.png)

## Part 7 – Gold coins
- [x] 7a. "מטבעות זהב": a new currency, dropped by bosses (more for harder bosses, mega bosses, 3 stars and first kills), survival and daily challenges; shown in the header with an animated coin. `game/Coins.kt` holds every rule: boss base 8 + 4/chapter (+12 for a final, mega 60 + 8/chapter); first kill ×3, repeat ¼ (min 2), new 3 stars +base; easy ½, hard ×1.5; Boss Rush per boss (+ finish bonus); survival 3/wave + kills/6 + 20 every 10 waves; daily 25 + 2/streak day (max 30). Save `gold_coins`, save version 5: an old save gets what its beaten bosses would have paid (first kill + 3-star bonus), once. `repo.addCoins`, `DailyOutcome.coins`. UI: `CoinChip` (spinning coin) in the header, `CoinAmount` on boss, rush and survival results and in the daily toast. Test `CoinsTest`
- [x] 7b. Coin-only shop items: exclusive outfit sets, legendary staffs and special spell trail effects
  - `GearUnlock.Coins(price)`: never earned by playing, not in the magic-point shop or its deals, never worn by computer wizards
  - Two outfit sets sold only for coins: Golden Sun (crown with blazing rays, white-gold robe with a sun disc, sun staff) and Aurora (hood, robe and cape with rippling northern lights, birch staff with light ribbons)
  - Legendary staffs: Comet (a comet circling the crystal) and Prism (a floating prism splitting rainbow beams)
  - Spell trail effects: Stardust, Blue Flame and Aurora (aura, trail and impact in the duel scene, and in the spell colors preview)
  - Owned keys live in the existing `gear_owned` set (`e<id>` for effects), so no migration is needed
  - Wardrobe shop: a "Gold coin exclusives" panel, the coin balance, coin prices on cards and a coin buy button on try-on; spell colors: buy a coin effect in place
  - Tests: `CoinShopTest`, `ShopScreenTest.coinExclusivesBuyWithGoldCoins`, gear and color snapshots

## Part 5 – Save and resume boss fights
- [x] 5a. Full fight state saved (boss HP and phase, my HP and mana, cooldowns, effects, time); one saved fight, with a warning before overwriting
  - `game/FightSave.kt`: `capture` / `restore` / `summary`. Reads by reflection every number, boolean, enum and number array of both wizards (HP, mana, cooldowns, combo cooldowns, every buff and debuff), the boss mechanic (phase stage, timers, counters, twin HP...) and the shared boss visuals, plus tentacles, boss copies, used triple combos, a sealed spell, the fight clock and the brain's pacing. Spells in mid-air and a special being charged are dropped; the fight goes on after the usual countdown. Unknown or renamed fields are skipped, so old saves still load
  - Saved in `saved_fight` (one at a time); `Profile.savedFight` is a summary (boss, difficulty, HP, phase, time). Taking it out to play deletes it, so a fight can't be replayed from the same save
  - Test `FightSaveTest`: all 63 bosses are saved mid-fight (18 of them in a later phase), restored into a fresh fight identically, and fight on; bad saves and saves for another boss or difficulty are refused
- [x] 5b. "שמור ויצא" and "פרוש" on quitting a boss fight; "המשך קרב" on the campaign map
  - Boss fight pause: continue, "💾 שמור ויצא" (only while the fight is on), "🏳 פרוש" (ends without saving), with a short explanation; when another fight is already saved it asks "להחליף את הקרב השמור?" first
  - Campaign map: a "המשך קרב" card with the boss portrait, difficulty, phase, both HP bars and the fight time, plus "מחיקת הקרב השמור" with a confirmation
  - `UiFlowTest`: save and exit, continue from the map, save again, the overwrite warning, delete, retreat

## Part 4 – 10+ new survival creatures
- [x] 4a. 13 new creatures from wave 12 to 29, each drawn in code with its own animation, attack and shot look: wisp (jumps to another spot after each shot), skeleton archer (double arrow), acid slime (splits into two slimelings; acid poisons), mirror knight (raises a mirror: single spells bounce off, combos and dual casts get through), frost witch (her ice slows you), bomb beetle (never attacks; its fuse counts down and it explodes unless killed first), totem (never attacks; while it stands the others take 40% less damage), necromancer (raises one fallen creature once), storm cloud (lightning can't hurt it, ice deals ×1.5), assassin (can only be hit while it strikes), young dragon (pure fire can't hurt it; triple breath), bat swarm (bites heal the whole horde)
- [x] 4b. A mini-boss leads every 10th wave with an escort: Troll King (every third blow a slam that stuns), Banshee (wail seals one of your spells for 5 s), Bone Dragon (ghost fire on all three lanes), Demon Lord (summons imps); big title + gong + ring; no-stuck rules kept (passive creatures never alone, one totem/beetle/necromancer/assassin at most, hiding always ends, legendary shots get through everything); `SurvivalCreaturesTest` (12 tests) + `creatures_*` snapshots
- [x] 4c. The first time a player ever meets a new creature or a mini-boss, the game holds on a card (picture, what it does, how to beat it; several new ones in a wave come in turn); met creatures are saved in the profile (`seen_creatures`, nothing else touched). The bestiary has a new "⚔ Survival" tab with all 22 creatures (shadows until met; the first five count once a run reached their wave) – stats, description and how to beat it. Tests: `SeenCreaturesTest`, card test in `SurvivalCreaturesTest`, `BestiaryTest` (card + tab, snapshots)

## Part 6 – New worlds and story
- [x] 6a. The campaign story ("The Shattered Prism": the God of Chaos smashed the Prism of Ages, a shard in every world twisted its guardian; the player gathers them): a prologue, an opening for each world, and for all 63 bosses a backstory and a reason to fight (`BossStory`, English + gender-neutral Hebrew). Intro lines and defeat lines already existed for every boss (`introLine`, `BossLines` LOSE); `BossStoryTest`
- [x] 6b. Story panel on the boss intro screen and in the bestiary; the bestiary shows each world's opening; on the map the prologue and each newly opened world's card open by themselves once (saved as `seen_stories`), and "📜 Story" rereads it
- [x] 6c. World 10: "מפעל השעונים" (6 bosses + mega boss). Campaign order no longer follows the enum's `ordinal`: `Boss.index` counts non-mega bosses, so later worlds append after the mega bosses without moving any saved progress; titles for "all of them" stay tied to the original 54 bosses / 9 mega bosses (`EXPANSION_COUNT`, `EXPANSION_MEGAS`), so nobody loses a title. Bosses: the Tinker (wind-up toys in the side lanes with a burning fuse), the Steam Golem (fire heats the boiler = more damage, full pressure vents steam, ice cools), the Music Box Dancer (spells landing on the beat hit hard, off the beat glance off), the Forgemaster (forges up to 3 armor plates, lightning cracks one), the Cuckoo Owl (hit the open clock door or it strikes ever more hours), the Grand Clockmaker (3 phases: gears powering his shield, overclock slowed by ice, both) and the mega boss "Engine Heart" (4 phases, gear minions). New: `WorldMech`/`WorldHud` (meter + badge drawn without per-boss code), `WorldsBossLayer`, `ClockworkBossArt`, 5 projectile looks (bolt, steam, spring, bell, ingot), story, lines, 2-3 signature attacks each. Balance: 24-29/40 wins for the regular bosses, 16/40 for the final (median 176 s), mega 6/30
- [x] 6d. World 11: "הרי הקריסטל" (6 bosses + mega boss). The Mole King (digs in and pops up in another lane; light cracks show where, he is dazed for a moment after), the Resonant Golem (hits of one element build a resonance, switching dulls the hit), the Prism Fairy (a rainbow lock of 3 elements cast in order, a wrong color resets it), the Crystal Witch (crystals at the player's feet drink mana; a shield shatters them and cuts her), the Shard Lord (hits break shards off him that armor him and come back in a volley; fire melts them), the Crystal Dragon (3 phases: perching on peaks, crystals at the feet, shards + perching) and the mega boss "The Mountain's Heart" (a living geode, 4 phases, crystal minions). New: `CrystalMech` (lane hopping as one figure with a free aim, feet crystals and shards in plain saved fields), `CrystalBossArt`, 4 projectile looks (crystal, prism, geode, splinter), cue effects, `CrystalBossTest`. Balance: 24-30/40 wins for the regular bosses, 17/40 for the final, mega 8/30 (median 256 s)
- [x] 6e. World 12: "קרקס המקוללים" (6 bosses + mega boss). The Tightrope Walker (sways along a high wire without stopping: aim ahead; a hit makes her wobble), the Fire Eater (swallows fire to heal; ice douses his torches until fire relights them), the Balloon Clown (red balloons to pop for damage, black trap balloons to leave alone; a red one left floating heals him), the Strongman (lifts a giant dumbbell: enough damage during the lift makes him drop it on himself), the Knife Thrower (blindfolded she throws at the sound of spells: stop casting; without the blindfold the light dazzles her), the Ringmaster (3 phases: the wire, balloons + fire swallowing, the wire + the great lift) and the mega boss "The Big Top" (a living tent, 4 phases, balloon minions). New: `CircusMech` (sway, balloons, fire swallowing and the lift in plain saved fields), `CircusBossArt`, 6 projectile looks (pie, knife, ball, confetti, torch, dumbbell), cue effects, `CircusBossTest`. Balance: 24-28/40 wins for the regular bosses, 19/40 for the final, mega 8/30
- [x] 6f. World 13: "ממלכת החלומות" (6 bosses + mega boss). The Sandman (his sleep sand fills a drowsiness meter; full = dozing, mana slows to 40%; lightning wakes), the Shepherdess of Sleep (dream sheep leap a fence in the side lanes; five leaps send the player to sleep; shoot them first), the Giant Teddy (cushioned against single hits; a second hit right after the first tears his seams), the Dancer of Day and Night (by day weak to ice and shrugs off fire, by night the other way round; the sky warns before it turns), the Shadow Under the Bed (fear grows while the player stays quiet; full fear = a scare to shield), the Nightmare King (3 phases: sleep, day and night, fear + sleep) and the mega boss "The Endless Dream" (a sleeping crescent moon, 4 phases, sheep minions). New: `DreamMech` (drowsiness, sheep, the turning sky and fear in plain saved fields), `DreamBossArt`, 5 projectile looks (sleep sand, wool, pillow, moonbeam, dread), cue effects, `DreamBossTest`. Balance: 24-28/40 wins for the regular bosses, 18/40 for the final, mega 8/30 (median 308 s). Also: the mega bosses' summon warning no longer starts with a placeholder or uses a gendered imperative
- [x] 6g. World 14: "השער השמימי" (6 bosses + mega boss). The Star Weaver (two stars hang in the side lanes and a line forms between them; break a star before the line closes or a comet falls from both), the Celestial Archer (she aims a great arrow; a shield raised at the last moment sends it back into her, an early one only blocks), the Judge of the Scales (fire and ice tip the scales; keep them level or he heals and drops a judgment), Nova the Burning Star (heat rises with every fire and hit, ice cools it; at full heat a supernova to shield), the Gate Guardian (a barrier of light soaks spells, combos break it faster; broken = dazed and exposed), the Archon of the Gate (3 phases: scales, barrier, stars + arrows) and the mega boss "The First Star" (4 phases, star-node minions). New: `GateMech` (constellations, parry, scales, barrier in plain saved fields), `GateBossArt`, 5 projectile looks (comet, star arrow, weight, solar flare, light spear), cue effects, `GateBossTest`. Balance: 23-29/40 wins for the regular bosses, 16/40 for the final, mega 7/30 (median 322 s). Balance pass over all new worlds (10-14): first bosses ramp 31 → 30 → 28 → 28 → 26, every final is below its first boss (16-19/40), all new mega bosses 6-8/30. Also: the scales are drawn beside the boss (not over its name), the mega star is smaller, and three old Hebrew texts are neutral now ("לקרב!" instead of "הילחמו!", and the seal warnings)

## Part 8 – Real character designs
- [x] 8a. My wizard as a full-body character: a face (eyes with the wizard's magic glowing in them, brows, nose, cheeks, mouth), hair and a fringe under the hat, two arms in sleeves with hands (one gripping the staff), boots under the robe. Every hat, robe and staff is layered on the body as before; hoods and headdresses show the same face in shadow. New `fx/WizardArt.kt` (moved out of `Art.kt`)
- [x] 8b. Animations (`WizardPose`): idle breathing and blinking; casting leans in, raises the staff and gathers a spark in the free hand with an open mouth; a hit throws the body back with squeezed eyes; victory jumps with a raised fist, a grin and sparkles; defeat slumps and drops the staff. The pose follows hit/cast on its own, so every place that draws a wizard gets it. The AI opponent cheers or slumps when a duel ends, beaten survival wizards slump, the winners of a group battle cheer, the menu portrait does a small flourish every few seconds
- [x] 8c. AI wizards and opponents: each has its own look (`WizardLook`: skin tone, hair color, hair style, sometimes a short or long beard) picked from its name or id, so opponents no longer look like copies of each other; the player keeps a fixed look
- [x] 8d. Boss animations shared by all 98 bosses (in `BossArt.draw`, around each portrait): breathing at rest, swelling and leaning in to attack (also while charging a special), recoil with a squash and a shudder when hit, a swell + shudder + color flash + widening ring on a new phase, sinking and tilting when beaten, a gloating bounce when it wins. Wizard-type bosses got the new full-body face. Snapshots: `WizardSnapshotTest` (wizard sheet and boss states), before/after in `docs/snapshots/characters_before_after.png`

## Part 9 – Graphics and animation
- [x] 9a. Depth and lighting over every arena (`fx/Atmosphere.kt`): the opponent lights its part of the arena in its own color, a fill light rises from the player's side, slow shafts of light fall from above, big out-of-focus motes drift in front of everything with a stronger parallax than the arena's three layers, and a vignette pulls the eye to the middle. All of it scales with the graphics quality (and so with its automatic lowering)
- [x] 9b. Cinematic boss intro during the countdown: letterbox bars, the boss looms close and eases back into place, a burst of its light, and a name card (name, title, a sweeping underline) that springs in and slides away at FIGHT. New `fx/Ease` curves (out-cubic, in-out-sine, out-back, out-elastic, envelopes) used by the intro and the character poses; the countdown no longer flashes a stray "4"; an old gendered boss greeting is neutral now
- [x] 9c. Before/after snapshots: `docs/snapshots/characters_before_after.png` (wizards), `docs/snapshots/graphics_part9_before_after.png` (duel, boss, combo), `docs/snapshots/boss_intro.png` (intro frames)

## Final
- [x] README (Hebrew and English), full test run, CI. The full run (335 tests) found two failures, both fixed: the Archon was trivial with 100 upgrade levels (its barrier and scales now grow with the boss's HP scale; plain fights unchanged), and a coins test compared the first mega boss with the last campaign boss

# Premium update – progress

A checklist for the premium update (4 parts). Every finished sub-step is committed and pushed to
`main` and ticked here, so a new session can continue where work stopped. Rules: CI green, never
break saved progress, new text in Hebrew and English (string resources), RTL correct.

## Part 1 – Premium graphics, animation and VFX
- [x] 1a. Spells: rune circle on every cast, richer projectile cores and secondary particles, element remains on the floor after impacts (scorch, frost, cracks, sparks...) — already in AttackFx (pooled rune circles, cores, motes, remains); kept
- [x] 1b. Cinematic moments for signature combos and ultimates: camera zoom, screen-distortion shockwave, slow motion and bloom — ScreenFx.shockwave (mesh-warped arena layers + chromatic ring) and ScreenFx.punch; snapshot SnapshotTest.cinematicCombo
- [x] 1c. Characters and bosses: anticipation before a cast, follow-through, knockback on hits, a defeat animation for every boss (dissolve into light and particles) — DuelScene.updateFoeMotion (knock spring, cast follow-through, dissolve), WizardArt CAST crouch; snapshot SnapshotTest.bossDefeat
- [x] 1d. Juice outside battle: coins and magic points flying into the counter, level-up burst, reward particles on results screens — ui/RewardFx.kt (RewardLayer in AppRoot: coins fly into CoinAmount and clink as the number counts up; CoinChip counts and pops; burstOnShow on every level-up); ResultsShotTest.rewardJuice
- [x] 1e. Rendering and performance: bloom passes checked, ambient particles, new effects pooled and scaled by quality, automatic quality drop covers them; snapshots — fx/Bloom.kt: GPU two-pass bloom (RenderNode + RenderEffect blur, quarter res, additive) on Android 12+, off on LOW, weaker on MEDIUM; older phones keep ScreenFx's radial bloom; the governor's quality drop turns it down

## Part 2 – Deeper, real-sounding audio
- [x] 2a. New mixer: stereo output, per-voice panning, effects / UI / voice / music buses, a reverb and delay send, music ducking on big impacts, a limiter (no clipping); a UI volume slider (settings migration) — SoundEngine.mix (stereo), audio/Dsp.kt (Reverb, Limiter), Profile.uiVolume (old saves follow their effects volume); MixerTest
- [x] 2b. Synthesis toolkit: oscillators, FM, noise, resonant low/band-pass filters, ADSR, pitch sweeps, distortion; every sound built from attack / body / tail layers with random pitch and volume variants and a sub-bass layer for big impacts — audio/Dsp.kt (Svf, Biquad, Fm, Osc, Adsr, Pink, Delay, drive/tube/fold); random pitch and gain on every voice; sub-boom under strong hits
- [x] 2c. Element sounds rebuilt: fire, ice, lightning, earth, shadow, light, arcane (and the other elements) for cast, travel and impact; panning follows the spell's position — audio/ElementLayers.kt (attack + body + tail per element, 3 variants, loudness-evened), cast attack layer; DuelScene.panOf pans casts and impacts
- [x] 2d. Boss voices: a roar / voice per boss from formant synthesis; warning sounds before big attacks — audio/BossVoices.kt (a profile per boss from its world: pitch, throat size, growl, color layer; megas lower with sub-bass), Sfx.WARNING horn on big attacks, warnings and new phases; BossVoiceTest
- [x] 2e. Procedural music per world that intensifies in boss fights and at low HP, with crossfades — audio/Music.kt (a theme per chapter + menu: base and drive stems, 16-bit stereo, built in the background), DuelScene.updateMusic/musicTheme

## Part 3 – Skins shop
- [x] 3a. Data: a fifth rarity (מיתי / Mythic), new slots (full skins, auras, victory animations, spell color themes), earned-only exclusives; saves keep every owned and equipped item
  - `game/Cosmetics.kt`: `Aura` (12), `Trail` (10), `Victory` (7), `SpellTheme` (8), `Skin` (7 full looks: each sets hat, robe, staff, aura, trail and victory). New sets SAKURA, CLOCKWORK, CELESTIAL, ABYSS (hat/robe/staff each, drawn in `GearArt`). `Rarity.MYTHIC`
  - Profile keys `gear_aura`, `gear_trail`, `gear_victory`, `gear_theme` (absent in old saves = none); owning a skin unlocks its pieces
  - Network: a trailing `extras` string ("a#;t#;v#;c#") on `NetMsg.Hello`, `GroupMsg.Join` and each roster member (older versions stop reading before it); peers draw it with `Gear.withExtras`
- [x] 3b. Art: new hats, robes and staffs up to mythic, full-character skins, auras and victory animations, all drawn in code with particles for legendary and mythic
  - `GearArt`: sakura (kimono, sash bow, blossoms, falling petals), clockwork (apron, turning cogs, gauge, goggles top hat with steam), celestial (constellations, crescent crown, orbiting planets), abyss (void eye, glowing veins, horned crown, tendrils); capes; mythic trim; sleeves match fixed-color robes; mythic runes and motes shift through the rainbow
  - `fx/CosmeticArt.kt`: 11 auras and 6 victory animations, all a function of time (shown the same in battle, previews and lobbies); `WizardArt` draws them behind and in front of the body; spin, levitation and throne change the victory pose itself
  - `DuelScene.cosmeticTrail`: 9 spell trails in the particle system (the caster's skin, looks only)
  - Snapshot: `WizardSnapshotTest.skins` (skins_now.png)
- [x] 3c. Shop: big animated try-on preview, filters, daily deal, bundles and sets, prices in gold coins (some in magic points), featured skin of the week
  - `WardrobeShop`: skin of the week panel (`FeaturedSkin`, 25% off, changes every Sunday, a remote id may pick it later), set bundles (`GearBundle`, the missing pieces 20% off, `ProfileRepository.buyBundle`), price filter (coins / points / earned only), "exclusive, never sold" label, rainbow frames for mythic, the preview plays victory animations, loops a spell orb with the trail being tried and shows a theme's spell colors (`CosmeticOverlay`, `CosmeticArt.trailPreview`)
  - Test: `ShopScreenTest.skinOfTheWeekAndSetBundles`
- [x] 3d. "My skins": equip and mix every slot; skins sent to the other players in multiplayer
  - `WardrobeScreen`: 8 tabs in two rows (hat, robe, staff, aura, trail, victory, theme, skin), the preview shows the trail / theme / victory of the open tab, the summary line lists what is worn; peers see aura, trail and victory through the `extras` field (3a)

## Part 4 – Internal tools and remote config
- [x] 4a. Internal tools: entry and storage
  - `diag/Gate` (salted hashes only), `diag/Extras` (own preferences file, apart from the save; attempt lock), `diag/ToolCfg`, `diag/Lx` (texts kept encoded; regenerate with a script: XOR key in the file, then Base64, English then Hebrew per entry)
  - `ui/ProfileExtras.kt`: `ProfileExtraField` (under the profile name), `ExtrasCrown` (main menu), `DiagnosticsPanel` (`Screen.Extras`); tests in `diag/ExtrasTest`
- [x] 4b. Internal tools: panel and single-player tools
  - `ui/ExtrasPanel.kt`: one switch per tool plus a per-tool "with friends" switch, sliders and steppers, pages for jumping to a boss and phase, stats, save copies, the error log and balance results (`game/BalanceSim`, shared with `BossBalanceTest`)
  - `game/SpellPower` multipliers and `Tweak` on each `Wizard`; `DuelScene` speed, freeze, standing opponents, overlay with hitboxes; `GameView` slow-frame simulation; survival start wave and `SurvivalDirector.spawnTest`
  - `ProfileRepository`: `savedProfile` (always the stored values), an open view (`Profile.everythingOpen`, never written), `setStats`, `exportSave` / `importSave` / `resetSave` (`SaveDump` JSON); `diag/Keep.kt`: `SaveKeep` copies and `ErrorLog` (crash handler)
  - `ui/EffectsLab.kt`: every spell, combo, triple, boss attack and sound on demand; tests in `ui/ExtrasPanelTest`
- [x] 4c. Internal tools: multiplayer support
  - The handshake's extras field carries "x" flags, "m" and "n" (only while open; older versions skip them); `Extras.wire` / `Extras.peer` (values clamped)
  - Net duel: both phones set each wizard's `Tweak` (the host decides hits); group battles: the host's `powerOf` and each phone's stand-in foe use the sender's shared tools
  - Crown and gold name everywhere a name shows while open (`crowned`, `nameColor`, `Wizard.badge`); games with friends use the real save unless that tool is also shared
- [x] 4d. Shared config (`remote/config.json`, read on start and on return at most every 3 hours, cached in a file, checked item by item, safe limits, an unreadable file changes nothing)
  - `remote/RemoteConfig.kt` (model and validation), `remote/Remote.kt` (fetch, cache, what is on now; the date tool shifts its clock)
  - Main menu: messages (closable), events with a countdown, the weekly challenge (`ProfileRepository.claimWeekly`, paid once per id); double XP and double boss coins at every reward, a shop sale on sold gear and skins (not upgrades, so refunds stay exact), a featured boss (double coins), the skin of the week, remote balance in `SpellPower` and `BossBrain` (0.7–1.3), and a minimum version that blocks the menus until the update
  - Tests: `remote/RemoteTest`
- [x] 4e. Gift codes: "קוד מתנה" in Settings (`GiftCodePanel`, `remote/Gifts.kt`); only salted PBKDF2 hashes in the public file; each code once per phone, expiry, five tries a minute; rewards coins, magic points and a skin (capped at 5000). A total count across all players would need a server, so it is not offered
- [x] 4f. Internal tools: config editor (`ui/ConfigEditor.kt`): a form for messages, events, gift codes (salt and hash made on the phone; the plain code never reaches the file), the weekly challenge, balance, minimum version and skin of the week; copies the JSON, opens the GitHub edit page, short steps, and a preview of the banners
- [x] 4g. Internal tools: group room options (lock, remove a guest, fire-only spells, double HP, no combos, a time limit that ends the battle by HP, a random arena; `game/RoomRules.kt`, sent as a trailing roster field older phones skip), three extra wardrobe items (`GearUnlock.Hidden`), a "what's new" text editor (`ui/NewsEditor.kt`), and the build workflow skips pushes that only change `remote/`

## Final
- [x] README (public parts only), full test run (376 tests; only the known `BossBalanceTest.upgradeLevelsHelpButNeverTrivialize` MEGA_CIRCUS check fails, the same as before this update), CI green, short summary

# Stability update: worlds 10–14, then new characters

## P0 – Crashes from world 10 on
- [x] Root cause: the mega bosses of worlds 10–14 had no reward glow (`WizardColors.megaGlows` held 9 colors for 14 mega bosses), so opening their intro (and anything showing that glow) read past the list and closed the app. Five glows added at the end of the list (saved colors keep their numbers)
- [x] Audio: the mixer thread had no guard, so any error there (for example a backwards or NaN pitch reading before a sound's start) closed the app; every voice's rate, gain, pan and send are now made safe, a failed block is logged once and played as silence, and a NaN can't silence the reverb or limiter for good
- [x] Safety net: `GameView` catches an error in a frame's update, draw or touch, logs it once per kind and goes on; a scene that keeps failing stops and the fight shows "something went wrong" with "send report" (copies the report) and a way back, instead of closing
- [x] Crash reports: `ErrorLog` keeps the last errors with the screen, the boss, its phase and both sides' health; a crash that closed the app is offered on the next start ("send report" copies it with the app version and phone model); the internal log page copies the same report
- [x] Tests:
  - `LateWorldsCrashTest` (one class per world, `-Dtest.forks=3`): every boss and mega boss of worlds 10–14 won with a save and resume every 11 s, lost on Hard, and started at every phase, every frame drawn
  - `LateWorldsUiTest`: each world's story card and map tab, and per boss the intro, the fight screen, save and resume, and the results after a win and a loss; it fails on any error the game caught too
  - `WorldDataTest`: per-world and per-mega data covers every world
  - `CrashReportTest`, `MixerTest.badPitchOrGainNeverBreaksTheMix`
  - `LateWorldsCostProbe` (`-Dcost.probe=1`): frame cost per world (the later worlds cost the same as the first)

## P0b – Boss data looked up by boss, never by list position
- [x] The reported crash (`BossIntroScreen`, index 21 of 21) was in version 1.0.99: the intro's mega-glow line read `allGlowNames[8 + 4 + place among mega bosses]` from a list with 9 mega glows. Version 1.0.100 had already added the missing glows; this removes the cause
- [x] One source of truth on each boss: `Boss.megaGlow` (color, name, and its saved slot, so old saves keep "glow12".."glow20"), `Chapter.mega` (by name), `Boss.chapter` (from a map built once, clamped), `Boss.byName`; `WizardColors` builds the mega glows from the bosses and has safe `glowColor`/`glowName`/`robeColor`/`megaGlowIndex` (null when none)/`megaBossOfGlow`
- [x] Fallbacks instead of crashes: the intro and results screens, Boss Rush (current and next boss), the "beat X to unlock" hint, `MegaSpec.of`, the profile screen's colors, color reward names
- [x] Already safe and checked: arenas and stories (`when` over every boss), music (unknown worlds use the menu theme), stars and saves (stored by boss name), bestiary, Boss Rush lists (filtered from the boss list)
- [x] Tests: `AllBossIntroTest` (every boss and mega boss intro, normal and hard, every world map and bestiary page, in a new save, a save with the campaign beaten and one with everything beaten); `WorldDataTest.everyBossHasAllItsData` and `unknownIndexesFallBackInsteadOfCrashing`

## New characters
- [x] A. Data model (`game/Hero.kt`: 25 heroes, 3 colour sets each, rarity, unlocks, own cast style and trail),
  rig and cel-shading framework (`fx/HeroArt.kt`), `Gear.hero`/`heroVariant` (network letters p/q),
  first six bodies (young mage, elf, dwarf, fox, dragon kin, lich), review sheets (`HeroSheetTest`)
- [x] B. The other 19 bodies, each reviewed from PNG sheets at shop, battle and icon size and fixed
- [x] C. Profile selection and ownership (`Profile.hero`, `setHero`, `buyHero`: gold coins, magic points, or free during an event; locked ones fall back to the classic wizard), the shop's third tab "דמויות" and its own screen from the shop hub (`ui/HeroShop.kt`: live preview going through its moves, story, rarity, which wardrobe items it wears, color sets with prices, choose/buy/claim, the collection with silhouettes and how to get each, an "X/Y" count), and "ניסיון בקרב" (`ui/HeroTrial.kt`: a practice dummy, nothing lost or saved, the character shown casting beside the fight). Tests: `HeroShopTest`
  - The staff emoji 🪄 and the rock 🪨 are not on Android 8: replaced with 🔮 and ⛰
- [x] D. Shown everywhere: the menu header and profile (`WizardPortrait` draws the hero), the campaign map (the character walks the path to the next boss, `mapHero`), every results card (victory jump or defeat slump: boss, duel, Boss Rush, survival; `ResultHero`), the practice fight, and to other players in local and group games (`Gear.encodeExtras` letters p/q, read by older phones as nothing). Battles are seen through the player's eyes, so the opponent sees the character. AI opponents are characters too (easy: young mage, medium: storm shaman, hard: void lord), and the spell trail falls back to the character's own. Tests: `HeroShopTest.characterShowsOnTheMapAndResults`
- [x] E. `docs/characters.png` (the public characters, Hebrew names and rarity), README (Hebrew and English), save tests (`HeroSaveTest`: old saves play the classic wizard, locked or unknown choices fall back, buying twice or out of order costs nothing, mega-boss characters come with the win)
- Not redrawn in this update: the campaign bosses keep their earlier art (the computer opponents became characters)

## Numbers, spell art and more tools
### Part 1 – Numbers on one line
- [x] `ui/Numbers.kt`: `Num.plain/full` (grouping by the app language, wrapped as left-to-right so Hebrew never reorders it), `Num.compact` (29.1K, 1.2M, 1B; rounding to 1000 rolls up), `NumberText` (one line, never wraps; a shortened number shows the full one on a long press), `AmountPill` (grows to fit its number with padding)
- [x] The coins and magic points pills in the menu header share one look and height; when the header column is narrow they switch to short numbers from 10,000 (otherwise from 100,000)
- [x] Numbers in the shop, wardrobe, characters, daily tasks, Boss Rush, survival, duel and group results, campaign rewards and the level badge use the same formatting and never wrap
- [x] Tests: `NumberDisplayTest` (0, 999, 29,084, 1,250,000 and 999,999,999 in Hebrew and English: every number on one line, inside its pill, the two pills side by side or stacked without overlap, same height; snapshots `numbers_he.png`/`numbers_en.png`)
### Part 2 – Spell graphics
- [x] a. `fx/SpellTex.kt`: procedural textures made once in the background (tileable fractal noise): looping flipbooks of noise fire, electric plasma, swirling energy, a churning void/mist and water caustics, smoke puffs, a honeycomb and a dissolve mask. Drawn as additive sprites, they give shader-like animated fire and smoke on every phone. Graphics quality gets a fourth level, "Ultra" (saved settings keep their level; the game still lowers the level for a fight when it runs slowly)
- [x] a. `fx/SpellArt.kt`: the flight of every spell by element, layered (trail following the shot's real path, textured body, hot core, anamorphic flare, secondary bits): fire tongues and smoke, a faceted turning ice crystal with frost mist and glints, plasma with crackling arcs, dust and pebbles, a water sphere with caustics and droplets, wind rings and speed lines, orbiting leaves, a dark void with violet rim, light rays and glints, rune rings and glyphs, a clock with echoes. The fireball, ice spike, lightning head and meteor (rock with molten cracks and a long fire tail) are drawn new
- [x] b. Impacts: pooled element blasts (an element-tinted flash, two shockwaves, flame petals and smoke billows, a frost star and flying shards, plasma and arcs, rocks and dust, a splash crown, a wind spiral, a leaf burst, a void that swallows then bursts, light rays, rune rings, clocks); the old particle bursts were cut down so hits no longer wash out to white. The meteor leaves a crater of stones
- [x] c. Shields: a hexagonal energy dome (honeycomb brighter at the rim, ripples of lit hexagons from each hit, dissolving in noisy holes as it runs out). Vortex: two flattened counter-turning spirals with a dark eye and motes pulled inwards. Healing: a column of light, rays, rising motes and plus signs, a ring of runes on the floor
- [x] Review: `SpellSheetTest` renders contact sheets of every spell (cast, flight, impact); `SpellTexTest` checks the textures move and loop
- [x] d. Combos merge their elements: each element pair has a reaction (fire + ice or water = steam, lightning + water or air = a storm cloud with lightning inside and rain, fire + earth = magma, earth + water = mud, nature + water/light/earth = a bloom of petals, ice + air or water = a blizzard, fire/arcane/ice + lightning = plasma, fire + air or nature = a ring of wildfire, shadow + light = an eclipse, shadow + anything = corruption, arcane or time + anything = a rift of rune rings, earth + air = a sandstorm). A shot carrying two elements braids both colors along its trail into a merged head wrapped in its reaction; the cast and the impact show the reaction too. Big combo moments use fewer particles and a gentler, tinted flash and bloom so they don't wash out to white
- [x] e. Cinematics (`fx/Cinematic.kt`): a legendary triple, the meteor and the nova take the whole screen for a moment: the arena darkens, film bars slide in, speed lines rush to the center, each spell's rune ring swings in and merges into the core (the burning sky for the meteor, light drawn in from everywhere for the nova), then rings of every color burst out. The legendary orb is drawn new: the three element bodies orbit a core in the combo's color with a three-colored braid behind it. Shorter in online fights; off on Low
- [x] e. Ultra on Android 13+: the whole frame is bent by a shader (`fx/Distortion.kt`): heat haze around fire, magma and steam, and a ripple along every shockwave. Any shader error turns it off for good and the game draws normally
- [x] e. Review fixes: trails keep their length in slow motion (no more white pile-ups), triple shots no longer stack the travel light and a second reaction on top of the orb, white glow colors replaced with each combo's color
- [x] Review sheets kept in `docs/spells/` (JPEG, see its README for how to make them again)
### Part 3 – Shared config content and test tools
- [x] a. `remote/RemoteContent.kt`: the shared config can now also carry feature switches (online, groups, survival, daily, Boss Rush, shop, wardrobe, gift codes; all on unless switched off), a maintenance note that can close games with other phones, a seasonal theme for the menus (winter, spring, summer, autumn, spooky, festive), special bosses (a campaign boss with its own name, colors, HP, damage and speed, and a one-time reward), event arenas (a color wash, fog and weather over an open arena), event looks anyone can wear while the event is on, and event achievements (totals of the save, a one-time reward). Cooldowns join the remote balance. Every list is capped, every item checked alone, every number kept inside its limits; anything unreadable is skipped and the rest still works
- [x] a. Players see it on the main menu (`ui/EventContent.kt`: maintenance, special bosses, achievements with progress bars, looks to wear), in the arena list (event arenas) and in the menus (switched-off parts closed). A special boss never counts for the campaign, stars or records. The save gains two optional fields (worn look, event arena) that do nothing once the event is over; older saves read as before
- [x] a. Test tools: a local draft of the whole config that every editor writes into (parts it doesn't know are kept), a local preview of the draft, and bench settings kept apart from the save. Tests: `remote/RemoteContentTest`
- [x] b. The test tools are grouped in tabs, with editors for every new part of the shared config (special bosses with a color preview and a try-out fight, event arenas, event looks on a wizard preview, achievements, seasonal themes with a live preview, switches and the maintenance note, a timeline of dated items with a preview of the menu on any day), a spell bench (per-spell damage, mana and cooldown on the practice screen, then into the shared balance inside its limits), a stats page with charts, many gift codes at once (hashed on the phone, only the hashes go into the file, never past its limit) and export / import of the tool settings. Everything is saved into the local draft and checked by the same reader every phone uses before it can be published. Tests: `ui/ExtrasToolsTest`
- [x] c. Battle test tools (`game/Watch.kt`, `ui/WatchScreens.kt`): a sandbox fight against any boss or computer wizard (it can stand still), computer against computer (watch it, or a quick result of 20 fights without a screen), two bosses against the same simulated player and seeds (which one is harder) and a computer wizard against a boss to watch, recordings of these fights (every cast with its time and the random seed; played back, copied and pasted as text), and on each of these screens its own speed, slow motion on big hits, hidden bars and the live spell tuner on top of the fight. The computer wizard can now play either side. Nothing there is saved or rewarded. Tests: `game/WatchTest`, `ui/ExtrasToolsTest`
- [x] d. Labs: every sound with its own pitch and volume plus every music theme; a particle lab (tap for a burst of the chosen kind, count, spread, size, gravity and colors); a network lab (delay, jitter and lost messages added to games with other phones from this phone, with presets; nothing changes at zero or with the tools closed); and a performance page (frame times of the last game screen with a graph and the share of slow frames, recorded only while the tools are open, plus a drawing test of this phone). Tests: `ui/ExtrasToolsTest`
- [x] e. With friends: in a duel, a group battle or a group room, the phone with the tools open gets a small menu for everyone: match events (meteor shower, double damage for 20 s, mana storm, healing rain), pause and slow for everyone (slow ends by itself after 10 s), a gift of coins to a friend (at most 500 each, paid at most 3 times a day on the phone that receives it) and, for a spectator, a director (the camera follows the newest big hit, bars hidden). New messages in both protocols (`NetMsg.Live`, `GroupMsg.Live`; older versions ignore them); every phone checks each value before using it, and in a group battle the host passes it on and holds its bots while paused or slowed. Tests: `game/LiveOpsTest`
### Part 4 – Save and resume Boss Rush runs
- [x] `game/RushSave.kt`: a run (Full, Short or Clash of Giants) can be kept with "שמור ויצא" from its pause, in the middle of a fight or between two fights. It keeps the run's own boss list, how many bosses were beaten, the HP carried between fights, the run's clock and, mid-fight, the whole fight as the single boss save keeps it (both sides' HP, mana, cooldowns and effects, the boss's phase and mechanics). Bosses are kept by name, so later versions still read the save; a save that no longer fits is not offered
- [x] One slot per mode (`rush_save_full`, `rush_save_short`, `rush_save_mega`), apart from the single boss save; DataStore keeps them across closing the app, restarts and updates. The clock is stored, so it stands still while the run is saved and record times stay fair
- [x] The pause in a run: go on, "שמור ויצא" or "פרוש" (ends the run; the bosses beaten so far give their record, XP and coins). Back opens the pause instead of leaving. Between two fights the results screen also has "שמור ויצא" (the run goes on with the next boss)
- [x] The campaign map shows "המשך ריצה" for each saved run (mode, boss X of Y, time, mid-fight or between fights, HP), with a way to delete it, and asks before a new run of the same mode would delete the saved one
- [x] Tests: `game/RushSaveTest` (saved mid-fight it comes back exactly and fights on; saved between two fights it goes on with the next boss and the carried HP; bad saves refused), `ui/RushResumeTest` (the real screen resumes both kinds and saves again, the clock stands still while saved, retreat counts the bosses beaten, separate slots, the overwrite warning)

# Web version – progress

The game in a browser, from the same code as the Android app (Kotlin Multiplatform + Compose
Multiplatform). Address: https://gavrielhain.github.io/Spellcast/

Modules:
- `:shared` – the whole game. `src/commonMain` = plain Kotlin; `src/sharedMain/kotlin` = game code
  compiled for BOTH targets against the same class names (on Android the system's own
  `android.graphics.Canvas`, `org.json`…; in the browser the small versions in `:webshim`);
  `src/androidMain` = Android only (camera, Nearby, updater, AudioTrack); `src/wasmJsMain` = browser only.
  All tests are in `src/androidUnitTest` (`gradle :shared:testDebugUnitTest`).
- `:app` – a thin Android shell (id, signing, version, hand model).
- `:webshim` – the few Android/Java classes the game uses, written for the browser.
- `:web` – a thin web shell (page, fonts, icons).
- `:webaudio` – the small sound program of the page's workers.

## Web 1 – Modules
- [x] 1a. Split `:app` into `:shared` + a thin shell; same app id, permissions, signing and save
- [x] 1b. `:webshim`: canvas/paint/path on Skia, org.json, java.time, crypto, DataStore on localStorage

## Web 2 – The game runs in the browser
- [x] 2a. Platform-free code in `sharedMain`, compiled for wasmJs
- [x] 2b. Strings (EN/HE), fonts with Hebrew (`tools/webfonts.py`), emoji, RTL
- [x] 2c. Page shell; every mode opens; mouse and touch casting

## Web 3 – Browser features
- [x] 3a. Sound engine through Web Audio: commands → mixer worker (the same `SoundEngine`) → AudioWorklet
- [x] 3b. Saving (localStorage), "save file" panel in the settings of both versions; cross tests: `CrossSaveTest` (app) and `web/test/check.js` (browser) share two real files in `web/test`
- [x] 3c. Responsive layout (centered column on wide screens, scaled down in low windows), fullscreen, graphics quality with automatic lowering; a fight takes about 5 ms of page time a frame. Long frames are split in two (`GameView`), and the opponent's recoil is stable at any frame rate (`SlowFramesTest`)
- [x] 3d. Shared settings (remote/config.json)

## Web 4 – Online multiplayer (web and Android)
- [x] 4a. MQTT over secure WebSockets (`net/online`): room codes, end-to-end encryption, four public brokers at once, `OnlineTest`
- [x] 4b. Online duel and group battles on both platforms (`OnlineDuel`, `OnlineGroup` behind `DuelLink`/`GroupLink`); Nearby stays as it was
- [x] 4c. `web/test/meet.js` + `AppMeetsWebTest`: the app's own code duels the website in a real browser, both ways round; group battle checked between two browsers

## Web 5 – Publishing
- [x] 5a. GitHub Pages workflow (`web.yml`: build, browser check, publish), PWA that opens offline after one visit, version in settings
- [x] 5b. Screenshots in `docs/web`, README, summary

Settings → Pages → Source is "GitHub Actions". A green "Website" run means the site was published.

# Trailer

A 45 s film (vertical 1080x1920 and horizontal 1920x1080, 60 fps) rendered from the game's own drawing code.
Everything is made by `trailer/make.sh`; the storyboard is `Film` in `TrailerShots.kt` (test sources of `:shared`).
- [x] 1. Rendering tool (`TrailerKit/Shots/Render.kt`): scripted shots, camera, slow motion, titles, particles; preview, video and sound modes
- [x] 2. Narrator (`voice.py`), music (`music.py`), mix (`mix.py`), one script for all of it (`make.sh`, see `trailer/README.md`)
- [x] 3. Full render, grade, encode (two passes, ~41 MB each); checked: key pictures of both files, hits against picture (same frame), -13 LUFS with a true peak of -0.8 dB, every narrated line understood by a speech recognizer
- [x] 4a. Finished videos in `trailer/`
- [ ] 4b. GitHub Release with the tag "trailer" holding both videos (a cloud session may not create releases: HTTP 403)

# Codes update

- [x] 1. Balances (XP, magic points, gold coins) are Longs that never overflow, numbers up to 9.2Qi fit their pills, save version 6 (older saves and files load as they are). Bosses, chapters, modes, spells, titles, colors and exclusive items can be opened ahead of the journey without skipping it; players pick which of their titles shows. Tests: `data/BalancesTest`, `CrossSaveTest`
- [x] 2. Codes that carry their gift: rewards, last date and player packed into bytes and signed (Ed25519, `remote/Pack.kt`, `remote/Codes.kt`), checked with no internet on Android and in the browser; short words from the shared file can hold a whole gift too, and old codes keep working. Rewards and the used code are saved in one step (all or nothing, once); used codes are part of the save, and loading a file or starting over never makes one new again. Gifted upgrade levels aren't turned into points by the daily reset. Tests: `remote/CodesTest`, `web/test/code.json`
- [x] 3. Redeem screen: paste (a whole message is fine), scan a QR with the camera or from a picture, clear messages, and a chest that opens with the rewards jumping out one by one (tap to hurry, skip to the list). `ui/GiftPanel.kt`, `ui/GiftChest.kt`, `ui/CodeTools.kt` (one per platform). Test: `ui/GiftUiTest`
- [x] 4. Internal tools
- [x] 5. Tests, README, website check

# Backgrounds update

Every place is painted by `fx/scenery`: `Stage` (six depth layers, camera, lights, particles, reactions), `Ink` (the brush:
stone, wood, ice, cloth, crystal, columns, trees...), `Tex` (procedural textures), `Live` (everything that moves) and one file per place.
`BackdropSheetTest` renders them (`-Dbg.tag=x -Dbg.only=TOWER,CAVE -Dbg.kind=empty,fight,mega`), `tools/bg_sheet.py` makes the sheets in `docs/backgrounds`.
- [x] 1. Picture tool, "before" pictures, the scenery engine
- [x] 2. The Wizards' Tower as the benchmark, then the cave, library, volcano and sky temple
- [x] 3. The 14 campaign worlds, their mega boss versions and phase changes
- [x] 4. Menu backgrounds (`MenuPlaces`, `ui/SceneBackdrop`; `MenuShotsTest` renders the real menus over them)
- [x] 5. Tilt setting (`fx/Tilt`, on by default), hot air bends the picture on Ultra (Android 13+), a clear camera view in air casting,
  empty strips of layers are cut (8-17 MB for a place), the menus' scenery is freed when a fight starts, `SceneryTest`; sheets in `docs/backgrounds/README.md`

# Online update

Playing over the internet needs only the internet, and must feel instant. Tests run on a simulated network (`SimNet`).
- [x] 1. Online and nearby are separate: online never touches Nearby Connections, radios or their permissions; the nearby mode asks when it is tapped. Online is first in the menu, for every mode
- [x] 2. Easy joining: WhatsApp invite with a link (`/join/#CODE` opens the app, the website or the download), paste, recent friends with one-tap invites (`Invites.kt`)
- [x] 3. Measuring (`NetStats`): ping, cast to shown, message sizes and rates, queue; in the "report a problem" log
- [x] 4. Direct connections (`Direct.kt`, `Rtc.kt`): WebRTC with an ordered and a fast channel; the brokers carry the setup (sealed) and the game where a direct way is blocked, always the quickest one for both sides
- [x] 5. Protocol 8 (duel) / 2 (group): shared clock, cast times, hits shown at once and corrected smoothly, shields judged by when they were cast (up to 200 ms), small state updates only on change
- [x] 6. The ping and the way (direct / server) in lobbies and battles, tips, a connection check (`NetCheck`)
- [x] 7a. Tests: `NetFairTest` (50/150/300 ms, jitter, 5% loss), `NetGroupTest`, `NetPathTest`, `InvitesTest`, `OnlineScreensTest` (a whole duel and rematch with no permission)
- [x] 7b. `web/test/pair.js`: two real browsers fight directly (WebRTC), then over the broker once that is cut
- [x] 7c. `web/test/meet.js`: the app's code and a browser fight both ways round, the browser coming by the invite link
- [x] 7d. Full test run; a rematch could end at once by the last round's "over" (fixed: the engine's own round counts, `NetFairTest`)
- [ ] Known from before this update: `BossBalanceTest.upgradeLevelsHelpButNeverTrivialize` fails for MEGA_CIRCUS (few upgrades help too little)
- [ ] The native WebRTC part of the Android app was not run on a real phone here; if it can't start, the game uses the brokers
