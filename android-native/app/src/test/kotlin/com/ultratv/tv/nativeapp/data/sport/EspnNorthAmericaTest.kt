package com.ultratv.tv.nativeapp.data.sport

import com.ultratv.tv.nativeapp.data.extmeta.ExtMetaApi
import com.ultratv.tv.nativeapp.data.extmeta.ExtResponse
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class NaEspn(val answer: (String) -> ExtResponse?) : EspnApi {
    val calls = mutableListOf<String>()
    override suspend fun get(pathAndQuery: String): ExtResponse? { calls += pathAndQuery; return answer(pathAndQuery) }
}

private class NaWorker(val answer: (String) -> ExtResponse) : ExtMetaApi {
    val calls = mutableListOf<String>()
    override fun isEnabled() = true
    override suspend fun get(pathAndQuery: String): ExtResponse? { calls += pathAndQuery; return answer(pathAndQuery) }
}

/** NBA, NHL, NFL, MLB lus chez ESPN : fixtures réelles (réduites) de site.api.espn.com, relevées en décembre 2026. */
class EspnNorthAmericaTest {
    private fun res(n: String) = javaClass.getResource("/espn/$n")!!.readText()

    // 12:00 UTC le 1er décembre 2026, et le 5 novembre (fenêtre qui contient les matchs du 1er novembre).
    private val dec1 = 1_796_126_400_000L
    private val nov5 = 1_793_565_000_000L + 4 * 86_400_000L

    @Test fun nba_calendrier_troisMatchs_hoteEtVisiteur() {
        val l = EspnParser.events(res("scoreboard_nba.json"), "nba")!!
        assertEquals(3, l.size)
        val m = l[0]
        assertEquals("es-nba-401909903", m.id)
        // « Boston Celtics at Orlando Magic » : Orlando reçoit, Boston se déplace.
        assertEquals("Orlando Magic", m.home); assertEquals("Boston Celtics", m.away)
        assertEquals(97, m.homeScore); assertEquals(108, m.awayScore)
        assertEquals(MatchState.POST, m.state); assertNull(m.progress)
        assertEquals(1_793_565_000_000L, m.startMs)
        assertEquals("https://a.espncdn.com/i/teamlogos/nba/500/scoreboard/orl.png", m.homeBadge)
        assertEquals(MatchState.PRE, l[2].state); assertNull(l[2].homeScore) // pas de score avant le coup d'envoi
        assertEquals(1_796_169_600_000L, l[2].startMs)
    }

    @Test fun nhl_nfl_mlb_calendrier() {
        val nhl = EspnParser.events(res("scoreboard_nhl.json"), "nhl")!!
        assertEquals(3, nhl.size)
        assertEquals("es-nhl-401892624", nhl[0].id); assertEquals("Carolina Hurricanes", nhl[0].home); assertEquals(7, nhl[0].homeScore); assertEquals(0, nhl[0].awayScore)
        assertEquals(MatchState.PRE, nhl[2].state)
        val nfl = EspnParser.events(res("scoreboard_nfl.json"), "nfl")!!
        assertEquals(3, nfl.size)
        assertEquals("Buffalo Bills", nfl[0].home); assertEquals(36, nfl[0].homeScore); assertEquals("Baltimore Ravens", nfl[0].away)
        assertEquals(MatchState.PRE, nfl[2].state)
        val mlb = EspnParser.events(res("scoreboard_mlb.json"), "mlb")!!
        assertEquals(3, mlb.size)
        assertEquals("es-mlb-401907973", mlb[0].id); assertEquals(6, mlb[0].homeScore); assertEquals(2, mlb[0].awayScore)
        assertEquals(MatchState.OFF, mlb[2].state); assertNull(mlb[2].homeScore) // reporté : ni score ni direct
    }

    @Test fun enDirect_periodeEtHorloge_miTempsEtMatchSansEquipes() {
        fun ev(typeName: String, detail: String) = """{"events":[{"id":"9","date":"2026-12-02T00:00Z","status":{"displayClock":"5:23","period":3,
            "type":{"name":"$typeName","state":"in","shortDetail":"$detail"}},"competitions":[{"competitors":[
            {"homeAway":"home","score":"55","team":{"displayName":"Miami Heat","shortDisplayName":"Heat"}},
            {"homeAway":"away","score":"60","team":{"displayName":"Boston Celtics","shortDisplayName":"Celtics"}}]}]}]}"""
        val live = EspnParser.events(ev("STATUS_IN_PROGRESS", "5:23 - 3rd"), "nba")!!.single()
        assertEquals(MatchState.LIVE, live.state); assertEquals("5:23 - 3rd", live.progress)
        assertEquals(55, live.homeScore); assertEquals(60, live.awayScore)
        assertEquals("Miami Heat", live.home) // nom complet : « Heat » (4 lettres) ne se rapprocherait pas du guide
        assertEquals("HT", EspnParser.events(ev("STATUS_HALFTIME", "Halftime"), "nba")!!.single().progress)
        // Une ligne sans « home »/« away » est écartée sans faire échouer le reste.
        val odd = """{"events":[{"id":"1","competitions":[{"competitors":[{"homeAway":"home","team":{"displayName":"A"}}]}]}]}"""
        assertEquals(emptyList<LeagueMatch>(), EspnParser.events(odd, "nhl"))
    }

    @Test fun calendrier_corpsIllisible_estNull() {
        assertNull(EspnParser.events("<html>", "nba")); assertNull(EspnParser.events("{}", "nba")); assertNull(EspnParser.events(null, "nba"))
    }

    @Test fun football_historique_inchange_ids_et_noms_courts() {
        // L'ancien chemin (football du jour) garde « es-N » et les noms courts.
        val l = EspnParser.day(res("scoreboard.json"), 1_794_893_400_000L + 3 * 3_600_000L)!!
        assertEquals("es-401929704", l[0].id); assertEquals("Belize", l[0].home)
    }

    // ── classements ──

    @Test fun classement_nba_conferences_rangEtBilan() {
        val t = EspnParser.table(res("standings_nba.json"))!!
        assertEquals(6, t.size)
        assertEquals(setOf("Eastern Conference", "Western Conference"), t.map { it.group }.toSet())
        val east = t.filter { it.group == "Eastern Conference" }
        assertEquals(listOf(13, 14, 15), east.map { it.rank }) // trié par tête de série, pas dans l'ordre du fichier
        val last = east.last()
        assertEquals("Milwaukee Bucks", last.team); assertEquals(4, last.win); assertEquals(18, last.loss); assertEquals(22, last.played)
        assertEquals(-212, last.goalDiff); assertNull(last.points); assertEquals("W2", last.form); assertNull(last.draw)
        assertTrue(last.badge!!.startsWith("https://"))
        assertEquals(t.size, t.map { Triple(it.group, it.rank, it.team) }.toSet().size) // clés de liste uniques
    }

    @Test fun classement_nhl_pointsEtDefaitesApresProlongation() {
        val t = EspnParser.table(res("standings_nhl.json"))!!
        assertEquals(6, t.size)
        val car = t.first { it.team == "Carolina Hurricanes" }
        assertEquals(1, car.rank); assertEquals(27, car.played); assertEquals(21, car.win); assertEquals(3, car.loss); assertEquals(3, car.draw)
        assertEquals(45, car.points); assertEquals(53, car.goalDiff)
    }

    @Test fun classement_nfl_mlb() {
        val nfl = EspnParser.table(res("standings_nfl.json"))!!
        assertEquals(6, nfl.size)
        val buf = nfl.first { it.team == "Buffalo Bills" }
        assertEquals(1, buf.rank); assertEquals(10, buf.win); assertEquals(1, buf.loss); assertNull(buf.draw); assertEquals(108, buf.goalDiff)
        val mlb = EspnParser.table(res("standings_mlb.json"))!!
        assertEquals(6, mlb.size)
        val nyy = mlb.first { it.team == "New York Yankees" }
        assertEquals(93, nyy.win); assertEquals(68, nyy.loss); assertEquals(161, nyy.played); assertEquals("American League", nyy.group); assertNull(nyy.points)
        assertNull(EspnParser.table("pas du json")); assertEquals(emptyList<StandingRow>(), EspnParser.table("{}"))
    }

    @Test fun feuille_nhl_scoreEtStade() {
        val s = EspnParser.sheet(res("summary_nhl.json"), "nhl")!!
        assertEquals("es-nhl-401892825", s.match.id)
        assertEquals("Nashville Predators", s.match.home); assertEquals("Ottawa Senators", s.match.away)
        assertEquals(2, s.match.homeScore); assertEquals(3, s.match.awayScore); assertEquals(MatchState.POST, s.match.state)
        assertEquals("Bridgestone Arena", s.venue)
    }

    // ── fenêtre et mois ──

    @Test fun mois_dela_fenetre() {
        assertEquals(listOf("202611", "202612"), LeagueRepository.monthsOf(dec1 - LeagueRepository.WINDOW_BACK_MS, dec1 + LeagueRepository.WINDOW_AHEAD_MS))
        assertEquals(listOf("202610", "202611"), LeagueRepository.monthsOf(nov5 - LeagueRepository.WINDOW_BACK_MS, nov5 + LeagueRepository.WINDOW_AHEAD_MS))
    }

    @Test fun mois_enChiffresLatins_surUnAppareilEnArabe() {
        val before = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("ar-EG"))
            assertEquals(listOf("202611", "202612"), LeagueRepository.monthsOf(dec1 - LeagueRepository.WINDOW_BACK_MS, dec1 + LeagueRepository.WINDOW_AHEAD_MS))
        } finally {
            java.util.Locale.setDefault(before)
        }
    }

    private fun m(id: String, t: Long?, state: MatchState = MatchState.PRE) = LeagueMatch(id, t, null, "A", "B", null, null, null, null, state, null, null)

    @Test fun fenetre_garde7joursArriere_21Avant_dedoublonne_et_trie() {
        val day = 86_400_000L
        val all = listOf(
            m("old", dec1 - 8 * day), m("past", dec1 - 3 * day, MatchState.POST), m("dup", dec1 + day), m("dup", dec1 + day),
            m("next", dec1 + 2 * day), m("far", dec1 + 22 * day), m("tbd", null),
        )
        assertEquals(listOf("past", "dup", "next", "tbd"), LeagueRepository.windowed(all, dec1).map { it.id })
        val many = (1..100).map { m("p$it", dec1 - it * 1000L, MatchState.POST) } + (1..100).map { m("f$it", dec1 + it * 1000L) }
        val w = LeagueRepository.windowed(many, dec1)
        assertEquals(80, w.size) // 40 passés (les plus récents) + 40 à venir (les plus proches)
        assertEquals("p40", w.first().id); assertEquals("f40", w.last().id)
    }

    // ── dépôt ──

    @Test fun depot_calendrierNba_espnDirect_unAppelParMois_sansWorker() = runBlocking {
        val e = NaEspn { ExtResponse(200, res("scoreboard_nba.json")) }
        val w = NaWorker { ExtResponse(200, """{"events":[]}""") }
        val repo = LeagueRepository(w, e)
        val r = repo.schedule("nba", nov5) as LeagueResult.Ok
        assertEquals(listOf("es-nba-401909903", "es-nba-401909904"), r.value.map { it.id }) // le match du 2 déc. est hors fenêtre
        assertEquals(
            listOf("/apis/site/v2/sports/basketball/nba/scoreboard?dates=202610&limit=1000", "/apis/site/v2/sports/basketball/nba/scoreboard?dates=202611&limit=1000"),
            e.calls,
        )
        assertTrue(w.calls.isEmpty())
        repo.schedule("nba", nov5 + 60_000)
        assertEquals(2, e.calls.size) // cache d'une heure
    }

    @Test fun depot_calendrier_espnEchoue_repliSurWorker() = runBlocking {
        val e = NaEspn { ExtResponse(403, null) }
        val w = NaWorker { ExtResponse(200, """{"events":[{"i":"123","t":5,"h":"Bruins","a":"Leafs","st":"pre"}]}""") }
        val r = LeagueRepository(w, e).schedule("nhl", dec1) as LeagueResult.Ok
        assertEquals("123", r.value.single().id)
        assertEquals(listOf("sports/league?id=nhl&view=schedule"), w.calls)
    }

    @Test fun depot_ligueHorsListe_resteSurLeWorker() = runBlocking {
        val e = NaEspn { ExtResponse(200, "{}") }
        val w = NaWorker { ExtResponse(200, """{"events":[]}""") }
        val repo = LeagueRepository(w, e)
        repo.schedule("top14", dec1); repo.live("f1", dec1); repo.table("ligue1", dec1)
        assertTrue(e.calls.isEmpty())
        assertEquals(3, w.calls.size)
    }

    @Test fun depot_direct_et_classement_espn() = runBlocking {
        val e = NaEspn { p -> ExtResponse(200, if (p.contains("standings")) res("standings_nhl.json") else res("scoreboard_nhl.json")) }
        val w = NaWorker { ExtResponse(503, null) }
        val repo = LeagueRepository(w, e)
        assertEquals(3, ((repo.live("nhl", dec1) as LeagueResult.Ok).value).size)
        assertEquals(6, ((repo.table("nhl", dec1) as LeagueResult.Ok).value).size)
        assertEquals(listOf("/apis/site/v2/sports/hockey/nhl/scoreboard?limit=1000", "/apis/v2/sports/hockey/nhl/standings"), e.calls)
        assertTrue(w.calls.isEmpty())
    }

    @Test fun depot_feuilleNa_lueChezEspn_dansLeBonSport() = runBlocking {
        val e = NaEspn { ExtResponse(200, res("summary_nhl.json")) }
        val w = NaWorker { ExtResponse(503, null) }
        val s = (LeagueRepository(w, e).sheet("es-nhl-401892825", finished = true, now = dec1) as LeagueResult.Ok).value
        assertEquals("Bridgestone Arena", s.venue)
        assertEquals(listOf("/apis/site/v2/sports/hockey/nhl/summary?event=401892825"), e.calls)
        assertTrue(w.calls.isEmpty())
        // Un sport inconnu n'est jamais envoyé à ESPN.
        assertNotNull(LeagueRepository(w, e).sheet("es-xyz-5", finished = true, now = dec1))
        assertEquals(1, e.calls.size)
    }
}
