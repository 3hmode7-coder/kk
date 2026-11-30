package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BookmarkEntity
import com.example.data.HistoryEntity
import com.example.engine.SessionStats
import com.example.engine.VpnRuntimeState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.PrivateViolet

/**
 * Clean, distraction-free Home Screen canvas that showcases the user's selected
 * browser wallpaper without app logos or suggested links/cards.
 */
@Composable
fun StartPage(
    isPrivateTab: Boolean,
    bookmarks: List<BookmarkEntity> = emptyList(),
    recentHistory: List<HistoryEntity> = emptyList(),
    sessionStats: SessionStats = SessionStats(),
    vpnState: VpnRuntimeState = VpnRuntimeState(),
    trackerShieldEnabled: Boolean = true,
    onNavigateUrl: (String) -> Unit = {},
    onOpenDevTools: () -> Unit = {},
    onOpenApiComposer: () -> Unit = {},
    onOpenVpn: () -> Unit = {},
    onOpenWallpaper: () -> Unit = {},
    onOpenBookmarks: () -> Unit = {},
    onScanQr: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("start_page_minimal"),
        contentAlignment = Alignment.TopCenter
    ) {
        if (isPrivateTab) {
            GlassSurface(
                shape = RoundedCornerShape(50),
                accentColor = PrivateViolet,
                elevated = false,
                modifier = Modifier.padding(top = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VisibilityOff,
                        contentDescription = null,
                        tint = PrivateViolet,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.startPageTitlePrivate,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
