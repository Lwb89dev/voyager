package com.voyager.voyager.feature.dashboard

import app.roadstr.core.network.*
import app.roadstr.feature.home.*
import app.roadstr.feature.map.NativeRouteOverlaySession
import app.roadstr.feature.route.*
import app.roadstr.feature.search.NativeSearchSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VoyagerPlannerTest {
    private val origin = SearchResponsePoint(41.90, 12.49)
    private val first = SearchResponsePoint(41.91, 12.50)
    private val second = SearchResponsePoint(41.92, 12.51)

    @Test fun selectedSuggestionsRouteToTheirActualPointsWithoutGeocodingAgain() = runTest {
        val gateway = Gateway()
        val planner = NativeRoutePlanningSession(NativeRouteOverlaySession(0xFF8B5CF6L))
        val coordinator = NativeShellJourneyCoordinator(gateway, this, NativeSearchSession(), planner)
        coordinator.openPlanner(null, "My location")
        planner.updateOrigin(planner.state.value.revision, "Chosen origin")
        coordinator.rememberPlannerPoint(null, "Chosen origin", origin)
        planner.updateStop(planner.state.value.revision, 0, "Ambiguous name")
        coordinator.rememberPlannerPoint(planner.state.value.stops[0].id, "Ambiguous name", first)
        assertTrue(coordinator.plannerReady(null, "My location"))
        assertTrue(coordinator.calculateRoute(planner.state.value, null, "My location"))
        advanceUntilIdle()
        assertEquals(0, gateway.geocodes)
        assertEquals(origin, gateway.origin)
        assertEquals(first, gateway.destination)
    }

    @Test fun editingAChosenLabelRequiresASelectionAgain() = runTest {
        val planner = NativeRoutePlanningSession(NativeRouteOverlaySession(0xFF8B5CF6L))
        val coordinator = NativeShellJourneyCoordinator(Gateway(), this, NativeSearchSession(), planner)
        coordinator.openPlanner(origin, "My location")
        planner.updateStop(planner.state.value.revision, 0, "Chosen")
        coordinator.rememberPlannerPoint(planner.state.value.stops[0].id, "Chosen", first)
        assertTrue(coordinator.plannerReady(origin, "My location"))
        planner.updateStop(planner.state.value.revision, 0, "Edited")
        assertFalse(coordinator.plannerReady(origin, "My location"))
    }

    @Test fun reorderingStopsKeepsTheirSelectedCoordinates() = runTest {
        val gateway = Gateway()
        val planner = NativeRoutePlanningSession(NativeRouteOverlaySession(0xFF8B5CF6L))
        val coordinator = NativeShellJourneyCoordinator(gateway, this, NativeSearchSession(), planner)
        coordinator.openPlanner(origin, "My location")
        val revision = planner.state.value.revision
        planner.updateStop(revision, 0, "First")
        coordinator.rememberPlannerPoint(planner.state.value.stops[0].id, "First", first)
        planner.addStop(revision); planner.updateStop(revision, 0, "Second")
        coordinator.rememberPlannerPoint(planner.state.value.stops[0].id, "Second", second)
        planner.reorderStop(revision, 0, 1)
        coordinator.calculateRoute(planner.state.value, origin, "My location")
        advanceUntilIdle()
        assertEquals(listOf(first), gateway.via)
        assertEquals(second, gateway.destination)
        assertEquals(0, gateway.geocodes)
    }

    @Test fun noGpsUsesTheObservedMapCentreAsOrigin() = runTest {
        val gateway = Gateway()
        val planner = NativeRoutePlanningSession(NativeRouteOverlaySession(0xFF8B5CF6L))
        val coordinator = NativeShellJourneyCoordinator(gateway, this, NativeSearchSession(), planner)
        coordinator.openPlanner(null, "My location")
        planner.updateStop(planner.state.value.revision, 0, "Destination")
        coordinator.rememberPlannerPoint(planner.state.value.stops[0].id, "Destination", first)
        assertFalse(coordinator.plannerReady(null, "My location"))
        assertTrue(coordinator.plannerReady(null, "My location", origin))
        assertTrue(coordinator.calculateVoyagerRoute(null, "My location", origin))
        advanceUntilIdle()
        assertEquals(origin, gateway.origin)
        assertEquals(first, gateway.destination)
        assertEquals(0, gateway.geocodes)
    }

    @Test fun unchosenIntermediateFieldsAreDroppedBeforeCalculating() = runTest {
        val gateway = Gateway()
        val planner = NativeRoutePlanningSession(NativeRouteOverlaySession(0xFF8B5CF6L))
        val coordinator = NativeShellJourneyCoordinator(gateway, this, NativeSearchSession(), planner)
        coordinator.openPlanner(origin, "My location")
        val revision = planner.state.value.revision
        planner.updateStop(revision, 0, "Destination")
        coordinator.rememberPlannerPoint(planner.state.value.stops[0].id, "Destination", first)
        planner.addStop(revision)
        planner.addStop(revision)
        planner.updateStop(revision, 0, "Abandoned query")
        assertTrue(coordinator.plannerReady(origin, "My location"))
        assertTrue(coordinator.calculateVoyagerRoute(origin, "My location", null))
        advanceUntilIdle()
        assertEquals(first, gateway.destination)
        assertEquals(emptyList<SearchResponsePoint>(), gateway.via)
        assertEquals(0, gateway.geocodes)
        assertEquals(1, planner.state.value.stops.size)
    }

    private class Gateway : NativeShellJourneyGateway {
        var geocodes = 0
        var origin: SearchResponsePoint? = null
        var destination: SearchResponsePoint? = null
        var via = emptyList<SearchResponsePoint>()
        override suspend fun search(query: String, near: SearchResponsePoint?, languageCode: String,
                                    onPartial: (List<SearchResult>) -> Unit): List<SearchResult> {
            geocodes++; return emptyList()
        }
        override suspend fun routes(origin: SearchResponsePoint, destination: SearchResponsePoint, via: List<SearchResponsePoint>,
                                    mode: NativeRouteTransportMode, languageCode: String, avoidHighwaysAndTolls: Boolean,
                                    avoidUnpavedRoads: Boolean): List<RoutingParsedRoute> {
            this.origin = origin; this.destination = destination; this.via = via
            return listOf(RoutingParsedRoute(listOf(RoutingResponsePoint(origin.latitude, origin.longitude),
                RoutingResponsePoint(destination.latitude, destination.longitude)), emptyList(), 1000.0, 300.0))
        }
        override suspend fun reroute(origin: SearchResponsePoint, destination: SearchResponsePoint, mode: NativeRouteTransportMode,
                                     languageCode: String, speedKilometresPerHour: Double, headingDegrees: Double?,
                                     straightLineDistanceMeters: Double, avoidUnpavedRoads: Boolean): List<RoutingParsedRoute> = emptyList()
    }
}
