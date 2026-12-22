package com.voyager.voyager.feature.dashboard

import app.roadstr.core.network.RoutingParsedRoute
import app.roadstr.core.network.RoutingResponsePoint
import app.roadstr.core.network.RoutingResponseStep
import app.roadstr.feature.map.NativeMapPoint
import app.roadstr.feature.map.NativeRouteOverlaySession
import app.roadstr.feature.navigation.NativeActiveNavigationSession
import app.roadstr.feature.navigation.NativeNavigationHudSession
import app.roadstr.feature.route.NativeRouteTransportMode
import org.junit.Assert.*
import org.junit.Test

class VoyagerNavigationStopsTest {
    private val origin = NativeMapPoint(41.900, 12.490)
    private val first = NativeMapPoint(41.901, 12.490)
    private val second = NativeMapPoint(41.902, 12.490)
    private val destination = NativeMapPoint(41.903, 12.490)
    private val overlay = NativeRouteOverlaySession(0xFF8B5CF6L)
    private val session = NativeActiveNavigationSession(NativeNavigationHudSession(), overlay)

    private fun route(via: List<NativeMapPoint>): RoutingParsedRoute {
        val points = (listOf(origin) + via + destination).map { RoutingResponsePoint(it.latitude, it.longitude) }
        return RoutingParsedRoute(
            polyline = points,
            steps = listOf(
                RoutingResponseStep(instruction = "Depart", direction = "depart", distanceM = 330.0, location = points.first()),
                RoutingResponseStep(instruction = "Arrive", direction = "arrive", distanceM = 0.0, location = points.last()),
            ),
            totalDistanceM = 330.0,
            totalDurationS = 60.0,
        )
    }

    private fun start(via: List<NativeMapPoint>) {
        val points = listOf(origin) + via + destination
        assertTrue(overlay.submitRoute(1, points, List(points.size) { false }))
        assertTrue(session.start(1, route(via), destination, NativeRouteTransportMode.Cycling, "Now", via))
    }

    @Test fun addingAStopPreservesTheExistingDestinationModeAndPendingLegs() {
        start(listOf(first))
        assertTrue(session.addWaypoint(1, origin, second))
        val request = requireNotNull(session.state.value.rerouteRequest)
        assertEquals(destination, request.destination)
        assertEquals(NativeRouteTransportMode.Cycling, request.mode)
        assertEquals(listOf(first, second), request.via)
        assertFalse(session.addWaypoint(1, origin, first))
        assertTrue(session.completeReroute(request.sequence, route(request.via)))
        assertFalse(session.addWaypoint(1, origin, second))
        assertTrue(session.submitFix(1, first, 3.0, 0.0))
        assertTrue(session.addWaypoint(2, first, origin))
        assertEquals(listOf(second, origin), session.state.value.rerouteRequest?.via)
    }

    @Test fun aFailedOrLateRerouteCannotReplaceTheTripOrKeepTheRejectedStop() {
        start(emptyList())
        assertFalse(session.addWaypoint(1, origin, NativeMapPoint(Double.NaN, 0.0)))
        assertTrue(session.addWaypoint(1, origin, first))
        val request = requireNotNull(session.state.value.rerouteRequest)
        assertTrue(session.failReroute(request.sequence))
        assertTrue(session.state.value.active)
        assertTrue(session.addWaypoint(1, origin, second))
        assertFalse(session.completeReroute(request.sequence, route(request.via)))
        assertEquals(listOf(second), session.state.value.rerouteRequest?.via)
        assertTrue(session.stop(1))
        assertFalse(session.addWaypoint(1, origin, first))
    }

    @Test fun invalidGeometryDoesNotInterruptGuidance() {
        start(emptyList())
        assertTrue(session.addWaypoint(1, origin, first))
        val request = requireNotNull(session.state.value.rerouteRequest)
        assertFalse(session.completeReroute(request.sequence, route(request.via).copy(steps = emptyList())))
        assertTrue(session.state.value.active)
        assertFalse(session.state.value.rerouting)
        assertEquals(1L, session.state.value.revision)
    }

    @Test fun staleOverlayReplyReleasesRerouteAndKeepsGuidanceActive() {
        start(emptyList())
        assertTrue(session.addWaypoint(1, origin, first))
        val request = requireNotNull(session.state.value.rerouteRequest)
        assertTrue(overlay.submitRoute(5, listOf(origin, destination), listOf(false, false)))
        assertFalse(session.completeReroute(request.sequence, route(request.via)))
        assertTrue(session.state.value.active)
        assertFalse(session.state.value.rerouting)
        assertEquals(1L, session.state.value.revision)
    }

    @Test fun fourStopsLeaveTheFinalDestinationIntact() {
        start(listOf(first, second, first, second))
        assertFalse(session.addWaypoint(1, origin, first))
        assertNull(session.state.value.rerouteRequest)
        assertTrue(session.state.value.active)
    }
}
