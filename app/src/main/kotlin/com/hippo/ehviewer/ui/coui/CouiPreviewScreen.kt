package com.hippo.ehviewer.ui.coui

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ehviewer.core.i18n.R
import com.hippo.ehviewer.ui.Screen
import com.hippo.ehviewer.ui.coui.theme.EhCouiTheme
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.layout.Scaffold
import com.itos.coui.switch.Switch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.TopAppBar
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

@Destination<RootGraph>
@Composable
fun AnimatedVisibilityScope.CouiPreviewScreen(navigator: DestinationsNavigator) = Screen(navigator) {
    EhCouiTheme {
        var sampleEnabled by remember { mutableStateOf(false) }
        val scheme = CouiTheme.colorScheme

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = scheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.settings_coui_preview),
                            kind = CouiTextKind.TopBar,
                        )
                    },
                    navigationIcon = {
                        CouiBackButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.desktop_a11y_back),
                            onClick = { navigator.popBackStack() },
                        )
                    },
                )
            },
        ) { contentPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(contentPadding),
            ) {
                Group(title = stringResource(R.string.settings_coui_preview_group)) {
                    val switchInteractionSource = remember { MutableInteractionSource() }
                    Item(
                        modifier = Modifier.toggleable(
                            value = sampleEnabled,
                            role = Role.Switch,
                            interactionSource = switchInteractionSource,
                            onValueChange = { sampleEnabled = it },
                        ),
                        title = {
                            Text(
                                text = stringResource(R.string.settings_coui_preview_switch),
                                kind = CouiTextKind.ItemTitle,
                            )
                        },
                        summary = {
                            Text(
                                text = stringResource(R.string.settings_coui_preview_switch_summary),
                                kind = CouiTextKind.ItemSummary,
                            )
                        },
                        trailing = {
                            Switch(
                                checked = sampleEnabled,
                                onCheckedChange = null,
                                interactionSource = switchInteractionSource,
                                onDragCheckedChange = { sampleEnabled = it },
                            )
                        },
                    )
                }
                Group(title = stringResource(R.string.settings_coui_preview_components)) {
                    Item(
                        title = {
                            Text(
                                text = stringResource(R.string.settings_coui_preview),
                                kind = CouiTextKind.ItemTitle,
                            )
                        },
                        summary = {
                            Text(
                                text = stringResource(R.string.settings_coui_preview_components_summary),
                                kind = CouiTextKind.ItemSummary,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CouiBackButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .couiButtonFeedback(
                dark = CouiTheme.isDark,
                interactionSource = interactionSource,
                enabled = true,
                list = false,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(22.dp),
            tint = CouiTheme.colorScheme.onSurface,
        )
    }
}
