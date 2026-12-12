package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.data.PosterCacheManager
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.DeepIndigoSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedGlassSurface
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PulseMagenta
import com.example.ui.theme.SyneFontFamily
import com.example.ui.theme.TextPure
import java.io.File

@DrawableRes
fun resolveBundledPosterRes(posterUri: String): Int? = when (posterUri) {
    "res://img_poster_midnight_monsoon" -> R.drawable.img_poster_midnight_monsoon_1796745102024
    "res://img_poster_solar_eclipse" -> R.drawable.img_poster_solar_eclipse_1796745099214
    "res://img_poster_velvet_horizon" -> R.drawable.img_poster_velvet_horizon_1796745101864
    "res://img_poster_crimson_raga" -> R.drawable.img_poster_crimson_raga_1796745103485
    else -> null
}

@Composable
fun PosterArtwork(
    posterUri: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val bundledRes = resolveBundledPosterRes(posterUri)

    if (bundledRes != null) {
        Image(
            painter = painterResource(id = bundledRes),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else if (PosterCacheManager.isRemoteUrl(posterUri)) {
        var cachedFile by remember(posterUri) {
            mutableStateOf(PosterCacheManager.getCachedFile(context, posterUri))
        }
        LaunchedEffect(posterUri) {
            if (cachedFile == null) {
                val downloaded = PosterCacheManager.ensureCachedFromUrl(context, posterUri)
                if (downloaded != null) {
                    cachedFile = downloaded
                }
            }
        }

        val imageModel: Any = cachedFile ?: remember(posterUri) {
            ImageRequest.Builder(context)
                .data(posterUri)
                .diskCachePolicy(CachePolicy.ENABLED)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .crossfade(true)
                .build()
        }

        Box(modifier = modifier) {
            NeutralPosterPlaceholder(modifier = Modifier.fillMaxSize())
            AsyncImage(
                model = imageModel,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else if (posterUri.isNotBlank() && File(posterUri).exists()) {
        Box(modifier = modifier) {
            NeutralPosterPlaceholder(modifier = Modifier.fillMaxSize())
            AsyncImage(
                model = File(posterUri),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        NeutralPosterPlaceholder(
            modifier = modifier.let {
                if (contentDescription != null) {
                    it.semantics { this.contentDescription = contentDescription }
                } else {
                    it
                }
            }
        )
    }
}

@Composable
private fun NeutralPosterPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    DeepIndigoSurface,
                    MidnightSlate,
                    ObsidianVoid
                )
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = ElectricCyan.copy(alpha = 0.42f),
            modifier = Modifier.size(34.dp)
        )
    }
}

/**
 * Stylized geometric letter "T" logo emblem with optional kinetic float, neon pulse,
 * and continuous animated stroke sweep.
 */
@Composable
fun TunoGeometricLogo(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    animate: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "tuno_t_logo")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )
    val strokeProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "stroke_sweep"
    )
    val kineticFloat by infiniteTransition.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kinetic_float"
    )

    val cd = stringResource(R.string.cd_tuno_logo)
    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = cd }
            .graphicsLayer {
                if (animate) {
                    translationY = kineticFloat
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            // Ambient electric aura behind geometric T
            val auraAlpha = if (animate) 0.26f * glowPulse else 0.20f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ElectricCyan.copy(alpha = auraAlpha),
                        NeonViolet.copy(alpha = auraAlpha * 0.7f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.48f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.5f, h * 0.48f)
            )

            // Stylized beveled geometric capital "T"
            val tPath = Path().apply {
                moveTo(w * 0.14f, h * 0.16f)
                lineTo(w * 0.86f, h * 0.16f)
                lineTo(w * 0.78f, h * 0.34f)
                lineTo(w * 0.59f, h * 0.34f)
                lineTo(w * 0.59f, h * 0.80f)
                lineTo(w * 0.41f, h * 0.90f)
                lineTo(w * 0.41f, h * 0.34f)
                lineTo(w * 0.22f, h * 0.34f)
                close()
            }

            // Rich gradient fill
            drawPath(
                path = tPath,
                brush = Brush.linearGradient(
                    colors = listOf(ElectricCyan, NeonViolet, PulseMagenta),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )

            // Subtle inner dark acoustic bevel highlight
            drawRoundRect(
                color = ObsidianVoid.copy(alpha = 0.55f),
                topLeft = Offset(w * 0.47f, h * 0.42f),
                size = Size(w * 0.06f, h * 0.34f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
            )

            // Animated luminous stroke draw tracing around the "T" perimeter
            if (animate) {
                val measure = PathMeasure()
                measure.setPath(tPath, true)
                val segLen = measure.length * 0.32f
                val startDist = measure.length * strokeProgress
                val endDist = startDist + segLen
                val tracePath = Path()
                if (endDist <= measure.length) {
                    measure.getSegment(startDist, endDist, tracePath, true)
                } else {
                    measure.getSegment(startDist, measure.length, tracePath, true)
                    measure.getSegment(0f, endDist - measure.length, tracePath, true)
                }
                drawPath(
                    path = tracePath,
                    color = CyanGlow.copy(alpha = 0.95f),
                    style = Stroke(
                        width = (w * 0.06f).coerceAtLeast(2f),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

/**
 * Home header cinematic brand title "Tuno" with continuous glowing pulse,
 * kinetic float, and stroke-draw animation targeting the letter "T".
 */
@Composable
fun AnimatedTunoBrandTitle(
    modifier: Modifier = Modifier,
    logoSize: Dp = 40.dp,
    fontSize: TextUnit = 28.sp
) {
    val tuckDp = logoSize * 0.30f
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "Tuno"
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        TunoGeometricLogo(size = logoSize, animate = true)
        Text(
            text = "uno",
            fontFamily = SyneFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSize,
            letterSpacing = (-0.8).sp,
            color = TextPure,
            modifier = Modifier
                .padding(top = 4.dp)
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val tuckPx = tuckDp.roundToPx()
                    val adjustedWidth = (placeable.width - tuckPx).coerceAtLeast(0)
                    layout(adjustedWidth, placeable.height) {
                        placeable.placeRelative(x = -tuckPx, y = 0)
                    }
                }
        )
    }
}

/**
 * Atmospheric deep obsidian background with subtle ambient cyan/violet cinematic light fields.
 */
@Composable
fun TunoObsidianBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonViolet.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.10f),
                        radius = size.maxDimension * 0.55f
                    ),
                    radius = size.maxDimension * 0.55f,
                    center = Offset(size.width * 0.88f, size.height * 0.10f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ElectricCyan.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.72f),
                        radius = size.maxDimension * 0.50f
                    ),
                    radius = size.maxDimension * 0.50f,
                    center = Offset(size.width * 0.12f, size.height * 0.72f)
                )
            },
        content = content
    )
}

/**
 * Frosted glassmorphism container with translucent layered gradient fill and crisp hairline edge.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderColor: Color = GlassBorder,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        ElevatedGlassSurface.copy(alpha = 0.78f),
                        MidnightSlate.copy(alpha = 0.86f),
                        DeepIndigoSurface.copy(alpha = 0.72f)
                    )
                )
            )
            .border(width = 1.dp, color = borderColor, shape = shape),
        content = content
    )
}

/**
 * Sleek glassmorphic floating toast notification.
 */
@Composable
fun TunoToastOverlay(
    message: String?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(200)) + slideInVertically { -it / 2 },
        exit = fadeOut(tween(220)) + slideOutVertically { -it / 2 },
        modifier = modifier
    ) {
        if (message != null) {
            GlassCard(
                cornerRadius = 24.dp,
                borderColor = ElectricCyan.copy(alpha = 0.45f),
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPure
                    )
                }
            }
        }
    }
}
