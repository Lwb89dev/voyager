package com.voyager.voyager.feature.voice

import app.roadstr.feature.home.NativeHostCommandBus
import app.roadstr.feature.home.NativeHostCommandKind
import app.roadstr.feature.home.NativeHostCommandStatus
import app.roadstr.feature.home.matchingSavedLabelIndexes
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HostCommandBusTest {
    @Test
    fun homeMatchesOnlyHomeAndCasaLabels() {
        val labels = listOf("Home", "Work", "Casa", "home base")
        assertEquals(listOf(0, 2), matchingSavedLabelIndexes(labels, "home"))
        assertEquals(listOf(1), matchingSavedLabelIndexes(labels, "Work"))
        assertEquals(listOf(3), matchingSavedLabelIndexes(labels, "home base"))
        assertEquals(emptyList<Int>(), matchingSavedLabelIndexes(labels, " "))
    }

    @Test
    fun aSecondCommandWaitsUntilTheShellConsumesTheFirst() = runTest {
        val bus = NativeHostCommandBus()
        val first = bus.submit(NativeHostCommandKind.STOP_NAVIGATION)
        assertEquals(1L, first)
        assertNull(bus.submit(NativeHostCommandKind.SEARCH, "rome"))
        val pending = bus.pending.first { it != null }
        bus.consume(requireNotNull(pending).id, NativeHostCommandStatus.ACCEPTED)
        val second = bus.submit(NativeHostCommandKind.SEARCH, "rome")
        assertEquals(2L, second)
    }

    @Test
    fun awaitReturnsTheReceiptFromTheShell() = runTest {
        val bus = NativeHostCommandBus()
        val result = async {
            bus.await(NativeHostCommandKind.NEARBY_PARKING, timeoutMillis = 2_000)
        }
        val pending = bus.pending.first { it?.kind == NativeHostCommandKind.NEARBY_PARKING }
        bus.consume(requireNotNull(pending).id, NativeHostCommandStatus.UNAVAILABLE)
        assertEquals(NativeHostCommandStatus.UNAVAILABLE, result.await())
    }
}
