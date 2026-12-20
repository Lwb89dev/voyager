package com.voyager.voyager.feature.weather

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherPluginTest {
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun freshCacheRestoresTownWithoutRefetchingConditions() = runTest {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("""{"address":{"city":"Roma"}}"""))
            server.start()
            val cached = reading(NOW - 1_000)
            val plugin = plugin(server, cached)
            try {
                plugin.initializeSafely()
                plugin.setLocation(cached.location)
                plugin.onVisibilityChanged(true)
                val state = awaitState(plugin) { it.placeName == "Roma" }

                assertEquals(cached, state.data)
                assertFalse(state.stale)
                assertFalse(state.error)
                assertFalse(state.loading)
                assertEquals(1, server.requestCount)
                assertEquals("/reverse", server.takeRequest().requestUrl!!.encodedPath)
            } finally {
                plugin.close()
            }
        }
    }

    @Test
    fun expiredCacheRemainsAvailableAndMarkedStaleWhenRefreshFails() = runTest {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(503))
            server.start()
            val cached = reading(NOW - WeatherRefreshPolicy.INTERVAL_MS - 1)
            val plugin = plugin(server, cached)
            try {
                plugin.initializeSafely()
                plugin.setLocation(cached.location)
                plugin.onVisibilityChanged(true)
                val state = awaitState(plugin) { it.error }

                assertEquals(cached, state.data)
                assertTrue(state.stale)
                assertFalse(state.loading)
                assertEquals(1, server.requestCount)
                assertEquals("/forecast", server.takeRequest().requestUrl!!.encodedPath)
            } finally {
                plugin.close()
            }
        }
    }

    private fun plugin(server: MockWebServer, cached: WeatherData) = WeatherPlugin(
        repository = WeatherRepository(
            cache = object : WeatherCache {
                override fun load() = cached
                override fun save(data: WeatherData) = error("No forecast should be saved in these cases")
            },
            forecastEndpoint = server.url("/forecast").toString(),
            reverseEndpoint = server.url("/reverse").toString(),
        ),
        clock = { NOW },
    )

    private suspend fun awaitState(plugin: WeatherPlugin, predicate: (WeatherUiState) -> Boolean) =
        // HTTP runs on real IO threads; keep this timeout off the virtual test clock.
        withContext(Dispatchers.Default) { withTimeout(5_000) { plugin.state.first(predicate) } }

    private fun reading(fetchedAt: Long) = WeatherData(
        location = WeatherLocation(41.9028, 12.4964),
        temperatureCelsius = 17.4,
        code = 3,
        windKmh = 23.8,
        fetchedAtEpochMs = fetchedAt,
    )

    private companion object {
        const val NOW = 2_000_000L
    }
}
