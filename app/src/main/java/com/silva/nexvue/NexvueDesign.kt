package com.silva.nexvue

import androidx.annotation.RawRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest

// Colores según el modo claro u oscuro (ver NexvueTheme). Se leen en cada uso, así siguen al modo.
internal val Ink: Color get() = NexvueTheme.palette.ink
internal val Panel: Color get() = NexvueTheme.palette.panel
internal val Raised: Color get() = NexvueTheme.palette.raised
internal val Border: Color get() = NexvueTheme.palette.border
internal val Accent: Color get() = NexvueTheme.palette.accent
internal val Paper: Color get() = NexvueTheme.palette.paper
internal val Muted: Color get() = NexvueTheme.palette.muted
internal val Faint: Color get() = NexvueTheme.palette.faint
internal val OnAccent: Color get() = NexvueTheme.palette.onAccent
internal val Active: Color get() = NexvueTheme.palette.active
/** Luz del vidrio: blanca en oscuro, sombra en claro. */
internal val GlassLight: Color get() = NexvueTheme.palette.glass

// El reproductor es siempre oscuro (su fondo sale de la portada): estos colores no cambian con el modo.
internal val ArtInk = DarkPalette.ink
internal val ArtPaper = DarkPalette.paper
internal val ArtMuted = DarkPalette.muted
internal val ArtFaint = DarkPalette.faint

// ——— Movimiento ———
/** Salida fuerte para entradas, salidas y respuesta a la pulsación. */
internal val EaseOutStrong = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
/** Movimiento de un elemento que ya está en pantalla. */
internal val EaseInOutStrong = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)
/** Curva de hoja de iOS para el reproductor que sube y baja. */
internal val EaseDrawer = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

/** Tipografía de pantalla: sans en negrita con tracking negativo, como los títulos grandes de iOS. */
internal val DisplayFont: FontFamily = FontFamily.Default

internal fun nexvueColors(dark: Boolean) = (if (dark) DarkPalette else LightPalette).let { p ->
    if (dark) darkColorScheme(
        primary = p.accent, onPrimary = p.onAccent, background = p.ink,
        surface = p.panel, surfaceVariant = p.raised, outline = p.border,
        onBackground = p.paper, onSurface = p.paper, onSurfaceVariant = p.muted,
        surfaceContainerLow = p.panel, surfaceContainer = p.panel, surfaceContainerHigh = p.raised,
        surfaceContainerHighest = p.raised, inverseSurface = p.paper, inverseOnSurface = p.ink,
        error = Color(0xFFFF8A80),
    ) else lightColorScheme(
        primary = p.accent, onPrimary = p.onAccent, background = p.ink,
        surface = p.panel, surfaceVariant = p.raised, outline = p.border,
        onBackground = p.paper, onSurface = p.paper, onSurfaceVariant = p.muted,
        surfaceContainerLow = p.panel, surfaceContainer = p.panel, surfaceContainerHigh = p.raised,
        surfaceContainerHighest = p.raised, inverseSurface = p.paper, inverseOnSurface = p.panel,
        error = Color(0xFFC62828),
    )
}

internal val NexvueTypography = Typography().let { base ->
    base.copy(
        bodyLarge = base.bodyLarge.copy(fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = (-0.2).sp),
        bodyMedium = base.bodyMedium.copy(fontSize = 14.sp, lineHeight = 19.sp, letterSpacing = (-0.1).sp),
        bodySmall = base.bodySmall.copy(fontSize = 13.sp, lineHeight = 17.sp, letterSpacing = 0.sp),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
    )
}

// ——— Vidrio ———

/** Vidrio esmerilado sutil: relleno translúcido, filo superior iluminado y borde de 1 dp. */
internal fun Modifier.glass(
    shape: Shape,
    strength: Float = 1f,
    tint: Color = GlassLight,
): Modifier {
    // Sobre fondo claro el vidrio es una sombra suave en lugar de una luz.
    val onDark = NexvueTheme.dark
    val edge = GlassLight
    return this
        .clip(shape)
        .background(Brush.verticalGradient(listOf(
            tint.copy(alpha = (if (onDark) .11f else .07f) * strength),
            tint.copy(alpha = (if (onDark) .05f else .04f) * strength),
        )))
        .border(1.dp, Brush.verticalGradient(listOf(
            edge.copy(alpha = (if (onDark) .20f else .10f) * strength),
            edge.copy(alpha = (if (onDark) .04f else .05f) * strength),
        )), shape)
}

/** Vidrio oscuro para superficies que flotan sobre contenido (minirreproductor, barra de pestañas). */
internal fun Modifier.darkGlass(shape: Shape, base: Color = Panel): Modifier = this
    .clip(shape)
    .background(Brush.verticalGradient(listOf(base.copy(alpha = .90f), base.copy(alpha = .96f))))
    .border(1.dp, Brush.verticalGradient(listOf(
        GlassLight.copy(alpha = if (NexvueTheme.dark) .16f else .10f), GlassLight.copy(alpha = if (NexvueTheme.dark) .03f else .05f),
    )), shape)

// ——— Estados interactivos ———

/**
 * Pulsación y hover: se hunde levemente al presionar y aclara la superficie al pasar el puntero
 * (ratón, trackpad o lápiz en tabletas y ChromeOS). Sustituye al ripple por un resaltado más sobrio.
 */
internal fun Modifier.pressable(
    shape: Shape = RoundedCornerShape(12.dp),
    enabled: Boolean = true,
    pressedScale: Float = .97f,
    role: Role = Role.Button,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val hovered by source.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        if (pressed && enabled) pressedScale else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "Escala al pulsar",
    )
    val highlight by animateFloatAsState(
        when {
            !enabled -> 0f
            pressed -> .12f
            hovered -> .07f
            else -> 0f
        },
        tween(if (pressed) 60 else 160, easing = if (pressed) EaseOutStrong else FastOutSlowInEasing),
        label = "Resaltado",
    )
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clip(shape)
        .drawWithContent {
            drawContent()
            if (highlight > 0f) drawRect(GlassLight.copy(alpha = highlight))
        }
        .hoverable(source, enabled)
        .clickable(interactionSource = source, indication = null, enabled = enabled, role = role, onClick = onClick)
}

// ——— Skeletons ———

/** Brillo de carga que recorre la forma de izquierda a derecha. */
internal fun Modifier.shimmer(shape: Shape = RoundedCornerShape(8.dp)): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "Carga")
    val progress by transition.animateFloat(
        initialValue = -1f, targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "Brillo de carga",
    )
    this.clip(shape).drawBehind {
        drawRect(SkeletonBase)
        val width = size.width.coerceAtLeast(1f)
        val center = width * progress
        drawRect(Brush.linearGradient(
            listOf(Color.Transparent, SkeletonGlow, Color.Transparent),
            start = Offset(center - width * .45f, 0f),
            end = Offset(center + width * .45f, size.height),
        ))
    }
}

private val SkeletonBase: Color get() = GlassLight.copy(alpha = .06f)
private val SkeletonGlow: Color get() = GlassLight.copy(alpha = .09f)

@Composable
internal fun SkeletonBlock(modifier: Modifier, shape: Shape = RoundedCornerShape(6.dp)) {
    Box(modifier.shimmer(shape))
}

@Composable
internal fun TrackRowSkeleton() {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SkeletonBlock(Modifier.size(46.dp), RoundedCornerShape(8.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            SkeletonBlock(Modifier.fillMaxWidth(.62f).height(13.dp))
            SkeletonBlock(Modifier.fillMaxWidth(.38f).height(11.dp))
        }
    }
}

@Composable
internal fun TileRailSkeleton(round: Boolean = false, count: Int = 3) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(count) {
            Column(
                Modifier.width(140.dp),
                horizontalAlignment = if (round) Alignment.CenterHorizontally else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SkeletonBlock(Modifier.fillMaxWidth().aspectRatio(1f),
                    if (round) CircleShape else RoundedCornerShape(10.dp))
                SkeletonBlock(Modifier.fillMaxWidth(.78f).height(12.dp))
                if (!round) SkeletonBlock(Modifier.fillMaxWidth(.5f).height(10.dp))
            }
        }
    }
}

@Composable
internal fun TrackListSkeleton(rows: Int = 5) {
    Column { repeat(rows) { TrackRowSkeleton() } }
}

// ——— Iconos y controles ———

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
    // Los iconos son de un solo color: toman el del texto (claro u oscuro). Los de reproducir sobre
    // el acento usan el color que contrasta con él.
    val color = tint ?: if (asset == R.raw.nexvue_play_accent || asset == R.raw.nexvue_pause_accent) OnAccent
        else LocalContentColor.current
    AsyncImage(request, description, Modifier.size(size), contentScale = ContentScale.Fit,
        colorFilter = if (asset == R.raw.nexvue_mark) null else ColorFilter.tint(color))
}

@Composable
internal fun RoundControl(
    @RawRes asset: Int,
    description: String,
    onClick: () -> Unit,
    size: Dp = 44.dp,
    background: Color? = null,
    tint: Color? = null,
) {
    val shape = CircleShape
    Box(
        Modifier.size(size)
            .then(if (background == null) Modifier.glass(shape) else Modifier.clip(shape).background(background))
            .pressable(shape, pressedScale = .9f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { FigmaIcon(asset, description, size = (size.value * .46f).coerceIn(18f, 28f).dp, tint = tint) }
}

@Composable
internal fun NexvueBrand(modifier: Modifier = Modifier, compact: Boolean = false) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val size = if (compact) 24.dp else 34.dp
        Image(painterResource(R.drawable.nexvue_neon), null, Modifier.size(size))
        Text("Nexvue", fontFamily = DisplayFont, fontWeight = FontWeight.Bold,
            fontSize = if (compact) 18.sp else 22.sp, letterSpacing = (-0.4).sp, maxLines = 1)
    }
}

/** Título grande (Large Title): 34 sp en negrita, tracking ajustado. */
@Composable
internal fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(title, modifier.padding(top = 10.dp, bottom = 10.dp), style = LargeTitle, maxLines = 1,
        overflow = TextOverflow.Ellipsis)
}

@Composable
internal fun Subheading(title: String, modifier: Modifier = Modifier) {
    Text(title, modifier.padding(top = 14.dp, bottom = 6.dp), style = Headline, maxLines = 1,
        overflow = TextOverflow.Ellipsis)
}

/** Etiqueta superior en versalitas, para dar contexto sobre un título. */
@Composable
internal fun Eyebrow(text: String, color: Color = Muted, modifier: Modifier = Modifier) {
    Text(text.uppercase(), modifier, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

internal val LargeTitle: TextStyle get() = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.ExtraBold,
    fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = (-1.0).sp, color = Paper)
internal val Headline: TextStyle get() = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold,
    fontSize = 22.sp, lineHeight = 27.sp, letterSpacing = (-0.5).sp, color = Paper)

@Composable
internal fun NexvueChip(title: String, selected: Boolean = false, onClick: () -> Unit) {
    val shape = CircleShape
    val fill by animateColorAsState(if (selected) Accent else Color.Transparent, tween(160), label = "Chip")
    val ink by animateColorAsState(if (selected) OnAccent else Paper, tween(160), label = "Texto del chip")
    Box(
        Modifier.height(36.dp).glass(shape, if (selected) 0f else .8f).background(fill, shape)
            .pressable(shape, pressedScale = .95f, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(title, fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = ink, maxLines = 1)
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
        Modifier.fillMaxWidth().pressable(RoundedCornerShape(14.dp), pressedScale = .985f, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(42.dp).glass(RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center) { FigmaIcon(icon, null, 20.dp) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail != null) Text(detail, color = Muted, style = MaterialTheme.typography.bodySmall,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FigmaIcon(R.raw.nexvue_chevron, null, 16.dp, tint = Faint)
    }
}
