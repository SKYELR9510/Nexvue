package com.silva.nexvue

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Cristal líquido: cuerpo transparente y oscuro (deja ver el fondo), luz de color [tint] que se
 * refracta y se acumula en el borde inferior, reflejo especular arriba y un filo de cristal que pasa
 * de blanco a la luz del color. [strength] 0 = discreto (paneles), 1 = botón principal.
 * El color nunca se mezcla con negro (eso lo volvía marrón): solo aparece como luz.
 * Todo se calcula una vez por tamaño y color (drawWithCache), sin capas ni desenfoques costosos.
 */
internal fun Modifier.liquidGlass(shape: Shape, tint: Color, strength: Float = .5f): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = Path().apply { addOutline(outline) }
    val w = size.width
    val h = size.height
    val body = Brush.verticalGradient(
        0f to Color.White.copy(alpha = .10f + .04f * strength),
        .5f to tint.copy(alpha = .05f + .20f * strength),
        1f to Color.Black.copy(alpha = .30f - .12f * strength),
    )
    // Refracción: la luz atraviesa el cristal y se concentra en el borde inferior.
    val caustic = Brush.radialGradient(
        0f to tint.copy(alpha = .26f + .42f * strength),
        .55f to tint.copy(alpha = .08f + .14f * strength),
        1f to Color.Transparent,
        center = Offset(w * .5f, h * 1.05f),
        radius = maxOf(w, h) * .70f,
    )
    // Reflejo especular superior (óvalo suave), como una fuente de luz encima del cristal.
    val specular = Brush.verticalGradient(
        0f to Color.White.copy(alpha = .34f + .14f * strength),
        1f to Color.White.copy(alpha = 0f),
        startY = h * .04f,
        endY = h * .46f,
    )
    // Filo de cristal: blanco donde da la luz, del color de la portada abajo, casi invisible a los lados.
    val rim = Brush.verticalGradient(
        0f to Color.White.copy(alpha = .55f),
        .35f to Color.White.copy(alpha = .10f),
        .7f to tint.copy(alpha = .25f + .35f * strength),
        1f to lerp(tint, Color.White, .18f).copy(alpha = .70f + .30f * strength),
    )
    val rimWidth = 1.1.dp.toPx() + .7.dp.toPx() * strength
    val insetX = w * .16f
    onDrawBehind {
        clipPath(path) {
            drawRect(body)
            drawRect(caustic)
            drawOval(specular, topLeft = Offset(insetX, h * .05f), size = Size(w - insetX * 2, h * .40f))
        }
        drawPath(path, rim, style = Stroke(rimWidth))
    }
}

/**
 * Halo de luz alrededor de una forma: varios trazos cada vez más anchos y tenues con los [colors]
 * en barrido. Da el brillo del borde sin desenfoques (funciona igual en todos los Android).
 */
internal fun Modifier.glowRim(shape: Shape, colors: List<Color>, spread: Dp = 14.dp, intensity: Float = 1f): Modifier =
    drawWithCache {
        val brush = Brush.sweepGradient(colors, center = Offset(size.width / 2, size.height / 2))
        val spreadPx = spread.toPx()
        val layers = 7
        val outlines = (0 until layers).map { i ->
            val grow = spreadPx * i / layers
            val grown = Size(size.width + grow * 2, size.height + grow * 2)
            Triple(grow, Path().apply { addOutline(shape.createOutline(grown, layoutDirection, this@drawWithCache)) }, i)
        }
        val crisp = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
        onDrawBehind {
            outlines.asReversed().forEach { (grow, path, i) ->
                translate(-grow, -grow) {
                    drawPath(path, brush, alpha = intensity * .16f * (1f - i / layers.toFloat()),
                        style = Stroke(spreadPx / layers * 2.2f))
                }
            }
            drawPath(crisp, brush, alpha = intensity, style = Stroke(2.dp.toPx()))
        }
    }

/** Compresión elástica al presionar: se aplasta un poco y rebota al soltar. */
@Composable
private fun rememberSquish(pressed: Boolean): Pair<Float, Float> {
    val spec = spring<Float>(dampingRatio = .42f, stiffness = 520f)
    val x by animateFloatAsState(if (pressed) .93f else 1f, spec, label = "Compresión horizontal")
    val y by animateFloatAsState(if (pressed) .88f else 1f, spec, label = "Compresión vertical")
    return x to y
}

/**
 * Botón de cristal líquido (circular por defecto). [prominent] para la acción principal: cristal más
 * denso y luminoso. [active] marca un modo encendido (aleatorio, repetir) con el tinte de la portada.
 */
@Composable
internal fun GlassButton(
    description: String,
    onClick: () -> Unit,
    size: Dp,
    tint: Color,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    prominent: Boolean = false,
    active: Boolean = false,
    selected: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(pressed) { if (pressed) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    val (sx, sy) = rememberSquish(pressed)
    val strength by animateFloatAsState(
        when {
            prominent -> 1f
            active -> .78f
            else -> .32f
        } + if (pressed) .15f else 0f,
        tween(220), label = "Intensidad del cristal",
    )
    // Halo de color alrededor del botón (no una sombra negra: a través del cristal se veía sucia).
    val halo by animateFloatAsState(
        when {
            prominent -> if (pressed) 1f else .8f
            active -> .45f
            else -> 0f
        },
        tween(260), label = "Halo del botón",
    )
    Box(
        modifier
            .size(size)
            .graphicsLayer { scaleX = sx; scaleY = sy }
            .drawBehind {
                if (halo > 0f) {
                    val radius = this.size.minDimension * .82f
                    drawCircle(Brush.radialGradient(
                        0f to tint.copy(alpha = .42f * halo), .62f to tint.copy(alpha = .14f * halo), 1f to Color.Transparent,
                        center = center, radius = radius,
                    ), radius = radius)
                }
            }
            .liquidGlass(shape, tint, strength)
            .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = description
                if (selected != null) this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/**
 * Selector de cristal líquido (Audio / Video): una gota de cristal se desliza bajo la opción elegida
 * y se estira mientras viaja, como el líquido al moverse.
 */
@Composable
internal fun LiquidSegmented(
    options: List<String>,
    selected: Int,
    tint: Color,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemWidth: Dp = 88.dp,
) {
    val position by animateFloatAsState(selected.toFloat(), spring(dampingRatio = .68f, stiffness = 380f),
        label = "Posición del selector")
    val stretch = 1f + (abs(position - selected) * .35f).coerceAtMost(.35f)
    val capsule = RoundedCornerShape(50)
    Box(
        modifier.height(42.dp).width(itemWidth * options.size + 6.dp)
            .liquidGlass(capsule, tint, .12f).padding(3.dp),
    ) {
        Box(
            Modifier.width(itemWidth).fillMaxHeight()
                .offset { IntOffset((position * itemWidth.toPx()).roundToInt(), 0) }
                .graphicsLayer { scaleX = stretch; scaleY = 1f / (1f + (stretch - 1f) * .5f) }
                .liquidGlass(capsule, tint, .95f),
        )
        Row {
            options.forEachIndexed { index, label ->
                val chosen = index == selected
                val color by animateColorAsState(if (chosen) Paper else Paper.copy(alpha = .62f), tween(220),
                    label = "Texto del selector")
                Box(
                    Modifier.width(itemWidth).fillMaxHeight()
                        .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { onSelect(index) }
                        .semantics { this.selected = chosen },
                    contentAlignment = Alignment.Center,
                ) { Text(label, color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

/**
 * Barra de progreso de cristal: canal translúcido, relleno con los colores de la portada y un tirador
 * de cristal. Toque o arrastre para buscar; también con lectores de pantalla.
 */
@Composable
internal fun GlassProgressBar(
    position: Long,
    duration: Long,
    key: Any,
    theme: ArtworkTheme,
    modifier: Modifier = Modifier,
    seek: (Long) -> Unit,
) {
    var scrub by remember(key) { mutableStateOf<Float?>(null) }
    val enabled = duration > 0
    val played = if (!enabled) 0f else (position.toFloat() / duration).coerceIn(0f, 1f)
    val fraction = scrub ?: played
    val dragging = scrub != null
    val thickness by animateDpAsState(if (dragging) 10.dp else 7.dp, spring(stiffness = Spring.StiffnessMediumLow),
        label = "Grosor de la barra")
    val knob by animateDpAsState(if (dragging) 26.dp else 20.dp, spring(dampingRatio = .55f, stiffness = 500f),
        label = "Tirador")
    Column(modifier.fillMaxWidth()) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(34.dp)
                .pointerInput(duration) {
                    if (duration <= 0) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { scrub = (it.x / size.width).coerceIn(0f, 1f) },
                        onDragEnd = {
                            scrub?.let { seek((duration * it).toLong()) }
                            scrub = null
                        },
                        onDragCancel = { scrub = null },
                    ) { change, _ ->
                        change.consume()
                        scrub = (change.position.x / size.width).coerceIn(0f, 1f)
                    }
                }
                .pointerInput(duration) {
                    if (duration <= 0) return@pointerInput
                    detectTapGestures { seek((duration * (it.x / size.width).coerceIn(0f, 1f)).toLong()) }
                }
                .semantics {
                    contentDescription = "Posición de reproducción"
                    progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                    if (enabled) setProgress { target -> seek((duration * target.coerceIn(0f, 1f)).toLong()); true }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            val width = maxWidth
            val colors = theme.spectrum()
            Canvas(Modifier.fillMaxWidth().height(thickness)) {
                val radius = CornerRadius(size.height / 2)
                // Canal de cristal: oscuro translúcido con un filo de luz arriba.
                drawRoundRect(Color.White.copy(alpha = .10f), cornerRadius = radius)
                drawRoundRect(Color.White.copy(alpha = .16f), cornerRadius = radius, style = Stroke(1.dp.toPx()))
                val filled = size.width * fraction
                if (filled > 0f) {
                    val fill = Brush.horizontalGradient(colors, endX = size.width)
                    // Halo suave del relleno, sin neón.
                    drawRoundRect(fill, topLeft = Offset(0f, -size.height * .35f),
                        size = Size(filled, size.height * 1.7f), cornerRadius = CornerRadius(size.height), alpha = .22f)
                    drawRoundRect(fill, size = Size(filled, size.height), cornerRadius = radius)
                    drawRoundRect(Brush.verticalGradient(0f to Color.White.copy(alpha = .45f), .6f to Color.Transparent),
                        size = Size(filled, size.height * .55f), cornerRadius = radius)
                }
            }
            val knobOffset = (width - knob) * fraction
            Box(
                Modifier.offset(x = knobOffset).size(knob)
                    .shadow(6.dp, CircleShape, ambientColor = theme.glow, spotColor = theme.glow)
                    .liquidGlass(CircleShape, theme.glow, .7f),
            )
        }
        val shown = if (scrub != null) (duration * fraction).toLong() else position
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum")
            Text(clock(shown), color = Paper.copy(alpha = if (dragging) .96f else .74f), style = style)
            Text(if (enabled) clock(duration) else "--:--", color = Paper.copy(alpha = if (dragging) .96f else .74f), style = style)
        }
    }
}

/**
 * Visualizador de barras con los colores de la portada. [levels] llega del audio real (0..1 por banda);
 * las barras en reposo quedan como puntos, como en el ecualizador de un equipo.
 */
@Composable
internal fun SpectrumBars(levels: () -> FloatArray, theme: ArtworkTheme, modifier: Modifier = Modifier) {
    val colors = theme.spectrum()
    val minimum = with(LocalDensity.current) { 3.dp.toPx() }
    Canvas(modifier) {
        val values = levels()
        val count = values.size.coerceAtLeast(1)
        val slot = size.width / count
        val bar = slot * .56f
        val brush = Brush.horizontalGradient(colors, endX = size.width)
        values.forEachIndexed { index, value ->
            // Las bandas de los extremos se atenúan, como en la maqueta: más energía al centro.
            val edge = 1f - abs(index - (count - 1) / 2f) / count * .55f
            val height = (minimum + (size.height - minimum) * value.coerceIn(0f, 1f) * edge).coerceAtLeast(minimum)
            drawRoundRect(
                brush,
                topLeft = Offset(index * slot + (slot - bar) / 2, size.height - height),
                size = Size(bar, height),
                cornerRadius = CornerRadius(bar / 2),
                alpha = .55f + .45f * value.coerceIn(0f, 1f),
            )
        }
    }
}

/** Barra flotante de cristal con separadores finos: Letra, Temporizador, Cola, Ecualizador. */
@Composable
internal fun GlassToolbar(theme: ArtworkTheme, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Row(
        modifier.fillMaxWidth().height(78.dp)
            .liquidGlass(shape, theme.glow, .2f)
            // Línea de luz inferior con los colores de la portada, como el filo iluminado de la maqueta.
            .drawWithCache {
                val line = Brush.horizontalGradient(
                    0f to Color.Transparent, .2f to theme.glow, .5f to theme.glowSecond, .8f to theme.glowThird, 1f to Color.Transparent)
                onDrawBehind {
                    drawRoundRect(line, topLeft = Offset(size.width * .06f, size.height - 2.dp.toPx()),
                        size = Size(size.width * .88f, 1.5.dp.toPx()), cornerRadius = CornerRadius(1.dp.toPx()), alpha = .85f)
                }
            },
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
internal fun RowScope.ToolbarItem(
    label: String,
    tint: Color,
    showDivider: Boolean,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val (sx, sy) = rememberSquish(pressed)
    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.graphicsLayer { scaleX = sx; scaleY = sy }
                .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
                .padding(horizontal = 2.dp, vertical = 8.dp)
                .semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            icon(tint)
            Text(label, color = tint, fontSize = 12.sp, letterSpacing = (-0.2).sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
        }
        if (showDivider) Box(
            Modifier.align(Alignment.CenterEnd).width(1.dp).height(36.dp)
                .liquidGlass(RoundedCornerShape(1.dp), Color.White, 0f),
        )
    }
}

internal fun clock(millis: Long): String {
    val seconds = millis / 1000
    val hours = seconds / 3600
    val minutes = (seconds / 60) % 60
    val remainder = seconds % 60
    return if (hours > 0) String.format(java.util.Locale.ROOT, "%d:%02d:%02d", hours, minutes, remainder)
    else String.format(java.util.Locale.ROOT, "%d:%02d", minutes, remainder)
}
