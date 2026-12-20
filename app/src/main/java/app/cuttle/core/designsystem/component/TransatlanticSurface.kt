package app.cuttle.core.designsystem.component

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.cuttle.core.designsystem.theme.CuttleBorderWidth
import app.cuttle.core.designsystem.theme.CuttleShapeTokens
import app.cuttle.core.designsystem.theme.CuttleTheme
import app.cuttle.core.device.DeviceTier

/**
 * Lightweight AGSL frosted-glass finish shader for API 33+ high-RAM devices.
 *
 * Adds a restrained micro-grain and soft upper-edge refraction sheen so floating
 * sheets and docks read as frosted sea glass without washing out pop-art legibility.
 * Output is strictly premultiplied RGBA as required by Skia/AGSL.
 */
private const val TRANSATLANTIC_FROST_AGSL = """
    uniform float2 uSize;
    uniform float4 uTint;
    uniform float4 uRim;
    uniform float uGrain;

    float hash(float2 p) {
        return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453123);
    }

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(uSize, float2(1.0));
        // Subtle vertical specular wash near the top edge (simulating thick glass bevel).
        float rimBand = pow(clamp(1.0 - uv.y * 2.6, 0.0, 1.0), 2.2) * 0.28;
        // Restrained crystalline grain so flat gradients never band.
        float noise = (hash(fragCoord) - 0.5) * uGrain;

        float3 rgb = mix(uTint.rgb, uRim.rgb, rimBand) + noise;
        float alpha = clamp(uTint.a + rimBand * uRim.a * 0.35, 0.0, 1.0);
        return half4(clamp(rgb, 0.0, 1.0) * alpha, alpha);
    }
"""

/**
 * Toned-down "Transatlantic View" frosted glass container.
 *
 * Strictly reserved for floating docks and modal sheets — never applied to dense
 * list cards so scrolling stays crisp and minimal.
 *
 * - On [DeviceTier.HIGH_SHADER] (API 33+ high-RAM):
 *   Uses an AGSL [RuntimeShader] frosted finish overlay, plus real-time [RenderEffect]
 *   blur when the parent supplies a captured [backdropLayer].
 * - On [DeviceTier.STANDARD_TRANSLUCENT] (API 26–32 or lower-RAM):
 *   Skips all shader/blur allocation and falls back to a calibrated translucent surface
 *   with a crisp 1.5dp border and hairline top rim.
 */
@Composable
fun TransatlanticSurface(
    modifier: Modifier = Modifier,
    shape: Shape = CuttleShapeTokens.FloatingDock,
    borderWidth: Dp = CuttleBorderWidth.Crisp,
    borderColor: Color = CuttleTheme.colors.border,
    blurRadiusDp: Dp = CuttleTheme.device.recommendedBlurRadiusDp.dp,
    backdropLayer: GraphicsLayer? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val extendedColors = CuttleTheme.colors
    val tier = CuttleTheme.tier
    val useAgsl = tier.supportsAgslGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val density = LocalDensity.current

    var positionInRoot by remember { mutableStateOf(Offset.Zero) }

    val rimBrush = remember(extendedColors.glassRimHighlight) {
        Brush.verticalGradient(
            colors = listOf(
                extendedColors.glassRimHighlight,
                Color.Transparent,
            ),
        )
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                positionInRoot = coords.positionInRoot()
            }
            .clip(shape),
    ) {
        // Layer 1: Optional blurred backdrop capture (only on Tier 1 devices with a supplied layer).
        if (useAgsl && backdropLayer != null && blurRadiusDp > 0.dp) {
            val blurPx = with(density) { blurRadiusDp.toPx() }
            val composeBlurEffect = remember(blurPx) {
                createBackdropBlurEffect(blurPx)
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        clip = true
                        renderEffect = composeBlurEffect
                    }
                    .drawWithCache {
                        onDrawBehind {
                            drawContext.canvas.save()
                            drawContext.canvas.translate(-positionInRoot.x, -positionInRoot.y)
                            drawLayer(backdropLayer)
                            drawContext.canvas.restore()
                        }
                    },
            )
        }

        // Layer 2: Frosted tint — AGSL micro-grain shader on Tier 1, clean translucent fallback on Tier 2.
        if (useAgsl) {
            AgslFrostOverlay(
                modifier = Modifier.matchParentSize(),
                tint = if (backdropLayer != null) {
                    extendedColors.glassShaderTint
                } else {
                    extendedColors.glassFallbackTint.copy(alpha = 0.88f)
                },
                rimColor = extendedColors.glassRimHighlight,
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(extendedColors.glassFallbackTint)
                    .background(rimBrush, alpha = 0.35f),
            )
        }

        // Layer 3: Crisp 1.5dp Aquatic Pop-Art border around the clipped glass frame.
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(BorderStroke(borderWidth, borderColor), shape),
        )

        // Layer 4: Unblurred foreground content (always sharp).
        content()
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createBackdropBlurEffect(radiusPx: Float) =
    RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
        .asComposeRenderEffect()

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun AgslFrostOverlay(
    modifier: Modifier,
    tint: Color,
    rimColor: Color,
) {
    val shader = remember { RuntimeShader(TRANSATLANTIC_FROST_AGSL) }
    val shaderBrush = remember(shader) { ShaderBrush(shader) }

    Box(
        modifier = modifier.drawWithCache {
            shader.setFloatUniform("uSize", size.width, size.height)
            shader.setFloatUniform("uTint", tint.red, tint.green, tint.blue, tint.alpha)
            shader.setFloatUniform("uRim", rimColor.red, rimColor.green, rimColor.blue, rimColor.alpha)
            shader.setFloatUniform("uGrain", 0.022f)
            onDrawBehind {
                drawRect(brush = shaderBrush)
            }
        },
    )
}
