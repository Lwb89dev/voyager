package com.voyager.voyager.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlin.math.max
import kotlin.math.min

/** Match the reference DropdownButton: reserve every label and align its selected menu row. */
@Composable
fun VoyagerChoiceField(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    require(selectedIndex in options.indices)
    val colors = LocalVoyagerPalette.current
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val style = TextStyle(color = colors.textPrimary, fontSize = 13.sp, lineHeight = 18.57.sp,
        letterSpacing = 0.sp, fontWeight = FontWeight.Normal)
    val labelWidth = with(density) { options.maxOf { measurer.measure(it, style).size.width }.toDp() }
    var expanded by remember { mutableStateOf(false) }
    val window = LocalWindowInfo.current.containerSize
    LaunchedEffect(window.width > window.height) { expanded = false }
    Box {
        TextButton(onClick = { expanded = true }, modifier = Modifier.width(labelWidth + 24.dp),
            contentPadding = PaddingValues(0.dp)) {
            Text(options[selectedIndex], modifier = Modifier.width(labelWidth), style = style, maxLines = 1)
            Icon(Icons.Rounded.ArrowDropDown, null, Modifier.size(24.dp), tint = colors.textSecondary)
        }
        if (expanded) {
            val scroll = rememberScrollState()
            var scrollOffset by remember { mutableIntStateOf(0) }
            var highlighted by remember { mutableIntStateOf(selectedIndex) }
            val requesters = remember(options.size) { List(options.size) { FocusRequester() } }
            val position = remember(density, selectedIndex, options.size) {
                ChoiceMenuPosition(density, selectedIndex, options.size) { scrollOffset = it }
            }
            val maxHeight = with(density) { (window.height - 96.dp.roundToPx()).coerceAtLeast(0).toDp() }
            LaunchedEffect(scrollOffset) {
                scroll.scrollTo(scrollOffset)
                withFrameNanos { }
                requesters[selectedIndex].requestFocus()
            }
            Popup(popupPositionProvider = position, onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true)) {
                Surface(shape = RoundedCornerShape(14.dp), color = colors.surfaceRaised,
                    tonalElevation = 0.dp, shadowElevation = 8.dp) {
                    Column(Modifier.width(labelWidth + 64.dp).heightIn(max = maxHeight)
                        .verticalScroll(scroll).padding(vertical = 8.dp)) {
                        options.forEachIndexed { index, label ->
                            val focusColor = if (colors.background.red < 0.5f) Color.White else Color.Black
                            DropdownMenuItem(
                                text = { Text(label, style = style, maxLines = 1) },
                                onClick = { expanded = false; onSelect(index) },
                                modifier = Modifier.height(48.dp).focusRequester(requesters[index])
                                    .onFocusChanged { if (it.isFocused) highlighted = index }
                                    .background(if (highlighted == index) focusColor.copy(alpha = 0.12f) else Color.Transparent),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                colors = MenuDefaults.itemColors(textColor = colors.textPrimary),
                            )
                        }
                    }
                }
            }
        }
    }
}

private class ChoiceMenuPosition(
    private val density: Density,
    private val selectedIndex: Int,
    private val itemCount: Int,
    private val onScrollOffset: (Int) -> Unit,
) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize,
                                   layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset = with(density) {
        val itemHeight = 48.dp.roundToPx()
        val padding = 8.dp.roundToPx()
        val selectedOffset = padding + selectedIndex * itemHeight
        val buttonBottom = min(anchorBounds.bottom, windowSize.height)
        val topLimit = min(itemHeight, anchorBounds.top)
        val bottomLimit = max(windowSize.height - itemHeight, buttonBottom)
        var top = anchorBounds.top - selectedOffset - (itemHeight - anchorBounds.height) / 2
        if (top < topLimit) top = min(anchorBounds.top, topLimit)
        var bottom = top + popupContentSize.height
        if (bottom > bottomLimit) {
            bottom = max(buttonBottom, bottomLimit)
            top = bottom - popupContentSize.height
        }
        if (bottom - itemHeight / 2 < buttonBottom - anchorBounds.height / 2) {
            bottom = buttonBottom - anchorBounds.height / 2 + itemHeight / 2
            top = bottom - popupContentSize.height
        }
        val preferredHeight = itemCount * itemHeight + padding * 2
        onScrollOffset(if (preferredHeight > popupContentSize.height) {
            (selectedOffset - (anchorBounds.top - top)).coerceAtLeast(0)
        } else 0)
        val left = when (layoutDirection) {
            LayoutDirection.Ltr -> anchorBounds.left - 16.dp.roundToPx()
            LayoutDirection.Rtl -> anchorBounds.right + 16.dp.roundToPx() - popupContentSize.width
        }.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        IntOffset(left, top)
    }
}
