package app.cuttle.core.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Base 4dp / 8dp spacing rhythm used strictly across every screen.
 */
object CuttleSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

/**
 * Locked corner-radius scale (shape lock):
 * - Badges & progress tracks: 6dp
 * - Thumbnails & inputs: 12dp
 * - Cards & rows: 16dp
 * - Preference groups & containers: 20dp
 * - Bottom sheets & dialogs: 28dp
 * - Primary actions & search pill: CircleShape
 */
object CuttleRadius {
    val Badge = RoundedCornerShape(6.dp)
    val Thumbnail = RoundedCornerShape(12.dp)
    val Input = RoundedCornerShape(12.dp)
    val Card = RoundedCornerShape(16.dp)
    val Group = RoundedCornerShape(20.dp)
    val Sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val Dialog = RoundedCornerShape(28.dp)
    val Pill = CircleShape
}

val CuttleShapes = Shapes(
    extraSmall = CuttleRadius.Badge,
    small = CuttleRadius.Thumbnail,
    medium = CuttleRadius.Card,
    large = CuttleRadius.Group,
    extraLarge = CuttleRadius.Dialog,
)
