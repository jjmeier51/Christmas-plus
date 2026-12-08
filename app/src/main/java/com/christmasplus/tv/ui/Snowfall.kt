package com.christmasplus.tv.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.sin
import kotlin.random.Random

private class Flake(rnd: Random) {
    val x0 = rnd.nextFloat()
    val y0 = rnd.nextFloat() * 1.1f
    val speed = 0.025f + rnd.nextFloat() * 0.05f      // screen heights per second
    val radius = 1.2f + rnd.nextFloat() * 2.8f        // dp
    val sway = 0.004f + rnd.nextFloat() * 0.012f
    val swayFreq = 0.4f + rnd.nextFloat() * 0.9f
    val phase = rnd.nextFloat() * 6.28f
    val alpha = 0.25f + rnd.nextFloat() * 0.55f
}

/**
 * Gentle falling snow drawn on a single Canvas. Only the draw phase re-runs each frame,
 * so it stays light enough for a Fire TV Stick. [animate] = false draws still snow (screenshots).
 */
@Composable
fun Snowfall(modifier: Modifier = Modifier, flakeCount: Int = 60, animate: Boolean = true) {
    val flakes = remember { val r = Random(25); List(flakeCount) { Flake(r) } }
    var time by remember { mutableFloatStateOf(3f) }
    if (animate) LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now -> time = 3f + (now - start) / 1_000_000_000f }
        }
    }
    Canvas(modifier) {
        val t = time
        for (f in flakes) {
            val y = ((f.y0 + t * f.speed) % 1.1f) - 0.05f
            val xRaw = f.x0 + sin(t * f.swayFreq + f.phase) * f.sway
            val x = ((xRaw % 1f) + 1f) % 1f
            drawCircle(
                color = Color.White.copy(alpha = f.alpha),
                radius = f.radius * density,
                center = Offset(x * size.width, y * size.height),
            )
        }
    }
}
