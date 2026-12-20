package com.ehviewer.core.ui.component

enum class BackdropEffectPreference {
    Automatic,
    LiquidGlass,
    Blur,
    None,
}

enum class BackdropEffectMode {
    LiquidGlass,
    Blur,
    Solid,
}

fun resolveBackdropEffectMode(
    hasBackdrop: Boolean,
    supportsRuntimeShader: Boolean,
    preference: BackdropEffectPreference = BackdropEffectPreference.Automatic,
): BackdropEffectMode {
    if (!hasBackdrop || !supportsRuntimeShader) return BackdropEffectMode.Solid
    return when (preference) {
        BackdropEffectPreference.Automatic, BackdropEffectPreference.LiquidGlass -> BackdropEffectMode.LiquidGlass
        BackdropEffectPreference.Blur -> BackdropEffectMode.Blur
        BackdropEffectPreference.None -> BackdropEffectMode.Solid
    }
}
