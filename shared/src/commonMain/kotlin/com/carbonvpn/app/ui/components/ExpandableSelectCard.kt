package com.carbonvpn.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.carbonvpn.app.ui.glass.CarbonMenuItem

/** Only one selection card open at a time, app-wide. */
object ExpandableSelectState {
    var openKey by mutableStateOf<String?>(null)
}

/**
 * Roya vc56: the one in-card selection menu. No floating popup: options
 * expand under the title inside the same card (250ms expandVertically +
 * fadeIn, reverse on close), the card grows in layout so nothing
 * overlaps, selected row carries the blue tick, picking closes it.
 * Three-dot action menus stay floating (SeatedMenu) and are untouched.
 */
@Composable
fun <T> ExpandableSelectCard(
    key: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable (expanded: Boolean, toggle: () -> Unit) -> Unit,
) {
    val expanded = ExpandableSelectState.openKey == key
    Column(modifier.fillMaxWidth().seatedCard()) {
        header(expanded) {
            ExpandableSelectState.openKey = if (expanded) null else key
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(250, easing = FastOutSlowInEasing), clip = true) +
                fadeIn(tween(250)),
            exit = shrinkVertically(tween(250, easing = FastOutSlowInEasing), clip = true) +
                fadeOut(tween(250)),
        ) {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                options.forEachIndexed { index, (value, optionText) ->
                    CarbonMenuItem(
                        text = optionText,
                        icon = null,
                        glassIcon = null,
                        checked = value == selected,
                        divider = index < options.lastIndex,
                        onClick = {
                            onSelect(value)
                            ExpandableSelectState.openKey = null
                        },
                    )
                }
            }
        }
    }
}
