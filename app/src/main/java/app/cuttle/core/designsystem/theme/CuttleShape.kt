package app.cuttle.core.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object CuttleBorderWidth {
    /** Standard crisp Aquatic Pop-Art stroke across cards, chips, docks, and BubbleButtons. */
    val Crisp = 1.5.dp
    val Emphasis = 2.dp
    val Hairline = 1.dp
}

object CuttleSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val dockBottomMargin = 16.dp
    val dockHeight = 68.dp
}

object CuttleShapeTokens {
    val Pill = CircleShape
    val Chip = RoundedCornerShape(12.dp)
    val Card = RoundedCornerShape(20.dp)
    val FloatingDock = RoundedCornerShape(28.dp)
    val Sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val Dialog = RoundedCornerShape(24.dp)
}

val CuttleShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)
