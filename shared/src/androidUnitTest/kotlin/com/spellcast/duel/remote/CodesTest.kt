package com.spellcast.duel.remote

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.spellcast.duel.data.Amounts
import com.spellcast.duel.data.Opened
import com.spellcast.duel.data.ProfileRepository
import com.spellcast.duel.data.Progression
import com.spellcast.duel.data.Titles
import com.spellcast.duel.diag.Gate
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.Chapter
import com.spellcast.duel.game.GearUnlock
import com.spellcast.duel.game.Skin
import com.spellcast.duel.game.Spell
import com.spellcast.duel.game.SpellUpgrades
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** Gift codes: what they hold, their signature, and redeeming them exactly once. The key here is only for tests. */
@RunWith(RobolectricTestRunner::class)
class CodesTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val repo = ProfileRepository(context)
    private val seed = Gate.derive("only for tests".toCharArray(), ByteArray(16) { it.toByte() }, 1000, 32)
    private val realKey = Codes.key
    private suspend fun p() = repo.savedProfile.first()
    private fun code(pack: Pack, expires: Long? = null, player: String = "") = Codes.sign(Codes.body(pack, expires, player), seed)
    private suspend fun redeem(text: String) = Gifts.redeem(repo, text)

    @Before fun setUp() = runBlocking<Unit> {
        Codes.key = Signer.publicKey(seed)
        Remote.http = { throw java.io.IOException("offline") }
        Gifts.resetForTest(context)
        repo.clearForTest(); repo.migrate()
    }

    @After fun tearDown() {
        Codes.key = realKey
        Remote.setForTest(RemoteConfig.EMPTY)
        Remote.clock = { System.currentTimeMillis() }
        Gifts.resetForTest(context)
    }

    /** Every kind of reward there is, together. */
    private val all = Pack(
        coins = 7, points = 1_500, xp = 2_000, addLevels = 3, toLevel = 12,
        items = (Pack.allGear.map { it.key } + Pack.allHeroKeys + Pack.allEffects.map { it.ownedKey }).toSet(),
        colors = Pack.allColors.toSet(), opened = Opened.everything,
        upgrades = Spell.entries.associateWith { 1 + it.id % 7 }, message = "מזל טוב! 🎉 Enjoy",
    )

    @Test fun aCodeWithEverythingTogether() = runBlocking {
        val text = code(all)
        println("a code with everything: ${text.length} letters; a small one: ${code(Pack(coins = 500, message = "שלום")).length}")
        assertTrue("it still fits a QR code", text.length < 1200)
        assertEquals(all, Codes.open(text)!!.pack)
        val r = redeem(text)
        assertEquals(Gifts.Outcome.OK, r.outcome)
        assertEquals(all.message, r.pack!!.message)
        assertEquals(all.rewards(), r.given.map { it.reward })
        val p = p()
        assertEquals(7L, p.goldCoins); assertEquals(1_500L, p.magicPoints)
        assertEquals("level 10 from the XP, and three more", 13, p.level)
        for (g in Pack.allGear) assertTrue(g.key, p.gearUnlocked(g))
        for (h in Pack.allHeroes) for (v in h.palettes.indices) assertTrue(h.variantKey(v), p.heroVariantUnlocked(h, v))
        for (e in Pack.allEffects) assertTrue(p.effectUnlocked(e))
        for (i in 0 until 12) { assertTrue(p.robeUnlocked(i)); assertTrue(p.glowUnlocked(i)) }
        assertEquals(Spell.entries.toList(), p.unlockedSpells)
        for (s in Spell.entries) assertEquals(1 + s.id % 7, p.upgradeLevel(s))
        for (b in Boss.entries) assertTrue(p.bossUnlocked(b))
        assertTrue(p.hardOpen && p.rushOpen && p.megaRushOpen)
        assertEquals(Titles.all, p.ownedTitles)
        // Opened, not beaten: the journey is still ahead.
        assertEquals(0, p.bossesBeaten)
        // Nothing hidden is in "everything".
        assertTrue(Pack.allGear.none { it.unlock == GearUnlock.Hidden } && Pack.allHeroes.none { it.unlock == GearUnlock.Hidden })
        // Each reward says "had it" once it is there.
        for (g in r.given.map { it.reward }) if (g !is Reward.Coins && g !is Reward.Points && g !is Reward.Xp && g !is Reward.Upgrade && g !is Reward.AddLevels) assertTrue("$g", g.owned(p))
    }

    @Test fun hugeAmountsNeverOverflow() = runBlocking {
        val huge = Pack(coins = Long.MAX_VALUE, points = Long.MAX_VALUE, xp = Long.MAX_VALUE, addLevels = Int.MAX_VALUE, toLevel = Int.MAX_VALUE, upgrades = mapOf(Spell.FIREBALL to Int.MAX_VALUE))
        assertEquals(huge, Codes.open(code(huge))!!.pack)
        repeat(2) {
            assertEquals(Gifts.Outcome.OK, redeem(code(huge)).outcome)
            val p = p()
            assertEquals(Long.MAX_VALUE, p.goldCoins); assertEquals(Long.MAX_VALUE, p.magicPoints); assertEquals(Long.MAX_VALUE, p.xp)
            assertEquals(Progression.MAX_LEVEL, p.level); assertEquals(999, p.upgradeLevel(Spell.FIREBALL))
        }
    }

    @Test fun levelsOnlyGoUp() = runBlocking {
        repo.setStats(xp = Progression.totalXpForLevel(20) + 100)
        redeem(code(Pack(toLevel = 5)))
        assertEquals(Progression.totalXpForLevel(20) + 100, p().xp)
        val r = redeem(code(Pack(addLevels = 2)))
        assertFalse(r.given.single().had)
        assertEquals(22, p().level); assertEquals(Progression.totalXpForLevel(22) + 100, p().xp)
        redeem(code(Pack(toLevel = 30)))
        assertEquals(30, p().level)
        redeem(code(Pack(addLevels = 500)))
        assertEquals(60, p().level)
        assertTrue(redeem(code(Pack(toLevel = 60))).given.single().had)
    }

    @Test fun aChangedCodeIsRefused() = runBlocking {
        val good = code(Pack(coins = 5, message = "hi"))
        val start = Codes.PREFIX.length
        // Every letter of it, changed one at a time.
        for (i in start until good.length) {
            val other = if (good[i] == 'A') 'B' else 'A'
            val bad = good.replaceRange(i, i + 1, other.toString())
            // The last letter may hold unused bits; the bytes are then the same.
            if (Codes.decode(bad.substring(start)).contentEquals(Codes.decode(good.substring(start)))) continue
            assertNull("letter $i", Codes.open(bad))
        }
        assertEquals(Gifts.Outcome.BAD, redeem(good.dropLast(3)).outcome)
        assertEquals(Gifts.Outcome.BAD, redeem(Codes.PREFIX).outcome)
        // Signed with another key.
        val body = Codes.body(Pack(coins = 1_000_000), null, "")
        assertEquals(Gifts.Outcome.BAD, redeem(Codes.sign(body, ByteArray(32) { 9 })).outcome)
        assertEquals(0L, p().goldCoins); assertTrue(p().usedCodes.isEmpty())
        // Damaged signed codes don't use up the tries for short words.
        repeat(8) { assertEquals(Gifts.Outcome.BAD, redeem(good.dropLast(3)).outcome) }
        assertEquals(Gifts.Outcome.OK, redeem(good).outcome)
    }

    @Test fun pastingIsForgiving() {
        val c = code(Pack(coins = 5))
        for (text in listOf(
            "  $c \n", c.chunked(20).joinToString("\n"), c.chunked(7).joinToString(" "), "\u2066$c\u2069",
            "היי! יש לך מתנה ב-Spellcast 🎁\n\n$c\n\nOpen settings and paste it", "$c$c", "\u200F${c.chunked(30).joinToString("\u200B")}abc",
            c.removePrefix(Codes.PREFIX), "SPELL1:broken\n$c",
        )) assertEquals(text, 5L, Codes.open(text)?.pack?.coins)
        for (text in listOf("", " ", "hello", "שלום", "SPELL1:", "SPELL1:AAAA", "💎".repeat(50), "A".repeat(5000))) assertNull(Codes.open(text))
    }

    @Test fun expiry() = runBlocking {
        val end = 1_800_000_000_000L
        val c = code(Pack(coins = 5), expires = end)
        Remote.clock = { end + 60_000 }
        assertEquals(Gifts.Outcome.EXPIRED, redeem(c).outcome)
        assertEquals(0L, p().goldCoins)
        Remote.clock = { end }
        assertEquals(Gifts.Outcome.OK, redeem(c).outcome)
    }

    @Test fun onlyForOnePlayer() = runBlocking {
        val c = code(Pack(coins = 5), player = "  מרלין   Gandalf ")
        repo.saveIdentity("Harry", 0, 0)
        assertEquals(Gifts.Outcome.OTHER, redeem(c).outcome)
        assertFalse("the name itself isn't in the code", c.contains("Gandalf") || Codes.decode(c.removePrefix(Codes.PREFIX)).decodeToString().contains("Gandalf"))
        repo.saveIdentity("מרלין gandalf", 0, 0)
        assertEquals(Gifts.Outcome.OK, redeem(c).outcome)
        // A free name fits anyone.
        repo.saveIdentity("Harry", 0, 0)
        assertEquals(Gifts.Outcome.OK, redeem(code(Pack(coins = 5))).outcome)
    }

    @Test fun onceOnly() = runBlocking {
        val c = code(Pack(coins = 5))
        // Many at the same moment: one opens it.
        val results = withContext(Dispatchers.Default) { (1..12).map { async { redeem(c).outcome } }.awaitAll() }
        assertEquals(1, results.count { it == Gifts.Outcome.OK }); assertEquals(11, results.count { it == Gifts.Outcome.USED })
        assertEquals(5L, p().goldCoins)
        // The same gift made again is another code.
        assertEquals(Gifts.Outcome.OK, redeem(code(Pack(coins = 5))).outcome)
        // The save file knows it, on this phone and on another one.
        val file = repo.exportSave()
        repo.clearForTest()
        assertTrue(repo.importSave(file)); assertEquals(Gifts.Outcome.USED, redeem(c).outcome)
    }

    @Test fun anOlderFileOrAFreshStartDoesNotMakeACodeNew() = runBlocking {
        repo.saveIdentity("Harry", 0, 0)
        val before = repo.exportSave()
        val c = code(Pack(coins = 5))
        redeem(c)
        assertTrue(repo.importSave(before))
        assertEquals(0L, p().goldCoins); assertEquals(Gifts.Outcome.USED, redeem(c).outcome)
        repo.resetSave(); repo.migrate()
        assertEquals(Gifts.Outcome.USED, redeem(c).outcome)
        assertFalse(p().created)
    }

    @Test fun codesUsedBeforeThisVersionStayUsed() = runBlocking {
        val salt = "a0a1a2a3a4a5a6a7a8a9aaabacadaeaf"; val hash = Remote.giftHash(salt, "NEWYEAR")
        Remote.setForTest(RemoteConfig.parse("""{"gifts": [{"salt": "$salt", "hash": "$hash", "coins": 300}]}""")!!)
        context.getSharedPreferences("gift_codes", Context.MODE_PRIVATE).edit().putStringSet("used", setOf(hash.take(16))).commit()
        assertEquals("also before the update of the save ran", Gifts.Outcome.USED, redeem("NEWYEAR").outcome)
        repo.migrate()
        assertTrue(hash.take(16) in p().usedCodes); assertEquals(Gifts.Outcome.USED, redeem("NEWYEAR").outcome)
    }

    @Test fun ownedThingsAreSkippedAndTheRestIsGiven() = runBlocking {
        val skin = Skin.entries.first { it.unlock is GearUnlock.Coins }
        repo.writeRaw("gear_owned", skin.key)
        repo.recordBossFight(Boss.campaign[0], won = true, stars = 1)
        val r = redeem(code(Pack(coins = 40, items = setOf(skin.key, "e1"), opened = setOf(Opened.boss(Boss.campaign[1]), Opened.spell(Spell.FIREBALL), Opened.chapter(Chapter.entries[3])))))
        assertEquals(
            listOf(Reward.Coins(40) to false, Reward.Item(skin) to true, Reward.Effect(com.spellcast.duel.game.ColorEffect.RAINBOW) to false, Reward.SpellOpen(Spell.FIREBALL) to true, Reward.World(Chapter.entries[3]) to false, Reward.BossOpen(Boss.campaign[1]) to true),
            r.given.map { it.reward to it.had },
        )
        assertEquals(40L, p().goldCoins); assertTrue(p().chapterUnlocked(Chapter.entries[3]))
    }

    @Test fun giftedUpgradesAreNotTurnedIntoPoints() = runBlocking {
        repo.setStats(magicPoints = 1_000)
        repeat(2) { repo.buyUpgrade(Spell.FIREBALL) }
        val spent = SpellUpgrades.spent(2)
        redeem(code(Pack(upgrades = mapOf(Spell.FIREBALL to 30, Spell.SHIELD to 4))))
        assertEquals(32, p().upgradeLevel(Spell.FIREBALL))
        assertTrue(repo.resetUpgrades(100))
        assertEquals(1_000L, p().magicPoints); assertEquals(30, p().upgradeLevel(Spell.FIREBALL)); assertEquals(4, p().upgradeLevel(Spell.SHIELD))
        assertTrue(spent > 0)
        // Only gifts are left: there is nothing to reset, tomorrow either.
        assertFalse(p().canResetUpgrades(101)); assertFalse(repo.resetUpgrades(101)); assertEquals(1_000L, p().magicPoints)
    }

    @Test fun somethingThisVersionDoesNotHave() = runBlocking {
        fun signed(body: ByteArray): String = Codes.PREFIX + Codes.encode(PackBytes.Out().apply { int(body.size); bytes(body); bytes(Signer.sign(seed, "spellcast code 1".encodeToByteArray() + body)) }.done())
        val plain = Codes.bytes(Codes.body(Pack(coins = 5), null, ""))
        val newKind = plain + byteArrayOf(99, 1, 0)
        val newItem = plain + byteArrayOf(10, 3, 0, 0xFF.toByte(), 0x0F)
        val newFormat = plain.copyOf().also { it[0] = 2 }
        for (b in listOf(newKind, newItem, newFormat)) {
            assertEquals(Gifts.Outcome.NEWER, redeem(signed(b)).outcome)
            assertEquals(0L, p().goldCoins); assertTrue("it can be used after the update", p().usedCodes.isEmpty())
        }
        assertEquals(Gifts.Outcome.OK, redeem(signed(plain)).outcome)
    }

    @Test fun shortWordsWithAWholeGift() = runBlocking {
        val salt = "00112233445566778899aabbccddeeff"
        fun item(code: String, pack: Pack, player: String = "", more: String = "") =
            """{"salt": "$salt", "hash": "${Remote.giftHash(salt, code)}", "pack": "${Codes.encode(Codes.bytes(Codes.body(pack, null, player)))}"$more}"""
        val json = """{"gifts": [${item("WIZARD2026", all.copy(coins = 9_000_000_000))}, ${item("MERLIN", Pack(coins = 1), "Merlin")}, ${item("GONE", Pack(coins = 1), more = """, "expires": "2020-01-01"""")},
            {"salt": "$salt", "hash": "${Remote.giftHash(salt, "BROKEN")}", "pack": "??"}]}"""
        assertEquals("nothing was ever read", Gifts.Outcome.OFFLINE, redeem("WIZARD2026").outcome)
        Remote.setForTest(RemoteConfig.parse(json)!!)
        assertEquals("the broken one is left out", 3, Remote.now.gifts.size)
        assertEquals(Gifts.Outcome.OTHER, redeem("merlin").outcome)
        assertEquals(Gifts.Outcome.EXPIRED, redeem("gone").outcome)
        val r = redeem("המתנה שלך: wizard-2026 !")
        assertEquals(Gifts.Outcome.OK, r.outcome); assertEquals(all.message, r.pack!!.message)
        assertEquals(9_000_000_000, p().goldCoins)
        assertEquals(Gifts.Outcome.USED, redeem("Wizard 2026").outcome)
        // The editor of the shared file keeps the whole gift.
        val kept = RemoteConfig.parse(com.spellcast.duel.ui.ConfigDraft.from(json).toJson())!!
        assertEquals(all.copy(coins = 9_000_000_000), kept.gifts.first().body!!.pack)
    }

    /**
     * The app may be closed at any moment. While gifts are redeemed, the save file is copied again and
     * again, and every copy is opened as the next start would: it holds each gift whole or not at all.
     */
    @Test fun closingTheAppInTheMiddle() = runBlocking {
        val dir = File(context.cacheDir, "moments").apply { mkdirs() }
        val live = File(dir, "live.preferences_pb")
        val own = CoroutineScope(Dispatchers.IO + Job())
        val repo = ProfileRepository(context, PreferenceDataStoreFactory.create(scope = own) { live })
        repo.addCoins(0)
        assertTrue(live.exists())
        val copies = ArrayList<File>()
        var going = true
        val camera = launch(Dispatchers.IO) {
            while (going && copies.size < 400) {
                val f = File(dir, "m${copies.size}.preferences_pb")
                runCatching { live.copyTo(f, overwrite = true) }.onSuccess { copies.add(f) }
                delay(1)
            }
        }
        val n = 25
        repeat(n) { Gifts.redeem(repo, code(Pack(coins = 10, points = 3, items = setOf("e1"), opened = setOf(Opened.spell(Spell.METEOR))))) }
        going = false
        camera.join()
        val states = HashSet<Int>()
        for (f in copies) {
            val scope = CoroutineScope(Dispatchers.IO + Job())
            val v = PreferenceDataStoreFactory.create(scope = scope) { f }.data.first().asMap().mapKeys { it.key.name }
            scope.cancel()
            val used = (v["codes_used"] as? String).orEmpty().split(',').count { it.isNotBlank() }
            assertEquals(used * 10L, (v["gold_coins"] as? Long) ?: 0L)
            assertEquals(used * 3L, (v["magic_points"] as? Long) ?: 0L)
            if (used > 0) { assertEquals("e1", v["gear_owned"]); assertEquals("s${Spell.METEOR.id}", v["opened"]) }
            states += used
        }
        assertTrue("copies in between: $states", states.size > 5)
        assertEquals(n * 10L, repo.savedProfile.first().goldCoins)
        // Stopped half way (the screen closed, the coroutine cancelled): all or nothing, and it can still be redeemed once.
        val c = code(Pack(coins = 1_000, points = 1_000))
        val job = launch(Dispatchers.Default) { Gifts.redeem(repo, c) }
        delay(2); job.cancel(); job.join()
        val after = repo.savedProfile.first()
        assertEquals(after.goldCoins - n * 10L, after.magicPoints - n * 3L)
        Gifts.redeem(repo, c)
        assertEquals(n * 10L + 1_000, repo.savedProfile.first().goldCoins)
        own.cancel()
        dir.deleteRecursively()
        Unit
    }

    /** The published key and the text of a known code, so codes made today keep opening in every later version. */
    @Test fun theFormatStaysTheSame() {
        assertEquals(32, realKey.size)
        val fixed = Codes.Body(byteArrayOf(1, 2, 3, 4, 5, 6), 1_800_000_000_000, null, Pack(coins = 1_000, points = 20, addLevels = 2, items = setOf("h3", "k2", "p5", "p5v1", "e1"), colors = setOf("robe8"), opened = setOf(Opened.HARD, Opened.chapter(Chapter.entries[1]), Opened.spell(Spell.METEOR), Opened.title(Titles.RUSH)), upgrades = mapOf(Spell.FIREBALL to 3), message = "שלום"))
        val text = Codes.sign(fixed, seed)
        // The browser opens the same one (web/test/check.js).
        val file = File("../web/test/code.json")
        if (System.getenv("REGEN") != null) file.writeText(org.json.JSONObject().put("key", Gate.toHex(Codes.key)).put("code", text).toString() + "\n")
        val known = org.json.JSONObject(file.readText())
        assertEquals(known.getString("key"), Gate.toHex(Codes.key))
        assertEquals(known.getString("code"), text)
        val back = Codes.open(text)!!
        assertEquals(fixed.pack, back.pack); assertNotNull(back.id)
        assertEquals(Long.MAX_VALUE, Amounts.add(back.expires, Long.MAX_VALUE))
    }

}
