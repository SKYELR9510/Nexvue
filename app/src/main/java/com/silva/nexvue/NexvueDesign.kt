package com.silva.nexvue

import androidx.annotation.RawRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest

internal val Ink = Color(0xFF151717)
internal val Panel = Color(0xFF222626)
internal val Raised = Color(0xFF2D3131)
internal val Border = Color(0xFF3E4444)
internal val Lime = Color(0xFFD3FA42)
internal val Muted = Color(0xFFB8BCB7)
internal val Paper = Color(0xFFF7F6F0)
internal val OnAccent = Color(0xFF101612)
internal val Active = Color(0xFF2D3824)
internal val NexvueColors = darkColorScheme(
    primary = Lime, onPrimary = OnAccent, background = Ink,
    surface = Panel, surfaceVariant = Raised, outline = Border,
    onBackground = Paper, onSurface = Paper, onSurfaceVariant = Muted,
    error = Color(0xFFFFB4AC),
)

@Composable
internal fun FigmaIcon(
    @RawRes asset: Int,
    description: String?,
    size: Dp = 22.dp,
    tint: Color? = null,
) {
    val context = LocalContext.current
    val request = remember(context, asset) {
        ImageRequest.Builder(context)
            .data(asset)
            .decoderFactory(SvgDecoder.Factory())
            .build()
    }
    AsyncImage(request, description, Modifier.size(size), contentScale = ContentScale.Fit,
        colorFilter = tint?.let { ColorFilter.tint(it) })
}

@Composable
internal fun RoundControl(
    @RawRes asset: Int,
    description: String,
    onClick: () -> Unit,
    size: Dp = 44.dp,
    background: Color = Raised,
) {
    IconButton(
        onClick = onClick, modifier = Modifier.size(size).clip(CircleShape).background(background),
    ) { FigmaIcon(asset, description) }
}

@Composable
internal fun NexvueBrand(modifier: Modifier = Modifier, compact: Boolean = false) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        val size = if (compact) 25.dp else 40.dp
        Image(painterResource(R.drawable.nexvue_neon), null, Modifier.size(size))
        Text("Nexvue", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
            fontSize = if (compact) 22.sp else 34.sp, maxLines = 1)
    }
}

@Composable
internal fun SectionTitle(title: String) {
    Text(title, fontSize = 32.sp, lineHeight = 37.sp, letterSpacing = (-0.9).sp,
        fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 14.dp, bottom = 12.dp))
}

@Composable
internal fun Subheading(title: String) {
    Text(title, fontFamily = FontFamily.Serif, fontSize = 24.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
}

@Composable
internal fun NexvueChip(title: String, selected: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.height(36.dp).clip(CircleShape).background(if (selected) Lime else Ink)
            .border(1.dp, if (selected) Lime else Border, CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium,
            color = if (selected) OnAccent else Paper, maxLines = 1)
    }
}

@Composable
internal fun DetailRow(
    @RawRes icon: Int,
    title: String,
    detail: String? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(Raised),
            contentAlignment = Alignment.Center) { FigmaIcon(icon, null) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail != null) Text(detail, color = Muted, style = MaterialTheme.typography.bodySmall,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FigmaIcon(R.raw.nexvue_chevron, null, 18.dp)
    }
}
