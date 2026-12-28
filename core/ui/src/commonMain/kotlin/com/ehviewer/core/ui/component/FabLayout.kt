package com.ehviewer.core.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.PredictiveBackHandler
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import arrow.resilience.Schedule
import arrow.resilience.retry
import com.ehviewer.core.ui.util.PredictiveBackEasing
import com.ehviewer.core.ui.util.asyncState
import com.ehviewer.core.ui.util.snackBarPadding
import com.ehviewer.core.util.launch
import com.ehviewer.core.util.onEachLatest
import kotlin.time.Duration.Companion.microseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Stable
enum class FabLayoutValue { Hidden, Primary, Expand }

internal fun fabPrimaryVisible(hidden: Boolean, appearProgress: Float): Boolean = !hidden && appearProgress > 0f

internal fun fabExpansionActive(hidden: Boolean, expanded: Boolean): Boolean = !hidden && expanded

@Stable
@Composable
fun rememberFabLayoutState(initialValue: FabLayoutValue = FabLayoutValue.Primary) = remember {
    FabLayoutState(initialValue)
}

@Stable
class FabLayoutState(
    initialValue: FabLayoutValue,
    private val animationSpec: AnimationSpec<Float> = tween(FAB_ANIMATE_TIME),
) {
    val mutatorMutex = MutatorMutex()

    val appearProgress = Animatable(if (initialValue != FabLayoutValue.Hidden) 1f else 0f)
        .apply { updateBounds(0f, 1f) }

    val expandProgress = Animatable(if (initialValue == FabLayoutValue.Expand) 1f else 0f)
        .apply { updateBounds(0f, 1f) }

    private suspend fun downTo(value: FabLayoutValue, priority: MutatePriority) = mutatorMutex.mutate(priority) {
        if (expandProgress.value != 0f) {
            expandProgress.animateTo(0f, animationSpec)
        }
        if (value == FabLayoutValue.Hidden) {
            appearProgress.animateTo(0f, animationSpec)
        }
    }

    private suspend fun upTo(value: FabLayoutValue, priority: MutatePriority) = mutatorMutex.mutate(priority) {
        if (appearProgress.value != 1f) {
            appearProgress.animateTo(1f, animationSpec)
        }
        if (value == FabLayoutValue.Expand) {
            expandProgress.animateTo(1f, animationSpec)
        }
    }

    suspend fun show(priority: MutatePriority = MutatePriority.Default) = upTo(FabLayoutValue.Primary, priority)
    suspend fun hide(priority: MutatePriority = MutatePriority.Default) = downTo(FabLayoutValue.Hidden, priority)
    suspend fun collapse(priority: MutatePriority = MutatePriority.Default) = downTo(FabLayoutValue.Primary, priority)
    suspend fun expand(priority: MutatePriority = MutatePriority.Default) = upTo(FabLayoutValue.Expand, priority)
}

private val fabSyncSchedule = Schedule.linear<Throwable>(100.microseconds)

fun interface FabBuilder {
    fun onClick(icon: UiIcon, autoClose: Boolean, contentDescription: String?, that: suspend () -> Unit)

    fun onClick(icon: UiIcon, that: suspend () -> Unit) = onClick(icon, true, null, that)

    fun onClick(icon: UiIcon, autoClose: Boolean, that: suspend () -> Unit) = onClick(icon, autoClose, null, that)

    fun onClick(icon: UiIcon, contentDescription: String?, that: suspend () -> Unit) = onClick(icon, true, contentDescription, that)

    fun onClick(icon: ImageVector, autoClose: Boolean, contentDescription: String?, that: suspend () -> Unit) = onClick(UiIcon.Vector(icon), autoClose, contentDescription, that)

    fun onClick(icon: ImageVector, that: suspend () -> Unit) = onClick(UiIcon.Vector(icon), true, null, that)

    fun onClick(icon: ImageVector, autoClose: Boolean, that: suspend () -> Unit) = onClick(UiIcon.Vector(icon), autoClose, null, that)

    fun onClick(icon: ImageVector, contentDescription: String?, that: suspend () -> Unit) = onClick(UiIcon.Vector(icon), true, contentDescription, that)

    fun onClick(icon: VariableSymbol, autoClose: Boolean = true, contentDescription: String? = null, that: suspend () -> Unit) = onClick(UiIcon.Symbol(icon), autoClose, contentDescription, that)
}

@Composable
context(_: CoroutineScope)
fun FabLayout(
    hidden: Boolean,
    expanded: Boolean,
    onExpandChanged: (Boolean) -> Unit,
    autoCancel: Boolean,
    fabBuilder: FabBuilder.() -> Unit,
) {
    val updatedHidden by rememberUpdatedState(hidden)
    val updatedExpanded by rememberUpdatedState(expanded)
    val updatedOnExpandChanged = rememberUpdatedState(onExpandChanged)
    val expansionActive = fabExpansionActive(updatedHidden, updatedExpanded)
    val newState = when {
        updatedHidden -> FabLayoutValue.Hidden
        expansionActive -> FabLayoutValue.Expand
        else -> FabLayoutValue.Primary
    }
    val state = rememberFabLayoutState(newState)
    LaunchedEffect(newState) {
        fabSyncSchedule.retry {
            when (newState) {
                FabLayoutValue.Expand -> state.expand()
                FabLayoutValue.Hidden -> state.hide()
                FabLayoutValue.Primary -> {
                    state.collapse()
                    state.show()
                }
            }
        }
    }
    val builder by rememberUpdatedState(fabBuilder)

    val secondaryFab by asyncState(
        produce = { buildFab(builder) },
        transform = { onEachLatest { state.collapse(MutatePriority.PreventUserInput) } },
    )

    val density = LocalDensity.current
    val interval = remember(density) { with(density) { FabInterval.roundToPx() } }
    val padding = remember(density) { with(density) { FabPadding.roundToPx() } }

    if (expansionActive && autoCancel) {
        Spacer(
            modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                detectTapGestures { updatedOnExpandChanged.value(false) }
            },
        )
    }

    val animatedProgress by state.expandProgress.asState()
    val appearState by state.appearProgress.asState()
    PredictiveBackHandler(expansionActive) { flow ->
        try {
            state.mutatorMutex.mutate(MutatePriority.UserInput) {
                flow.collect {
                    val eased = PredictiveBackEasing.transform(it.progress)
                    state.expandProgress.snapTo(1 - eased)
                }
            }
            updatedOnExpandChanged.value(false)
        } catch (_: CancellationException) {
            launch { state.expand() }
        }
    }
    Box(
        modifier = Modifier.fillMaxSize().navigationBarsPadding().snackBarPadding(),
        contentAlignment = Alignment.BottomEnd,
    ) {
        // alpha=0 的 FAB 仍会拦截点击，等展开开始后再加入组合。
        if (expansionActive && !state.appearProgress.isRunning && animatedProgress > 0f) {
            Box(
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = animatedProgress },
                contentAlignment = Alignment.BottomEnd,
            ) {
                with(secondaryFab) {
                    forEachIndexed { index, fab ->
                        FloatingActionButton(
                            onClick = {
                                launch(Dispatchers.Default) {
                                    fab.action()
                                    // onExpandChanged 会写 Compose state，必须回主线程
                                    if (fab.autoClose) withContext(Dispatchers.Main.immediate) { updatedOnExpandChanged.value(false) }
                                }
                            },
                            minWidth = 40.dp,
                            minHeight = 40.dp,
                            containerColor = MiuixTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.padding(20.dp).offset {
                                val distance = lerp(0, interval * (size - index) + padding, animatedProgress)
                                IntOffset(0, -distance)
                            },
                        ) {
                            UiIconRenderer(icon = fab.icon, contentDescription = fab.contentDescription)
                        }
                    }
                }
            }
        }
        if (fabPrimaryVisible(updatedHidden, appearState)) {
            FloatingActionButton(
                onClick = { updatedOnExpandChanged.value(!updatedExpanded) },
                containerColor = MiuixTheme.colorScheme.primary,
                modifier = Modifier.padding(16.dp).graphicsLayer {
                    rotationZ = lerp(-90f, 0f, appearState)
                    scaleX = appearState
                    scaleY = appearState
                },
            ) {
                MiuixSymbolIcon(
                    symbol = MiuixIcons.Symbol.Close1,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onPrimary,
                    modifier = Modifier.graphicsLayer {
                        rotationZ = lerp(-135f, 0f, animatedProgress)
                    },
                )
            }
        }
    }
}

private class SecondaryFab(
    val icon: UiIcon,
    val autoClose: Boolean,
    val contentDescription: String?,
    val action: suspend () -> Unit,
)

private fun buildFab(builder: FabBuilder.() -> Unit) = buildList {
    builder { icon, autoClose, contentDescription, action ->
        add(SecondaryFab(icon, autoClose, contentDescription, action))
    }
}

private val FabInterval = 56.dp // Small FAB height + 16 dp
private val FabPadding = 8.dp // (FAB height - small FAB height) / 2
const val FAB_ANIMATE_TIME = 300
