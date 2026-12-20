package com.hippo.ehviewer.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.alpha
import androidx.core.graphics.blue
import androidx.core.graphics.green
import androidx.core.graphics.red
import com.ehviewer.core.i18n.R
import com.ehviewer.core.ui.component.MiuixSymbolIcon
import com.ehviewer.core.ui.component.RollingNumber
import com.hippo.ehviewer.Settings
import com.hippo.ehviewer.asMutableState
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Theme

/**
 * Reader colour-filter settings.
 *
 * Compatibility exception — colour picker:
 * The ARGB channels are edited with four integer sliders plus [RollingNumber] rather than with
 * Miuix `ColorPicker`. At Miuix `0.9.4-rc01` `ColorPicker` works in HSV / OkHSV / OkLab / OkLCh and
 * exposes no per-channel 0-255 value, while this filter is applied through `BlendMode` /
 * `ColorFilter` and needs exact ARGB channel control. Re-evaluate if Miuix adds an RGB-channel
 * picker.
 */
@Composable
fun ColorFilterSetting() = Column(modifier = Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Column {
            val customBrightness = Settings.customBrightness.asMutableState()
            SwitchChoice(
                title = stringResource(id = R.string.pref_custom_brightness),
                field = customBrightness,
            )
            AnimatedVisibility(visible = customBrightness.value) {
                val brightness = Settings.customBrightnessValue.asMutableState()
                SliderChoice(
                    startSlot = { MiuixSymbolIcon(symbol = MiuixIcons.Symbol.Theme, contentDescription = null) },
                    endSlot = { RollingNumber(number = brightness.value, length = 3) },
                    range = -75..100,
                    field = brightness,
                )
            }
            val colorFilter = Settings.colorFilter.asMutableState()
            SwitchChoice(
                title = stringResource(id = R.string.pref_custom_color_filter),
                field = colorFilter,
            )
            AnimatedVisibility(visible = colorFilter.value) {
                var color by Settings.colorFilterValue.asMutableState()
                val rf = remember { mutableIntStateOf(color.red) }
                val r by rf
                val gf = remember { mutableIntStateOf(color.green) }
                val g by gf
                val bf = remember { mutableIntStateOf(color.blue) }
                val b by bf
                val af = remember { mutableIntStateOf(color.alpha) }
                val a by af
                color = (a shl 24) or (r shl 16) or (g shl 8) or (b)
                Column {
                    SliderChoice(
                        startSlot = { Text(text = "R") },
                        endSlot = { RollingNumber(number = r, length = 3) },
                        range = 0..255,
                        field = rf,
                    )
                    SliderChoice(
                        startSlot = { Text(text = "G") },
                        endSlot = { RollingNumber(number = g, length = 3) },
                        range = 0..255,
                        field = gf,
                    )
                    SliderChoice(
                        startSlot = { Text(text = "B") },
                        endSlot = { RollingNumber(number = b, length = 3) },
                        range = 0..255,
                        field = bf,
                    )
                    SliderChoice(
                        startSlot = { Text(text = "A") },
                        endSlot = { RollingNumber(number = a, length = 3) },
                        range = 0..255,
                        field = af,
                    )
                }
            }
            SpinnerChoice(
                title = stringResource(id = R.string.pref_color_filter_mode),
                entries = stringArrayResource(id = com.hippo.ehviewer.R.array.color_filter_modes),
                values = listOf(0, 1, 2, 3, 4, 5),
                field = Settings.colorFilterMode.asMutableState(),
            )
            SwitchChoice(
                title = stringResource(id = R.string.pref_grayscale),
                field = Settings.grayScale.asMutableState(),
            )
            SwitchChoice(
                title = stringResource(id = R.string.pref_inverted_colors),
                field = Settings.invertedColors.asMutableState(),
            )
        }
    }
}
