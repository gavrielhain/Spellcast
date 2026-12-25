package com.spellcast.duel.data

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.spellcast.duel.game.Spell
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/**
 * Progress moves between the app and the website as a file. Two real files are kept in web/test:
 * one written by the app (web/test/check.js loads it into the website and compares) and one
 * written by the website (loaded into the app here).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class CrossSaveTest {
    private val repo = ProfileRepository(ApplicationProvider.getApplicationContext<Application>())
    private val fromApp = File("../web/test/android-save.json")
    private val fromWeb = File("../web/test/web-save.json")

    /** A wizard with something of every kind in the save. */
    private suspend fun play() {
        repo.clearForTest()
        repo.saveIdentity("מרלין Gandalf ✨", 2, 3)
        repo.setStats(xp = 12_345, magicPoints = 678, goldCoins = 1_234_567, upgrades = mapOf(Spell.FIREBALL to 3))
        repo.setMusicVolume(0.35f); repo.setSfxVolume(1f); repo.setVoiceVolume(0f)
        repo.setHaptics(false); repo.setFairPlay(true)
        repo.setPrecision(com.spellcast.duel.recognition.Precision.entries.last())
        repo.addCustomShape(Spell.FIREBALL, (0..20).map { com.spellcast.duel.recognition.Pt(it * 0.1f, 1f / (it + 3)) })
        repo.recordSurvival("מרלין \"הגדול\"\n", 98_765, 21)
        repo.recordBossFight(com.spellcast.duel.game.Boss.entries.first(), won = true, stars = 3)
        repo.saveLoadout(1, Spell.entries.take(7), "ערכה/2")
        repo.migrate()
    }

    @Test fun theAppReadsItsOwnFile() = runBlocking {
        play()
        val mine = repo.savedProfile.first()
        val file = repo.exportSave()
        if (System.getenv("REGEN") != null) fromApp.writeText(file)
        repo.clearForTest()
        assertTrue(repo.importSave(file))
        assertEquals(mine, repo.savedProfile.first())
        assertEquals("nothing changes on the way", SaveDump.read(file), SaveDump.read(repo.exportSave()))
    }

    @Test fun theAppReadsAFileFromTheWebsite() = runBlocking {
        repo.clearForTest()
        val web = fromWeb.readText()
        assertTrue(repo.peek(web) is ProfileRepository.SaveFile.Good)
        assertTrue(repo.importSave(web))
        val p = repo.savedProfile.first()
        assertEquals("מרלין Gandalf ✨", p.name)
        assertEquals(1_234_567, p.goldCoins)
        // The website loaded the app's file and wrote this one: every value is the same.
        assertEquals(SaveDump.read(fromApp.readText()), SaveDump.read(repo.exportSave()))
    }

    /** A file from save version 5 (balances were small numbers) becomes today's file. */
    @Test fun anOlderFileStillLoads() = runBlocking {
        repo.clearForTest()
        assertTrue(repo.importSave(File("../web/test/older-save.json").readText()))
        assertEquals(1_234_567, repo.savedProfile.first().goldCoins)
        assertEquals(SaveDump.read(fromApp.readText()), SaveDump.read(repo.exportSave()))
    }

    @Test fun aBadFileChangesNothing() = runBlocking {
        play()
        val before = repo.exportSave()
        val good = SaveDump.read(before)!!
        assertEquals(ProfileRepository.SaveFile.Bad, repo.peek("not a save"))
        assertEquals(ProfileRepository.SaveFile.Bad, repo.peek("{\"v\":1,\"d\":{}}"))
        assertEquals(ProfileRepository.SaveFile.Newer, repo.peek(SaveDump.write(good + ("save_version" to 999))))
        // A value of the wrong kind.
        val wrong = SaveDump.write(good + ("xp" to "lots"))
        assertEquals(ProfileRepository.SaveFile.Bad, repo.peek(wrong))
        assertEquals(false, repo.importSave(wrong))
        assertEquals(SaveDump.read(before), SaveDump.read(repo.exportSave()))
    }
}
