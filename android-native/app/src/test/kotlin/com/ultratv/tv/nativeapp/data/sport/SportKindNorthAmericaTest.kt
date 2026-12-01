package com.ultratv.tv.nativeapp.data.sport

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Onglets hockey / football américain / baseball et titres « A at B », « A @ B ». */
class SportKindNorthAmericaTest {
    @Test fun nouvellesDisciplines() {
        assertEquals(SportKind.HOCKEY, SportKind.of("NHL : Bruins at Maple Leafs"))
        assertEquals(SportKind.HOCKEY, SportKind.of("Hockey sur glace : Canadiens - Bruins"))
        assertEquals(SportKind.AMERICAN_FOOTBALL, SportKind.of("NFL : Chiefs at Rams"))
        assertEquals(SportKind.AMERICAN_FOOTBALL, SportKind.of("Football américain : Super Bowl"))
        assertEquals(SportKind.AMERICAN_FOOTBALL, SportKind.of("American Football : Bills vs Ravens"))
        assertEquals(SportKind.AMERICAN_FOOTBALL, SportKind.of("NCAA Football : Alabama at Georgia"))
        assertEquals(SportKind.AMERICAN_FOOTBALL, SportKind.of("NFL Football"))
        assertEquals(SportKind.BASEBALL, SportKind.of("MLB : Yankees at Red Sox"))
        assertEquals(SportKind.BASEBALL, SportKind.of("Baseball : Dodgers - Padres"))
    }

    @Test fun footballEuropeen_resteLeFootball() {
        assertEquals(SportKind.FOOTBALL, SportKind.of("Football : PSG - OM"))
        assertEquals(SportKind.FOOTBALL, SportKind.of("Football"))
        assertEquals(SportKind.FOOTBALL, SportKind.of("Premier League : Arsenal - Chelsea"))
        assertEquals(SportKind.BASKET, SportKind.of("NBA : Celtics - Lakers"))
        assertEquals(SportKind.RUGBY, SportKind.of("Top 14 : Toulouse - Racing"))
    }

    @Test fun ordreDesOnglets_etSkiToujoursAutreSport() {
        val order = SportKind.entries
        assertTrue(order.indexOf(SportKind.FOOTBALL) < order.indexOf(SportKind.BASKET))
        assertTrue(order.indexOf(SportKind.BASKET) < order.indexOf(SportKind.AMERICAN_FOOTBALL))
        assertNull(SportKind.ofProgramme("Ski alpin : Coupe du monde", "football"))
        assertEquals(SportKind.HOCKEY, SportKind.ofProgramme("Hockey : Canadiens - Bruins", null))
    }

    @Test fun cataloguLigues() {
        assertEquals(SportKind.AMERICAN_FOOTBALL, LeagueCatalog.of("nfl")!!.kind)
        assertEquals(SportKind.HOCKEY, LeagueCatalog.of("nhl")!!.kind)
        assertEquals(SportKind.BASEBALL, LeagueCatalog.of("mlb")!!.kind)
    }

    @Test fun at_visiteurPuisHote() {
        val a = matchLineOf("Boston Bruins at Toronto Maple Leafs")
        assertEquals("Toronto Maple Leafs", a.home); assertEquals("Boston Bruins", a.away)
        val b = matchLineOf("Bruins @ Leafs")
        assertEquals("Leafs", b.home); assertEquals("Bruins", b.away)
        val c = matchLineOf("NHL : Boston Bruins at Toronto Maple Leafs")
        assertEquals("NHL", c.competition); assertEquals("Toronto Maple Leafs", c.home); assertEquals("Boston Bruins", c.away)
        val d = matchLineOf("NHL | BOS AT TOR")
        assertEquals("TOR", d.home); assertEquals("BOS", d.away)
        val e = matchLineOf("Cowboys at 49ers")
        assertEquals("49ers", e.home)
    }

    @Test fun at_fauxPositifs_restentSansEquipes() {
        assertNull(matchLineOf("Live at the Olympics").home)
        assertNull(matchLineOf("Live at Wembley").home)
        assertNull(matchLineOf("Highlights at Roland Garros").home)
        assertNull(matchLineOf("Football at 8pm").home)
        assertNull(matchLineOf("Boxing at Madison Square Garden").home)
        assertNull(matchLineOf("Tennis at Wimbledon").home)
        assertNull(matchLineOf("Super Bowl LX at Levi's Stadium").home)
        assertNull(matchLineOf("Football at 20:00").home)
        assertNull(matchLineOf("Match of the day at home with the whole family and friends tonight").home)
        assertNull(matchLineOf("Rugby at the Stade").home)
        assertNull(matchLineOf("Magazine du sport").home)
    }

    @Test fun separateursExistants_inchanges() {
        assertEquals("Club Nord" to "Club Sud", matchLineOf("Club Nord - Club Sud").let { it.home to it.away })
        assertEquals("Lakers" to "Celtics", matchLineOf("Lakers vs Celtics").let { it.home to it.away })
        // « at » à côté d'un autre séparateur : le séparateur habituel gagne.
        assertEquals("Club Nord at Home" to "Club Sud", matchLineOf("Club Nord at Home - Club Sud").let { it.home to it.away })
    }

    @Test fun rapprochementGuide_ordreInverse() {
        val at = SportMatching.parse("NBA : Boston Celtics at Miami Heat")
        val vs = SportMatching.parse("NBA : Miami Heat vs Boston Celtics")
        assertTrue(at.isMatch)
        assertEquals(vs.key, at.key)
        assertEquals(SportMatching.parse("Bruins @ Leafs").key, SportMatching.parse("Leafs - Bruins").key)
        assertFalse(SportMatching.parse("Live at the Olympics").isMatch)
        assertFalse(SportMatching.parse("Live at Wembley").isMatch)
        val m = LeagueMatch("es-nba-1", 1_000_000L, null, "Miami Heat", "Boston Celtics", null, null, null, null, MatchState.PRE, null, null)
        val canon = LeagueChannels.sameTeams(at.key, SportMatching.canonTeam("Miami Heat"), SportMatching.canonTeam("Boston Celtics"))
        assertTrue(canon && m.home != null)
    }
}
