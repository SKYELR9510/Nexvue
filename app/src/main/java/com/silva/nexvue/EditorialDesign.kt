package com.silva.nexvue

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.silva.nexvue.data.MusicFilter

internal data class EditorialPick(val title: String, val subtitle: String, val image: Int, val query: String)

internal val editorialPicks = listOf(
    EditorialPick("Atardeceres en Lima", "Indie y canciones para bajar el ritmo", R.drawable.nexvue_coast, "indie peruano chill atardecer"),
    EditorialPick("Ritmo latino", "Cumbia, salsa y pop latino", R.drawable.nexvue_cumbia, "fiesta latina salsa cumbia éxitos"),
    EditorialPick("Ruta nocturna", "Música para escuchar con calma", R.drawable.nexvue_night, "música relajante nocturna indie soul"),
)

@Composable
internal fun EditorialTile(pick: EditorialPick, modifier: Modifier, action: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(15.dp)).background(Panel).clickable(onClick = action),
    ) {
        Image(painterResource(pick.image), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(.16f to Color.Transparent, 1f to Ink.copy(alpha = .96f))))
        Text(pick.title, Modifier.align(Alignment.BottomStart).padding(11.dp),
            fontFamily = FontFamily.Serif, fontSize = 21.sp, fontWeight = FontWeight.Bold,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun EditorialMixes(open: (String, MusicFilter) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(listOf(editorialPicks[2], editorialPicks[0], editorialPicks[1])) { item ->
            EditorialTile(item, Modifier.width(156.dp).height(108.dp)) { open(item.query, MusicFilter.PLAYLISTS) }
        }
    }
}

@Composable
internal fun EditorialCollectionHero(
    title: String,
    artwork: String?,
    kind: MusicFilter,
    caption: String,
    back: () -> Unit,
    play: (() -> Unit)? = null,
    shuffle: (() -> Unit)? = null,
) {
    if (kind == MusicFilter.ALBUMS) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
                NexvueBrand(compact = true)
            }
            Artwork(artwork, Modifier.size(156.dp), radius = 16)
            Text(title, Modifier.padding(top = 9.dp), fontFamily = FontFamily.Serif, fontSize = 32.sp,
                lineHeight = 35.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(caption, color = Muted, fontSize = 13.sp)
            if (play != null) Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.padding(top = 11.dp)) {
                Button(onClick = play) { Text("Reproducir") }
                if (shuffle != null) OutlinedButton(onClick = shuffle) { Text("Aleatorio", color = Paper) }
            }
        }
        return
    }
    Box(Modifier.fillMaxWidth().height(195.dp).clip(RoundedCornerShape(17.dp)).background(Panel)) {
        Artwork(artwork, Modifier.fillMaxSize(), radius = 17)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Ink.copy(alpha = .55f), .32f to Color.Transparent, 1f to Ink.copy(alpha = .97f),
        )))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
            NexvueBrand(compact = true)
        }
        Row(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, fontFamily = FontFamily.Serif, fontSize = 31.sp, lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(caption, color = Paper, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (play != null) IconButton(onClick = play, modifier = Modifier.size(49.dp).background(Lime,CircleShape)) {
                Icon(Icons.Default.PlayArrow, "Reproducir", tint = OnAccent)
            }
        }
    }
}
