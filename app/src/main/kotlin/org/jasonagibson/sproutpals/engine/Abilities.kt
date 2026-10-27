package org.jasonagibson.sproutpals.engine

import kotlin.random.Random

/**
 * Each character's own ability (Jason, 10-23):
 *  Kona   - hugs and sings; her hearts drop more slowly
 *  Jun    - watering lasts an hour longer; half of all bad effects miss him
 *  Rusty, Kara - the dogs chase off half the creatures' mischief
 *  Jason  - troubleshoots every bad effect away, but is too busy to visit other gardens
 *  Karta  - two friends always hang out in his garden (pictures only, not real friends)
 *  Nathan - perfectly balanced: no extra perks or catches; Karta or Jun sometimes drop by, and
 *           while they're over he gets their good abilities (never their downsides)
 *  Matt   - Mikey can join his garden as a helper for a few hours at a time, even though he isn't
 *           the pal; but when both are in a garden they sometimes trample the plants
 *  Mikey  - experienced: now and then a harvest gives an extra crop; but the garden decorations
 *           sometimes don't do their job for him. (Joined or not, his rules are the same.)
 *  DJ, Maui - the cats now and then bring a creature home for 4 hours: all of its perks,
 *             none of its catches, and it isn't owned or collected
 */
object Abilities {
    /** Hours a cat's guest creature stays, and the hourly chance (in 100) that one turns up. */
    const val GUEST_HOURS = 4
    const val GUEST_CHANCE = 8

    fun bringsGuests(s: Species) = s == Species.DJ || s == Species.MAUI

    /** Matt's garden: each hour without Mikey he joins with this chance (in 100), and stays this many hours. */
    const val MIKEY_JOIN_PERCENT = 25
    const val MIKEY_STAY_HOURS = 4
    /** Matt and Mikey together: hourly chance (in 100) they trample a plant, and the growth it loses. */
    const val TRAMPLE_PERCENT = 6
    const val TRAMPLE_MINUTES = 30
    /** Mikey: chance (in 100) of an extra harvest, and that one decoration bonus fails this time. */
    const val EXTRA_HARVEST_PERCENT = 15
    const val DECOR_MISS_PERCENT = 25

    /** Decorations that change a harvest's stars, and the one that changes a watering. */
    val HARVEST_DECOR = listOf("flower_pots", "gnome")
    val WATER_DECOR = listOf("rain_barrel")

    /** Is Matt out in the garden, able to let Mikey in? (hatched, alive, not visiting someone) */
    private fun hosting(save: Save, now: Long) =
        save.pet.species == Species.MATT && save.pet.hatchedAt != null && save.pet.ended == null && now >= save.awayUntil

    /** Is Mikey helping in Matt's garden right now? */
    fun mikeyJoined(save: Save, now: Long) = hosting(save, now) && save.mikeyUntil > now

    /**
     * Who is working in this garden at [now]: the pal, Mikey if Matt let him in, and any friends'
     * pals visiting ([guests]). A set, so a Mikey who is both joined and visiting counts once.
     */
    fun inGarden(save: Save, now: Long, guests: Set<Species> = emptySet()): Set<Species> {
        val pal = if (save.pet.hatchedAt != null && save.pet.ended == null && now >= save.awayUntil) setOf(save.pet.species) else emptySet()
        return pal + guests + (if (mikeyJoined(save, now)) setOf(Species.MIKEY) else emptySet())
    }

    /** Matt and Mikey in one garden at once. */
    fun tramples(who: Set<Species>) = Species.MATT in who && Species.MIKEY in who

    /** Mikey is there: a harvest may give an extra crop. */
    fun extraHarvest(who: Set<Species>) = Species.MIKEY in who

    /** Which of [ids] (decorations really out in the garden) don't work this time because of Mikey. */
    fun slipped(save: Save, who: Set<Species>, ids: List<String>, rng: Random): Set<String> =
        if (Species.MIKEY !in who) emptySet()
        else ids.filter { Shop.showing(save, it) && rng.nextInt(100) < DECOR_MISS_PERCENT }.toSet()

    /**
     * Matt's hourly step at time [at]: Mikey drops in, or goes home after his stay. Returns the new
     * save and a line of news (null = nothing happened). Without Matt the join state is cleared quietly.
     */
    fun hostStep(save: Save, at: Long, rng: Random): Pair<Save, String?> = when {
        !hosting(save, at) -> (if (save.mikeyUntil != 0L) save.copy(mikeyUntil = 0) else save) to null
        save.mikeyUntil != 0L && save.mikeyUntil <= at -> save.copy(mikeyUntil = 0) to "MIKEY WENT HOME.\nSEE YOU SOON!"
        save.mikeyUntil == 0L && rng.nextInt(100) < MIKEY_JOIN_PERCENT ->
            save.copy(mikeyUntil = at + MIKEY_STAY_HOURS * 3_600_000L) to "MIKEY JOINED\nMATT'S GARDEN!"
        else -> save to null
    }

    /**
     * Whose good abilities apply right now: the pal's own, and for Nathan also those of
     * whoever has dropped by this hour.
     */
    fun active(s: Species, hour: Long): Set<Species> = if (s == Species.NATHAN) setOf(s) + company(s, hour) else setOf(s)
    /** One line for the Status screen. */
    fun describe(s: Species): String? = when (s) {
        Species.KONA -> "HUGS & SINGS:\nHEARTS DROP SLOWER"
        Species.JUN -> "GREEN THUMB:\nWATER LASTS +1H,\nSHRUGS OFF HALF\nOF BAD LUCK"
        Species.RUSTY, Species.KARA -> "GOOD DOG:\nCHASES OFF HALF\nTHE MISCHIEF"
        Species.JASON -> "TROUBLESHOOTER:\nNO BAD EFFECTS -\nBUT TOO BUSY\nTO VISIT"
        Species.KARTA -> "SOCIAL BUTTERFLY:\nTWO FRIENDS\nHANG OUT"
        Species.NATHAN -> "BALANCED:\nBORROWS FRIENDS'\nGOOD SIDES"
        Species.MATT -> "GOOD HOST:\nMIKEY CAN JOIN\nYOUR GARDEN BUT\nTHEY TRAMPLE IT"
        Species.MIKEY -> "EXPERIENCED:\nEXTRA HARVESTS,\nBUT DECOR BONUS\nSOMETIMES FAILS"
        Species.DJ, Species.MAUI -> "CAT'S GIFT:\nBRINGS A CREATURE\nHOME SOMETIMES"
    }

    /** Kona's hearts last half as long again. */
    fun happyEvery(s: Species, base: Int) = if (s == Species.KONA) base * 3 / 2 else base

    /** Jun's watering bonus, in minutes (Nathan gets it while Jun is over). */
    fun extraWater(s: Species, hour: Long = 0) = if (Species.JUN in active(s, hour)) 60 else 0

    fun canVisit(s: Species) = s != Species.JASON

    /**
     * A bad effect is about to happen to the pal or the garden. Returns how it was stopped
     * (null = it happens). [fromCreature] = caused by a garden creature (the dogs can chase those).
     */
    fun blocks(s: Species, fromCreature: Boolean, rng: Random, hour: Long = 0): String? {
        val who = active(s, hour)
        return when {
            Species.JASON in who -> "JASON TROUBLESHOT IT!"
            Species.JUN in who && rng.nextBoolean() -> if (s == Species.JUN) "JUN SHRUGGED IT OFF" else "JUN HELPED SHRUG IT OFF"
            fromCreature && (s == Species.RUSTY || s == Species.KARA) && rng.nextBoolean() -> "${s.title.uppercase()} CHASED IT OFF!"
            else -> null
        }
    }

    /**
     * Picture-only company in the pal's garden this hour: Karta's two friends, or Karta / Jun
     * dropping by Nathan's now and then. Changes with the hour so it feels lively.
     */
    fun company(pal: Species, hour: Long): List<Species> {
        val others = Species.entries.filter { !it.rare && it != pal }
        return when (pal) {
            Species.KARTA -> {
                val a = others[(hour % others.size).toInt()]
                val b = others[((hour / 3 + 2) % others.size).toInt()].takeIf { it != a } ?: others[((hour + 1) % others.size).toInt()]
                listOf(a, b)
            }
            Species.NATHAN -> if (hour % 3 == 0L) listOf(if (hour % 2 == 0L) Species.KARTA else Species.JUN) else emptyList()
            else -> emptyList()
        }
    }
}
