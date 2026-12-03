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
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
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
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier.background(Panel, shape).pressable(shape, pressedScale = .965f, onClick = action),
    ) {
        Image(painterResource(pick.image), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            .25f to Color.Transparent, .7f to Ink.copy(alpha = .55f), 1f to Ink.copy(alpha = .92f))))
        Text(pick.title, Modifier.align(Alignment.BottomStart).padding(12.dp),
            fontFamily = DisplayFont, fontSize = 18.sp, lineHeight = 22.sp, letterSpacing = (-0.4).sp,
            fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
            Artwork(artwork, Modifier.padding(top = 4.dp).size(220.dp)
                .shadow(24.dp, RoundedCornerShape(12.dp), ambientColor = Color.Black, spotColor = Color.Black), radius = 12)
            Text(title, Modifier.padding(top = 16.dp, start = 12.dp, end = 12.dp), fontFamily = DisplayFont, fontSize = 24.sp,
                lineHeight = 29.sp, letterSpacing = (-0.6).sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(caption, color = Accent, fontSize = 17.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.3).sp)
            if (play != null) Row(horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp)) {
                HeroButton("Reproducir", Icons.Default.PlayArrow, Modifier.weight(1f), play)
                if (shuffle != null) HeroButton("Aleatorio", Icons.Outlined.Shuffle, Modifier.weight(1f), shuffle)
            }
        }
        return
    }
    Box(Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(16.dp)).background(Panel)) {
        Artwork(artwork, Modifier.fillMaxSize(), radius = 16)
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
                Eyebrow(if (kind == MusicFilter.ARTISTS) "Artista" else "Lista", Paper.copy(alpha = .8f))
                Text(title, fontFamily = DisplayFont, fontSize = 30.sp, lineHeight = 34.sp, letterSpacing = (-0.9).sp,
                    fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(caption, color = Paper.copy(alpha = .84f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (play != null) RoundControl(R.raw.nexvue_play_accent, "Reproducir", play, 52.dp, Accent)
        }
    }
}

/** Botón ancho translúcido con texto en acento, como los de cabecera de álbum en Apple Music. */
@Composable
internal fun HeroButton(title: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier.height(48.dp).glass(shape).pressable(shape, pressedScale = .96f, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = Accent)
        Text(title, Modifier.padding(start = 7.dp), color = Accent, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}
