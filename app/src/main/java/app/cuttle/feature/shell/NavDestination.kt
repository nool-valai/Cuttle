package app.cuttle.feature.shell

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class NavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    QUEUE("queue", "Queue", Icons.Outlined.Download),
    PLAYLISTS("playlists", "Playlists", Icons.AutoMirrored.Outlined.PlaylistPlay),
    HISTORY("history", "History", Icons.Outlined.History),
    SETTINGS("settings", "Settings", Icons.Outlined.Settings),
}
