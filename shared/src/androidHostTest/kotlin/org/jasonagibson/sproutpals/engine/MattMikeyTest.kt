package org.jasonagibson.sproutpals.engine

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Matt lets Mikey join the garden; Mikey finds extra harvests but his decorations slip; together they trample. */
class MattMikeyTest {
    private val hour = 60 * 60_000L
    private val min = 60_000L
    private val t0 = 1_800_000_000_000L
    private fun pal(sp: Species) = PetState(species = sp, bornAt = 0, lastTick = t0, hatchedAt = t0, stage = Stage.ADULT)
    private fun save(sp: Species, vararg owned: String) = Save(pet = pal(sp), unlocked = owned.toList())
    private val radish = Garden.crop("radish")!!

    /** A bed with one radish grown 40 wet minutes at [t0]. */
    private fun bed(s: Save): Save {
        var b = Garden.water(Garden.plant(s, 0, "radish", t0), 0, t0)
        b = b.copy(plots = Garden.plots(b).toMutableList().also { it[0] = it[0].copy(grown = 40) })
        return b
    }

    // ----- Matt lets Mikey join -----

    @Test fun `with Matt out, Mikey joins now and then and stays for his hours`() {
        val rng = Random(5)
        var joins = 0
        repeat(2000) {
            val (s, news) = Abilities.hostStep(save(Species.MATT), t0 + hour, rng)
            if (news != null) {
                joins++
                assertEquals("MIKEY JOINED\nMATT'S GARDEN!", news)
                assertEquals(t0 + hour + Abilities.MIKEY_STAY_HOURS * hour, s.mikeyUntil)
            }
        }
        assertTrue("joined $joins of 2000", joins in 430..570)   // 25%
        val joined = save(Species.MATT).copy(mikeyUntil = t0 + 4 * hour)
        assertTrue(Abilities.mikeyJoined(joined, t0 + 3 * hour))
        assertFalse(Abilities.mikeyJoined(joined, t0 + 4 * hour))
        val (home, bye) = Abilities.hostStep(joined, t0 + 4 * hour, Random(1))
        assertEquals(0L, home.mikeyUntil)
        assertEquals("MIKEY WENT HOME.\nSEE YOU SOON!", bye)
    }

    @Test fun `without Matt in the garden nobody joins, and a stale join is cleared`() {
        val rng = Random(6)
        for (s in listOf(save(Species.KONA), save(Species.MIKEY), Save(pet = pal(Species.MATT).copy(hatchedAt = null)),
            save(Species.MATT).copy(awayUntil = t0 + 100 * hour), Save(pet = pal(Species.MATT).copy(ended = EndReason.NATURAL)))) {
            repeat(500) { assertNull(Abilities.hostStep(s, t0 + hour, rng).second) }
            val stale = s.copy(mikeyUntil = t0 + 9 * hour)
            assertFalse(Abilities.mikeyJoined(stale, t0 + hour))
            assertEquals(0L, Abilities.hostStep(stale, t0 + hour, rng).first.mikeyUntil)
        }
    }

    @Test fun `one Mikey in the garden, however he got there`() {
        val matt = save(Species.MATT).copy(mikeyUntil = t0 + 4 * hour)
        assertEquals(setOf(Species.MATT, Species.MIKEY), Abilities.inGarden(matt, t0 + hour, setOf(Species.MIKEY)))   // joined and visiting: once
        assertEquals(setOf(Species.MIKEY), Abilities.inGarden(save(Species.MIKEY), t0 + hour, setOf(Species.MIKEY)))  // own pal and visiting: once
        assertEquals(setOf(Species.MATT), Abilities.inGarden(save(Species.MATT), t0 + hour))
    }

    // ----- Mikey's own rules -----

    @Test fun `Mikey now and then finds an extra harvest, joined or not`() {
        val joined = save(Species.MATT).copy(mikeyUntil = t0 + 4 * hour)
        val who = Abilities.inGarden(joined, t0 + hour)
        val (extra, got) = Garden.maybeExtraHarvest(joined, radish, t0 + hour, roll = 0, who)
        assertTrue(got)
        assertEquals(radish.points, extra.points - joined.points)
        assertEquals(listOf("radish"), extra.pantry)
        assertFalse(Garden.maybeExtraHarvest(joined, radish, t0 + hour, Abilities.EXTRA_HARVEST_PERCENT, who).second)
        // Matt alone, or anyone else: never
        assertFalse(Garden.maybeExtraHarvest(joined, radish, t0, 0, setOf(Species.MATT)).second)
        assertTrue(Garden.maybeExtraHarvest(save(Species.MIKEY), radish, t0, 0, Abilities.inGarden(save(Species.MIKEY), t0)).second)
        val hits = (0 until 100).count { Garden.maybeExtraHarvest(joined, radish, t0, it, who).second }
        assertEquals(Abilities.EXTRA_HARVEST_PERCENT, hits)
    }

    @Test fun `Mikey's decorations sometimes fail, and only the ones really out`() {
        val s = save(Species.MIKEY, "gnome", "flower_pots", "rain_barrel")
        val rng = Random(9)
        val who = Abilities.inGarden(s, t0)
        val slips = (1..2000).flatMap { Abilities.slipped(s, who, Abilities.HARVEST_DECOR, rng) }
        assertTrue("slipped ${slips.size} of 4000", slips.size in 900..1100)    // 25% each
        assertTrue(slips.toSet() == setOf("gnome", "flower_pots"))
        assertTrue((1..200).all { Abilities.slipped(save(Species.KONA, "gnome"), setOf(Species.KONA), Abilities.HARVEST_DECOR, rng).isEmpty() })
        assertTrue((1..200).all { Abilities.slipped(save(Species.MIKEY), who, Abilities.HARVEST_DECOR, rng).isEmpty() })   // none owned
        // a slipped decoration really loses its bonus
        val owned = s.copy(flowers = 4)
        assertEquals(radish.points + 3 + 1, Garden.harvestPoints(owned, radish))    // flowers 4 + 2 pots = 3 stars, gnome 1
        assertEquals(radish.points + 3, Garden.harvestPoints(owned, radish, skip = setOf("gnome")))
        assertEquals(radish.points, Garden.harvestPoints(owned.copy(flowers = 0), radish, skip = setOf("gnome", "flower_pots")))
        assertEquals(Garden.WET_MINUTES + 60, Garden.wetMinutes(s))
        assertEquals(Garden.WET_MINUTES, Garden.wetMinutes(s, skip = setOf("rain_barrel")))
    }

    @Test fun `Mikey as the pal makes the wishing well work less often`() {
        fun wishes(sp: Species): Int {
            val rng = Random(11)
            val s = save(sp, "well")
            return (1..5000).count { Visitors.hour(s, t0 + hour, false, rng).first.points > 0 }
        }
        val kona = wishes(Species.KONA)       // 4%
        val mikey = wishes(Species.MIKEY)     // 4% x 75%
        assertTrue("kona $kona", kona in 150..250)
        assertTrue("mikey $mikey", mikey in 110..190)
    }

    // ----- trampling -----

    private fun trampled(s: Save, guests: Set<Species> = emptySet(), trials: Int = 600): Int {
        val rng = Random(21)
        return (1..trials).count {
            val (after, news) = Visitors.hour(bed(s), t0 + hour, false, rng, guests)
            val hit = news.any { it.contains("TRAMPLED") }
            // never destroyed, never below nothing
            val plot = Garden.plots(after)[0]
            assertEquals("radish", plot.crop)
            assertTrue(plot.grown >= 0)
            // the radish was ripe; a trampled one is set back by the trample's minutes, an untouched one stays ripe
            assertEquals(if (hit) radish.growMinutes - Abilities.TRAMPLE_MINUTES else radish.growMinutes, Garden.grownAt(plot, t0 + hour))
            hit
        }
    }

    @Test fun `Matt and Mikey together sometimes trample the plants`() {
        val both = save(Species.MATT).copy(mikeyUntil = t0 + 100 * hour)
        val n = trampled(both)
        assertTrue("trampled $n of 600", n in 15..60)     // 6% an hour
        // a friend's Mikey visiting Matt's garden counts as well
        assertTrue(trampled(save(Species.MATT), setOf(Species.MIKEY)) > 0)
        assertTrue(trampled(save(Species.MIKEY), setOf(Species.MATT)) > 0)
    }

    @Test fun `with only one of them in the garden nothing is trampled`() {
        assertEquals(0, trampled(save(Species.MIKEY), trials = 1500))
        assertEquals(0, trampled(save(Species.MATT).copy(awayUntil = t0 + 100 * hour), trials = 1500))     // Matt is away, Mikey not let in
        assertEquals(0, trampled(save(Species.KONA), setOf(Species.MATT), trials = 1500))
        assertEquals(0, trampled(Save(pet = pal(Species.MATT).copy(hatchedAt = null)), trials = 1500))   // still an egg
        assertFalse(Abilities.tramples(setOf(Species.MATT)))
        assertFalse(Abilities.tramples(setOf(Species.MIKEY, Species.KONA)))
    }

    @Test fun `no trampling at night`() {
        val both = save(Species.MATT).copy(mikeyUntil = t0 + 100 * hour)
        val rng = Random(2)
        assertTrue((1..800).none { Visitors.hour(bed(both), t0 + hour, true, rng).second.any { n -> n.contains("TRAMPLED") } })
    }

    @Test fun `a trampled ripe crop is only set back and grows again`() {
        var s = Garden.water(Garden.plant(save(Species.MATT), 0, "radish", t0), 0, t0)
        val ripe = t0 + 60 * min
        assertEquals(PlotState.RIPE, Garden.state(Garden.plots(s)[0], ripe))
        val (after, crop) = Garden.trample(s, ripe, Abilities.TRAMPLE_MINUTES)!!
        assertEquals("radish", crop.id)
        assertEquals(PlotState.GROWING, Garden.state(Garden.plots(after)[0], ripe))
        assertEquals(Abilities.TRAMPLE_MINUTES, Garden.minutesLeft(Garden.plots(after)[0], ripe))
        assertEquals(PlotState.RIPE, Garden.state(Garden.plots(after)[0], ripe + Abilities.TRAMPLE_MINUTES * min))
        assertNotNull(Garden.harvest(after, 0, ripe + Abilities.TRAMPLE_MINUTES * min))
        // a freshly planted seed has nothing to trample
        s = Garden.plant(save(Species.MATT), 1, "radish", t0)
        assertNull(Garden.trample(s, t0, 30))
    }

    // ----- saving -----

    @Test fun `the join survives saving and loading, and an old save loads without it`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val s = save(Species.MATT).copy(mikeyUntil = t0 + 3 * hour)
        val back = json.decodeFromString(Save.serializer(), json.encodeToString(Save.serializer(), s))
        assertEquals(s, back)
        assertTrue(Abilities.mikeyJoined(back, t0 + hour))
        val old = json.encodeToString(Save.serializer(), save(Species.MATT)).replace(Regex("\"mikeyUntil\":\\d+,?"), "")
        assertEquals(0L, json.decodeFromString(Save.serializer(), old).mikeyUntil)
    }

    @Test fun `over two days with Matt, Mikey comes and goes through the hourly garden step`() {
        var s = save(Species.MATT).copy(visitorsAt = t0)
        val rng = Random(31)
        val news = mutableListOf<String>()
        for (h in 1..48) { val (n, said) = Visitors.hour(s, t0 + h * hour, false, rng); s = n; news += said }
        assertTrue(news.any { it.startsWith("MIKEY JOINED") })
        assertTrue(news.any { it.startsWith("MIKEY WENT HOME") })
    }
}
