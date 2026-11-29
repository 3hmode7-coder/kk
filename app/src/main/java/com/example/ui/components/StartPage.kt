package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BookmarkEntity
import com.example.ui.theme.DevCyan
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.PrivateViolet
import com.example.ui.theme.Status2xx
import com.example.ui.theme.VulpisAmbientCanvas

private data class QuickDevSite(
    val title: String,
    val subtitle: String,
    val url: String,
    val icon: ImageVector,
    val accent: Color
)

private val QUICK_DEV_SITES = listOf(
    QuickDevSite("MDN Web Docs", "توثيق الويب", "https://developer.mozilla.org", Icons.Default.MenuBook, DevCyan),
    QuickDevSite("HTTPBin API", "اختبار الترويسات", "https://httpbin.org/get", Icons.Default.Http, EmberOrange),
    QuickDevSite("JSON API", "اختبار منسق JSON", "https://jsonplaceholder.typicode.com/posts/1", Icons.Default.DataObject, Status2xx),
    QuickDevSite("GitHub", "مستودعات الكود", "https://github.com", Icons.Default.Code, Color(0xFFE2E8F0)),
    QuickDevSite("ويكيبيديا", "موسوعة عربية", "https://ar.wikipedia.org", Icons.Default.Public, Color(0xFF60A5FA)),
    QuickDevSite("Example.com", "فحص خفيف", "https://example.com", Icons.Default.Language, PrivateViolet)
)

@Composable
fun StartPage(
    isPrivateTab: Boolean,
    activeExtensionsCount: Int,
    totalCapturedRequests: Int,
    bookmarks: List<BookmarkEntity>,
    onNavigate: (String) -> Unit,
    onOpenDevTools: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenNetworkLogsScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    VulpisAmbientCanvas(
        isPrivateMode = isPrivateTab,
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    HeroBannerCard(
                        isPrivateTab = isPrivateTab,
                        activeExtensionsCount = activeExtensionsCount,
                        totalCapturedRequests = totalCapturedRequests
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuickStudioActionCard(
                            title = "مراقب الشبكة",
                            subtitle = "تحليل HTTP و TLS",
                            icon = Icons.Default.NetworkCheck,
                            accent = DevCyan,
                            onClick = onOpenDevTools,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("start_open_devtools_card")
                        )
                        QuickStudioActionCard(
                            title = "مدير الإضافات",
                            subtitle = "$activeExtensionsCount إضافات نشطة",
                            icon = Icons.Default.Extension,
                            accent = EmberOrange,
                            onClick = onOpenExtensions,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("start_open_extensions_card")
                        )
                    }
                }

                item {
                    QuickStudioActionCard(
                        title = "سجل اتصالات الشبكة (Room Database)",
                        subtitle = "$totalCapturedRequests طلب محفوظ • رموز الحالة والروابط والطوابع الزمنية",
                        icon = Icons.Default.Storage,
                        accent = Status2xx,
                        onClick = onOpenNetworkLogsScreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_open_network_logs_screen_card")
                    )
                }

                item {
                    Text(
                        text = "بوابات اختبار المطورين",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        QUICK_DEV_SITES.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { site ->
                                    QuickSiteCard(
                                        site = site,
                                        onClick = { onNavigate(site.url) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                if (bookmarks.isNotEmpty()) {
                    item {
                        Text(
                            text = "المفضلة المحفوظة",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(bookmarks, key = { it.id }) { bm ->
                                GlassSurface(
                                    shape = RoundedCornerShape(16.dp),
                                    accentColor = DevCyan,
                                    onClick = { onNavigate(bm.url) },
                                    modifier = Modifier.widthIn(min = 140.dp, max = 200.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = bm.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = bm.url.removePrefix("https://").removePrefix("http://"),
                                            style = MonoSmallStyle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun HeroBannerCard(
    isPrivateTab: Boolean,
    activeExtensionsCount: Int,
    totalCapturedRequests: Int
) {
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.36f),
            if (isPrivateTab) PrivateViolet.copy(alpha = 0.55f) else DevCyan.copy(alpha = 0.45f),
            if (isPrivateTab) PrivateViolet.copy(alpha = 0.25f) else EmberOrange.copy(alpha = 0.45f)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(196.dp)
            .clip(RoundedCornerShape(26.dp))
            .border(width = 1.2.dp, brush = rimBrush, shape = RoundedCornerShape(26.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_vulpis_hero_1795988011214),
            contentDescription = stringResource(R.string.cd_hero_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x440C0E17),
                            Color(0xCC0A0D18)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x88111629))
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.35f),
                                    if (isPrivateTab) PrivateViolet else EmberOrange
                                )
                            ),
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isPrivateTab) Icons.Default.VisibilityOff else Icons.Default.Terminal,
                            contentDescription = null,
                            tint = if (isPrivateTab) Color(0xFFE9D5FF) else Color(0xFFFFC1A6),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isPrivateTab) "جلسة تصفح خاص" else "VULPIS LIQUID GLASS",
                            style = MonoSmallStyle,
                            color = Color.White
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniPill(
                        icon = Icons.Default.Shield,
                        label = "$activeExtensionsCount",
                        tint = Status2xx
                    )
                    StatMiniPill(
                        icon = Icons.Default.NetworkCheck,
                        label = "$totalCapturedRequests",
                        tint = DevCyan
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isPrivateTab) "التصفح الخاص الآمن" else "فولبيس للمطورين",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = if (isPrivateTab) {
                        "لا يتم حفظ سجل التصفح أو ملفات التتبع لهذه الجلسة مع بقاء أدوات الشبكة جاهزة."
                    } else {
                        "واجهة بلورية حديثة مع شريط جانبي ذكي — إضافات مخصصة، تحليل فوري ونسخ لنصوص اتصالات الشبكة."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE2E8F0),
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun StatMiniPill(icon: ImageVector, label: String, tint: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x8A0B0F1E))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            Text(text = label, style = MonoSmallStyle, color = Color.White)
        }
    }
}

@Composable
private fun QuickStudioActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        accentColor = accent,
        elevated = true,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.34f), accent.copy(alpha = 0.10f))
                        )
                    )
                    .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(21.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickSiteCard(
    site: QuickDevSite,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        accentColor = site.accent,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(site.accent.copy(alpha = 0.18f))
                    .border(1.dp, site.accent.copy(alpha = 0.38f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(site.icon, contentDescription = site.title, tint = site.accent, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = site.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = site.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
