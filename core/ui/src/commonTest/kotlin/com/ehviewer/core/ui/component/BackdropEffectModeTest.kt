package com.ehviewer.core.ui.component

import kotlin.test.Test
import kotlin.test.assertEquals

class BackdropEffectModeTest {
    @Test
    fun `without backdrop selects solid rendering even when shaders are supported`() {
        assertEquals(
            BackdropEffectMode.Solid,
            resolveBackdropEffectMode(hasBackdrop = false, supportsRuntimeShader = true),
        )
    }

    @Test
    fun `without backdrop selects solid rendering when shaders are unsupported`() {
        assertEquals(
            BackdropEffectMode.Solid,
            resolveBackdropEffectMode(hasBackdrop = false, supportsRuntimeShader = false),
        )
    }

    @Test
    fun `backdrop without runtime shaders selects solid rendering`() {
        assertEquals(
            BackdropEffectMode.Solid,
            resolveBackdropEffectMode(hasBackdrop = true, supportsRuntimeShader = false),
        )
    }

    @Test
    fun `backdrop with runtime shaders selects liquid glass rendering`() {
        assertEquals(
            BackdropEffectMode.LiquidGlass,
            resolveBackdropEffectMode(hasBackdrop = true, supportsRuntimeShader = true),
        )
    }

    @Test
    fun `blur preference selects blur when shaders are supported`() {
        assertEquals(
            BackdropEffectMode.Blur,
            resolveBackdropEffectMode(
                hasBackdrop = true,
                supportsRuntimeShader = true,
                preference = BackdropEffectPreference.Blur,
            ),
        )
    }

    @Test
    fun `liquid glass preference degrades to solid when shaders are unsupported`() {
        assertEquals(
            BackdropEffectMode.Solid,
            resolveBackdropEffectMode(
                hasBackdrop = true,
                supportsRuntimeShader = false,
                preference = BackdropEffectPreference.LiquidGlass,
            ),
        )
    }

    @Test
    fun `blur preference degrades to solid when shaders are unsupported`() {
        assertEquals(
            BackdropEffectMode.Solid,
            resolveBackdropEffectMode(
                hasBackdrop = true,
                supportsRuntimeShader = false,
                preference = BackdropEffectPreference.Blur,
            ),
        )
    }

    @Test
    fun `none preference selects solid when shader is available`() {
        assertEquals(
            BackdropEffectMode.Solid,
            resolveBackdropEffectMode(
                hasBackdrop = true,
                supportsRuntimeShader = true,
                preference = BackdropEffectPreference.None,
            ),
        )
    }
}
