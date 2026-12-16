package com.voyager.voyager.feature.dashboard

import app.roadstr.core.network.SearchResponsePoint
import app.roadstr.core.network.SearchResult
import app.roadstr.core.search.SearchRankingProtocol
import org.junit.Assert.*
import org.junit.Test

class VoyagerSearchPolicyTest {
    private val here = SearchResponsePoint(41.9, 12.5)
    private fun result(name: String, latitude: Double, brand: String? = null) =
        SearchResult(name, name, SearchResponsePoint(latitude, 12.5), brand = brand)

    @Test fun noLocationKeepsProviderOrder() {
        val results = listOf(result("Far", 43.0), result("Near", 41.91))
        assertEquals(results, SearchRankingProtocol.rankVoyagerResults("Near", results, null))
    }

    @Test fun ordinaryMatchesUseDistanceRatherThanAddingAnotherLexicalRanking() {
        val far = result("Colosseum Rome", 43.0)
        val near = result("Colosseo", 41.91)
        assertEquals(listOf(near, far), SearchRankingProtocol.rankVoyagerResults("Colosseum Rome", listOf(far, near), here))
    }

    @Test fun strongBrandMatchPrecedesMerelyCloserResult() {
        val chain = result("Shop", 43.0, "Mercatino dell'Usato")
        val unrelated = result("Mercatino", 41.91)
        assertEquals(chain, SearchRankingProtocol.rankVoyagerResults("Mercatino dell'Usato", listOf(unrelated, chain), here).first())
    }
}
