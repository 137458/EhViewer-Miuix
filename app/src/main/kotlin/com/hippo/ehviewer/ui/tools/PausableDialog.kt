package com.hippo.ehviewer.ui.tools

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.gestures.draggable2D
import androidx.compose.foundation.gestures.rememberDraggable2DState
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import com.ehviewer.core.ui.component.UiIcon
import com.ehviewer.core.ui.component.UiIconRenderer
import com.ehviewer.core.util.unreachable
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

fun lerp(start: IntOffset, stop: IntOffset, fraction: Float) = IntOffset(
    lerp(start.x, stop.x, fraction),
    lerp(start.y, stop.y, fraction),
)

object OffsetSerializer : KSerializer<Offset> {
    override val descriptor = PrimitiveSerialDescriptor("Offset", PrimitiveKind.LONG)
    override fun deserialize(decoder: Decoder) = Offset(decoder.decodeLong())
    override fun serialize(encoder: Encoder, value: Offset) = encoder.encodeLong(value.packedValue)
}

@Composable
fun BoxScope.PausableAlertDialog(
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    idleIcon: UiIcon,
) {
    val scope = rememberCoroutineScope()
    val mutex = remember { MutatorMutex() }
    var showDialog by remember { mutableStateOf(true) }
    WindowDialog(
        show = showDialog,
        onDismissRequest = { showDialog = false },
    ) {
        androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxWidth()) {
            androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                title()
            }
            text()
            androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
            ) {
                androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) { dismissButton() }
                androidx.compose.foundation.layout.Spacer(Modifier.width(16.dp))
                androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) { confirmButton() }
            }
        }
    }
    val fraction by animateFloatAsState(if (showDialog) 0f else 1f)
    val (viewportW, viewportH) = LocalWindowInfo.current.containerSize.toSize()
    val density = LocalDensity.current
    val (buttonW, buttonH) = with(density) { 40.dp.toPx() to 40.dp.toPx() }
    val safeContent = WindowInsets.safeContent
    val layoutDirection = LocalLayoutDirection.current
    val safe = Rect(
        left = (buttonW - viewportW) / 2 + safeContent.getLeft(density, layoutDirection),
        top = (buttonH - viewportH) / 2 + safeContent.getTop(density),
        right = (viewportW - buttonW) / 2 - safeContent.getRight(density, layoutDirection),
        bottom = (viewportH - buttonH) / 2 - safeContent.getBottom(density),
    )

    // Disappear at screen center
    val disappear = safe.center.round()
    var idle by rememberMutableStateInDataStore("DialogBubble", OffsetSerializer) { Offset.Zero }
    LaunchedEffect(Unit) {
        idle = idle.safeOffset(safe)
    }
    val state = rememberDraggable2DState { delta -> idle += delta }
    IconButton(
        onClick = { showDialog = true },
        modifier = Modifier.offset {
            lerp(disappear, idle.round(), fraction)
        }.graphicsLayer {
            alpha = fraction
        }.align(Alignment.Center).draggable2D(
            state = state,
            onDragStopped = { v ->
                val target = idle.safeOffset(safe)
                scope.launch {
                    mutex.mutate {
                        Animatable(idle, Offset.VectorConverter).animateTo(target, initialVelocity = Offset(v.x, v.y)) {
                            idle = value
                        }
                    }
                }
            },
        ),
        backgroundColor = MiuixTheme.colorScheme.surfaceContainerHigh,
        cornerRadius = 20.dp,
        minWidth = 40.dp,
        minHeight = 40.dp,
    ) {
        UiIconRenderer(icon = idleIcon, contentDescription = null, tint = MiuixTheme.colorScheme.onSurface)
    }
}

fun Offset.safeOffset(edge: Rect): Offset {
    val (x, y) = this
    val (l, t, r, b) = edge
    // 窗口极小时安全区可能退化成一条线或一个点，此时任何方向都无法夹取，统一回到中心
    if (r <= l || b <= t) return edge.center
    val dl = x - l
    val dr = r - x
    val dt = y - t
    val db = b - y
    return when (minOf(dl, dr, dt, db)) {
        dl -> Offset(l, y)
        dr -> Offset(r, y)
        dt -> Offset(x, t)
        db -> Offset(x, b)
        else -> unreachable()
    }
}
