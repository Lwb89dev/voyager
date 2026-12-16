package app.roadstr.feature.home

import androidx.compose.runtime.staticCompositionLocalOf
import app.roadstr.feature.settings.NativeSettingsInput
import app.roadstr.feature.settings.NativeSettingsUiAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Host settings reuse the live navigation owners; no duplicate identity or sync client. */
class NativeHostSettingsBridge {
    private val mutableState = MutableStateFlow(NativeSettingsInput())
    val state: StateFlow<NativeSettingsInput> = mutableState
    private var dispatch: ((NativeSettingsUiAction) -> Unit)? = null
    private var add: (() -> Unit)? = null
    fun publish(value: NativeSettingsInput, dispatch: (NativeSettingsUiAction) -> Unit, add: () -> Unit) {
        mutableState.value = value
        this.dispatch = dispatch
        this.add = add
    }
    fun action(action: NativeSettingsUiAction) { dispatch?.invoke(action) }
    fun addFavorite() { add?.invoke() }
    fun detach() { dispatch = null; add = null; mutableState.value = NativeSettingsInput() }
}

val LocalNativeHostSettingsBridge = staticCompositionLocalOf<NativeHostSettingsBridge?> { null }
