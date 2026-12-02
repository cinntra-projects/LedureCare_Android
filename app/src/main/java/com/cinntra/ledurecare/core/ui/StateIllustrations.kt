package com.cinntra.ledurecare.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinntra.ledurecare.ui.theme.ErrorRed
import com.cinntra.ledurecare.ui.theme.Green500
import com.cinntra.ledurecare.ui.theme.GreenMint
import com.cinntra.ledurecare.ui.theme.Ink
import com.cinntra.ledurecare.ui.theme.Muted
import com.cinntra.ledurecare.ui.theme.PlanGreen

/** The pictures the app shows instead of a sentence when there is nothing to show or something is wrong. */
enum class StateKind { Empty, NoInternet, SessionExpired }

/**
 * An illustration drawn in code (so it is sharp at any size and needs no image file) in the app's green:
 * a folder with a magnifier for "no data found", a crossed-out wifi sign for "no internet", and a padlock with a
 * clock for "session expired".
 */
@Composable
fun StateIllustration(kind: StateKind, description: String, modifier: Modifier = Modifier, size: Dp = 150.dp) {
    Canvas(modifier.size(size).semantics { contentDescription = description }) {
        val s = this.size.minDimension
        drawCircle(GreenMint, radius = s / 2)
        when (kind) {
            StateKind.Empty -> drawEmpty(s)
            StateKind.NoInternet -> drawNoInternet(s)
            StateKind.SessionExpired -> drawSessionExpired(s)
        }
    }
}

/** An illustration with one short line under it, centred; the line is the picture's caption, not an explanation. */
@Composable
fun StatePicture(kind: StateKind, caption: String, modifier: Modifier = Modifier, content: @Composable () -> Unit = {}) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StateIllustration(kind, caption)
        Text(caption, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink, textAlign = TextAlign.Center)
        content()
    }
}

private fun DrawScope.at(s: Float, x: Float, y: Float) = Offset(s * x, s * y)

/** A folder holding nothing, with a magnifier that found nothing. */
private fun DrawScope.drawEmpty(s: Float) {
    // Folder: back with its tab, then the front.
    drawRoundRect(PlanGreen.copy(alpha = 0.9f), at(s, 0.2f, 0.26f), Size(s * 0.24f, s * 0.14f), CornerRadius(s * 0.04f))
    drawRoundRect(PlanGreen, at(s, 0.2f, 0.34f), Size(s * 0.6f, s * 0.38f), CornerRadius(s * 0.05f))
    drawRoundRect(Green500, at(s, 0.2f, 0.42f), Size(s * 0.6f, s * 0.32f), CornerRadius(s * 0.05f))
    // Magnifier.
    val lens = at(s, 0.64f, 0.6f)
    drawLine(Ink, at(s, 0.73f, 0.7f), at(s, 0.84f, 0.82f), strokeWidth = s * 0.055f, cap = StrokeCap.Round)
    drawCircle(Color.White.copy(alpha = 0.92f), radius = s * 0.13f, center = lens)
    drawCircle(Ink, radius = s * 0.13f, center = lens, style = Stroke(s * 0.035f))
    // A few sparks.
    drawCircle(Green500.copy(alpha = 0.6f), s * 0.02f, at(s, 0.18f, 0.2f))
    drawCircle(Green500.copy(alpha = 0.6f), s * 0.015f, at(s, 0.84f, 0.26f))
    drawCircle(Green500.copy(alpha = 0.6f), s * 0.012f, at(s, 0.3f, 0.86f))
}

/** A wifi sign with a red line through it. */
private fun DrawScope.drawNoInternet(s: Float) {
    val base = at(s, 0.5f, 0.68f)
    val width = s * 0.06f
    listOf(0.36f, 0.25f, 0.14f).forEach { radius ->
        val r = s * radius
        drawArc(
            color = Muted,
            startAngle = 225f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(base.x - r, base.y - r),
            size = Size(r * 2, r * 2),
            style = Stroke(width, cap = StrokeCap.Round),
        )
    }
    drawCircle(Muted, s * 0.045f, base)
    // The slash, with a pale edge so it stays readable over the arcs.
    drawLine(Color.White, at(s, 0.27f, 0.27f), at(s, 0.73f, 0.76f), strokeWidth = s * 0.12f, cap = StrokeCap.Round)
    drawLine(ErrorRed, at(s, 0.27f, 0.27f), at(s, 0.73f, 0.76f), strokeWidth = s * 0.06f, cap = StrokeCap.Round)
}

/** A padlock with a small clock badge. */
private fun DrawScope.drawSessionExpired(s: Float) {
    val shackleCenter = at(s, 0.46f, 0.46f)
    drawArc(
        color = Ink,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(shackleCenter.x - s * 0.11f, shackleCenter.y - s * 0.11f),
        size = Size(s * 0.22f, s * 0.22f),
        style = Stroke(s * 0.05f, cap = StrokeCap.Round),
    )
    drawRoundRect(PlanGreen, at(s, 0.3f, 0.46f), Size(s * 0.32f, s * 0.28f), CornerRadius(s * 0.05f))
    drawCircle(Color.White, s * 0.035f, at(s, 0.46f, 0.58f))
    drawRoundRect(Color.White, at(s, 0.447f, 0.58f), Size(s * 0.026f, s * 0.08f), CornerRadius(s * 0.012f))
    // Clock badge.
    val clock = at(s, 0.7f, 0.3f)
    drawCircle(Color.White, s * 0.15f, clock)
    drawCircle(ErrorRed, s * 0.15f, clock, style = Stroke(s * 0.035f))
    drawLine(ErrorRed, clock, Offset(clock.x, clock.y - s * 0.09f), strokeWidth = s * 0.03f, cap = StrokeCap.Round)
    drawLine(ErrorRed, clock, Offset(clock.x + s * 0.07f, clock.y + s * 0.03f), strokeWidth = s * 0.03f, cap = StrokeCap.Round)
}
