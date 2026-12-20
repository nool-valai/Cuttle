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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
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
import app.cuttle.core.designsystem.theme.CuttleTheme

private const val SUBTLE_GLASS_AGSL = """
    uniform float2 uSize;
    uniform float4 uTint;
    uniform float4 uHighlight;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(uSize, float2(1.0));
        float topWash = pow(clamp(1.0 - uv.y * 3.0, 0.0, 1.0), 2.5) * 0.12;
        float3 rgb = mix(uTint.rgb, uHighlight.rgb, topWash);
        float alpha = clamp(uTint.a + topWash * 0.08, 0.0, 1.0);
        return half4(clamp(rgb, 0.0, 1.0) * alpha, alpha);
    }
"""

/**
 * Restrained optional frosted surface for modal sheets on API 33+ high-tier devices.
 *
 * Uses Material 3 tonal surface container colors with a subtle hairline separator so
 * foreground typography and controls always retain full WCAG contrast.
 */
@Composable
fun TransatlanticSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    blurRadiusDp: Dp = CuttleTheme.device.recommendedBlurRadiusDp.dp,
    backdropLayer: GraphicsLayer? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val tier = CuttleTheme.tier
    val useAgsl = tier.supportsAgslGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val density = LocalDensity.current
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val hairlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

    var positionInRoot by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords -> positionInRoot = coords.positionInRoot() }
            .clip(shape),
    ) {
        if (useAgsl && backdropLayer != null && blurRadiusDp > 0.dp) {
            val blurPx = with(density) { blurRadiusDp.toPx() }
            val composeBlurEffect = remember(blurPx) { createBackdropBlurEffect(blurPx) }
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

        if (useAgsl) {
            SubtleGlassOverlay(
                modifier = Modifier.matchParentSize(),
                tint = surfaceColor.copy(alpha = if (backdropLayer != null) 0.88f else 0.96f),
                highlight = MaterialTheme.colorScheme.surfaceContainerLowest,
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(surfaceColor),
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .border(BorderStroke(0.5.dp, hairlineColor), shape),
        )

        content()
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createBackdropBlurEffect(radiusPx: Float) =
    RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
        .asComposeRenderEffect()

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun SubtleGlassOverlay(
    modifier: Modifier,
    tint: Color,
    highlight: Color,
) {
    val shader = remember { RuntimeShader(SUBTLE_GLASS_AGSL) }
    val shaderBrush = remember(shader) { ShaderBrush(shader) }

    Box(
        modifier = modifier.drawWithCache {
            shader.setFloatUniform("uSize", size.width, size.height)
            shader.setFloatUniform("uTint", tint.red, tint.green, tint.blue, tint.alpha)
            shader.setFloatUniform("uHighlight", highlight.red, highlight.green, highlight.blue, highlight.alpha)
            onDrawBehind {
                drawRect(brush = shaderBrush)
            }
        },
    )
}
