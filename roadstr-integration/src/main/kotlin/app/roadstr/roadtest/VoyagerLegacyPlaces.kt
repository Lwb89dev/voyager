package app.roadstr.roadtest

import android.content.Context
import app.roadstr.core.search.SearchHistoryEntry
import app.roadstr.feature.saved.NativeParkingPosition
import app.roadstr.feature.saved.NativeSavedPlacesProtocol

/** Import through the same protected stores that the map will reopen after the startup gate. */
class VoyagerLegacyPlaces(context: Context, names: NativeLiveStoreNames) {
    private val history = NativeRoadTestSearchHistoryStore(context, names)
    private val parking = NativeRoadTestProtectedPreferences(context, names.prefs("parking"), names.alias("parking"))

    fun importMissing(entries: List<SearchHistoryEntry>, position: NativeParkingPosition?) {
        if (entries.isNotEmpty() && history.read().isEmpty()) {
            check(history.write(entries) && history.read() == entries) { "Search history import failed" }
        }
        if (position != null && parking.read("parking") == null) {
            val encoded = NativeSavedPlacesProtocol.encodeParking(position)
            check(parking.write("parking", encoded) && parking.read("parking") == encoded) { "Parking import failed" }
        }
    }
}
