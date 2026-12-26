package com.altomedia.altoprint.ui.components

import android.app.Activity
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.altomedia.altoprint.AltoprintApp
import com.altomedia.altoprint.ui.theme.ActionBlue
import com.altomedia.altoprint.ui.theme.AppBorder
import com.altomedia.altoprint.ui.theme.AppBorderSoft
import com.altomedia.altoprint.ui.theme.AppCardBottom
import com.altomedia.altoprint.ui.theme.AppCardTop
import com.altomedia.altoprint.ui.theme.AppShadow
import com.altomedia.altoprint.ui.theme.BrandBlue
import com.altomedia.altoprint.ui.theme.BrandCyan
import com.altomedia.altoprint.ui.theme.CardNavy
import com.altomedia.altoprint.ui.theme.CardNavyDeep
import com.altomedia.altoprint.di.AppContainer
import androidx.compose.ui.platform.LocalContext
import kotlin.math.roundToInt

@Composable
fun rememberContainer(): AppContainer {
    val context = LocalContext.current
    return remember(context) { (context.applicationContext as AltoprintApp).container }
}

enum class Tone { INFO, SUCCESS, WARNING, ERROR, NEUTRAL }

@Composable
fun toneColors(tone: Tone): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    return when (tone) {
        Tone.INFO -> if (dark) Color(0x1F2F6BEA) to Color(0xFF74A7FF)
        else scheme.primaryContainer to scheme.onPrimaryContainer
        Tone.SUCCESS -> if (dark) Color(0x1F35D07F) to Color(0xFF4BE39B)
        else Color(0xFFD6F5E3) to Color(0xFF075E3A)
        Tone.WARNING -> if (dark) Color(0x1FF0B94C) to Color(0xFFF4CB72)
        else Color(0xFFFFF0CC) to Color(0xFF6E4E00)
        Tone.ERROR -> if (dark) Color(0x1FFF5D62) to Color(0xFFFF8B8F)
        else scheme.errorContainer to scheme.onErrorContainer
        Tone.NEUTRAL -> if (dark) Color(0xFF1B1E24) to scheme.onSurfaceVariant
        else scheme.surfaceVariant to scheme.onSurfaceVariant
    }
}

@Composable
fun AppBackground(content: @Composable BoxScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    if (dark) listOf(Color(0xFF070B12), Color(0xFF0A111C), Color(0xFF080C14))
                    else listOf(Color(0xFFF6F8FC), Color(0xFFEDF1F7))
                )
            )
            .drawBehind {
                if (dark) {
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(BrandBlue.copy(alpha = 0.20f), Color.Transparent),
                            center = Offset(size.width * 0.10f, 0f),
                            radius = size.width * 1.05f
                        )
                    )
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(BrandCyan.copy(alpha = 0.08f), Color.Transparent),
                            center = Offset(size.width, size.height * 0.68f),
                            radius = size.width * 0.9f
                        )
                    )
                    val step = 48.dp.toPx()
                    val grid = Color.White.copy(alpha = 0.018f)
                    var x = 0f
                    while (x <= size.width) {
                        drawLine(grid, Offset(x, 0f), Offset(x, size.height), 1f)
                        x += step
                    }
                    var y = 0f
                    while (y <= size.height) {
                        drawLine(grid, Offset(0f, y), Offset(size.width, y), 1f)
                        y += step
                    }
                } else {
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(BrandBlue.copy(alpha = 0.08f), Color.Transparent),
                            center = Offset(size.width * 0.2f, 0f),
                            radius = size.width
                        )
                    )
                }
            }
    ) {
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Int = 12,
    containerColor: Color? = null,
    outlineColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(16.dp)
    val fillTop = containerColor ?: if (dark) AppCardTop else Color.White
    val fillBottom = containerColor?.let { lerp(it, Color.Black, if (dark) 0.30f else 0.04f) }
        ?: if (dark) AppCardBottom else Color(0xFFF6F8FC)
    val borderTop = if (dark) Color.White.copy(alpha = 0.16f) else Color.White
    val borderBottom = outlineColor ?: if (dark) AppBorderSoft else Color(0xFFDCE2EA)
    val shadowColor = if (dark) AppShadow else Color(0xFF64748B).copy(alpha = 0.30f)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val elevation by animateDpAsState(
        targetValue = when {
            onClick == null -> 4.dp
            pressed -> 2.dp
            else -> 9.dp
        },
        label = "cardElevation"
    )
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.985f else 1f,
        label = "cardScale"
    )
    val base = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .shadow(elevation, shape, clip = false, ambientColor = shadowColor, spotColor = shadowColor)
        .clip(shape)
        .background(Brush.verticalGradient(listOf(fillTop, fillBottom)), shape)
        .drawBehind {
            if (dark) {
                drawRect(
                    Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.075f), Color.Transparent),
                        endY = size.height * 0.58f
                    )
                )
                drawRect(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.14f)),
                        startY = size.height * 0.62f
                    )
                )
            }
        }
        .border(
            1.dp,
            Brush.verticalGradient(listOf(borderTop, borderBottom)),
            shape
        )
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    onClick = onClick
                )
            } else Modifier
        )
    Box(modifier = base) {
        Column(Modifier.padding(padding.dp), content = content)
    }
}

@Composable
fun AppScaffold(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    titleStyle: TextStyle? = null,
    showTopDivider: Boolean = true,
    topBarHeight: Dp = 50.dp,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(topBarHeight)
                .drawBehind {
                    if (showTopDivider) {
                        drawLine(
                            AppBorder.copy(alpha = 0.65f),
                            Offset(0f, size.height),
                            Offset(size.width, size.height),
                            1.dp.toPx()
                        )
                    }
                }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconAction3D(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    onClick = onBack,
                    size = 40.dp,
                    iconSize = 19.dp,
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.width(4.dp))
            } else if (leading != null) {
                Box(Modifier.padding(start = 4.dp, end = 4.dp)) { leading() }
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = if (onBack != null || leading != null) 4.dp else 14.dp)
            ) {
                Text(
                    title,
                    style = titleStyle ?: MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            actions()
        }
        Column(Modifier.weight(1f).fillMaxWidth(), content = content)
    }
}

@Composable
fun ScreenScroll(
    padding: Int = 12,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = padding.dp)
            .padding(top = 2.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
fun SectionTitle(
    text: String,
    trailing: String? = null,
    onTrailingClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxWidth().padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .width(3.dp)
                .height(14.dp)
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Text(
                trailing,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = if (onTrailingClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onTrailingClick() }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                } else Modifier
            )
        }
    }
}

@Composable
fun StatusPill(text: String, tone: Tone, modifier: Modifier = Modifier) {
    val (container, content) = toneColors(tone)
    Surface(
        color = container,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, content.copy(alpha = 0.20f)),
        shadowElevation = 0.dp,
        modifier = modifier
    ) {
        Row(
            Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(Modifier.size(5.dp).background(content, CircleShape))
            Text(text, style = MaterialTheme.typography.labelMedium, color = content)
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    onClick: () -> Unit
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val container = if (dark) ActionBlue else MaterialTheme.colorScheme.primary
    DimensionalButton(
        text = text,
        modifier = modifier,
        icon = icon,
        enabled = enabled,
        loading = loading,
        topColor = lerp(container, Color.White, if (dark) 0.10f else 0.18f),
        bottomColor = lerp(container, Color.Black, if (dark) 0.16f else 0.10f),
        contentColor = Color.White,
        borderColor = Color.White.copy(alpha = if (dark) 0.18f else 0.24f),
        shadowColor = container.copy(alpha = if (dark) 0.42f else 0.30f),
        onClick = onClick
    )
}

@Composable
fun SecondaryButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    DimensionalButton(
        text = text,
        modifier = modifier,
        icon = icon,
        enabled = enabled,
        loading = false,
        topColor = if (dark) Color.White.copy(alpha = 0.075f) else Color.White,
        bottomColor = if (dark) Color.White.copy(alpha = 0.025f) else Color(0xFFEEF3F9),
        contentColor = MaterialTheme.colorScheme.onSurface,
        borderColor = if (dark) Color.White.copy(alpha = 0.13f) else Color(0xFFD3DCE8),
        shadowColor = if (dark) AppShadow else Color(0xFF64748B).copy(alpha = 0.20f),
        onClick = onClick
    )
}

@Composable
private fun DimensionalButton(
    text: String,
    modifier: Modifier,
    icon: ImageVector?,
    enabled: Boolean,
    loading: Boolean,
    topColor: Color,
    bottomColor: Color,
    contentColor: Color,
    borderColor: Color,
    shadowColor: Color,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(13.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val active = enabled && !loading
    val offsetY by animateDpAsState(
        targetValue = if (pressed && active) 1.5.dp else 0.dp,
        label = "buttonPress"
    )
    val elevation by animateDpAsState(
        targetValue = if (pressed && active) 2.dp else 7.dp,
        label = "buttonElevation"
    )
    val resolvedContent = if (enabled) contentColor else contentColor.copy(alpha = 0.72f)
    Box(
        modifier
            .fillMaxWidth()
            .height(42.dp)
            .offset(y = offsetY)
            .shadow(
                elevation = elevation,
                shape = shape,
                clip = false,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .border(1.dp, borderColor, shape)
            .clickable(
                enabled = active,
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
            .graphicsLayer(alpha = if (enabled) 1f else 0.55f),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (loading) {
                CircularProgressIndicator(
                    Modifier.size(15.dp),
                    strokeWidth = 2.dp,
                    color = resolvedContent
                )
                Spacer(Modifier.width(7.dp))
            } else if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = resolvedContent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = resolvedContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun IconAction3D(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 18.dp,
    shape: Shape = RoundedCornerShape(13.dp),
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    accent: Color = MaterialTheme.colorScheme.primary,
    solid: Boolean = false,
    enabled: Boolean = true
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val top = when {
        solid -> lerp(accent, Color.White, 0.16f)
        dark -> Color.White.copy(alpha = 0.075f)
        else -> Color.White
    }
    val bottom = when {
        solid -> lerp(accent, Color.Black, 0.12f)
        dark -> Color.White.copy(alpha = 0.025f)
        else -> Color(0xFFEEF3F9)
    }
    val border = when {
        solid -> Color.White.copy(alpha = 0.22f)
        dark -> Color.White.copy(alpha = 0.13f)
        else -> Color(0xFFD3DCE8)
    }
    val content = if (solid) Color.White else tint
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val offsetY by animateDpAsState(
        targetValue = if (pressed && enabled) 1.5.dp else 0.dp,
        label = "iconActionPress"
    )
    val elevation by animateDpAsState(
        targetValue = if (pressed && enabled) 2.dp else 5.dp,
        label = "iconActionElevation"
    )
    val glow = if (solid) accent.copy(alpha = 0.34f)
    else if (dark) AppShadow else Color(0xFF64748B).copy(alpha = 0.20f)
    Box(
        modifier
            .size(size)
            .offset(y = offsetY)
            .shadow(elevation, shape, clip = false, ambientColor = glow, spotColor = glow)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .border(1.dp, border, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
            .graphicsLayer(alpha = if (enabled) 1f else 0.50f),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = content,
            modifier = Modifier.size(iconSize)
        )
    }
}
@Composable
fun CompactAction3D(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(10.dp)
    val content = when {
        destructive -> MaterialTheme.colorScheme.error
        enabled -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val top = if (dark) Color.White.copy(alpha = 0.075f) else Color.White
    val bottom = if (dark) Color.White.copy(alpha = 0.025f) else Color(0xFFEEF3F9)
    val border = if (dark) Color.White.copy(alpha = 0.13f) else Color(0xFFD3DCE8)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val offsetY by animateDpAsState(
        targetValue = if (pressed && enabled) 1.5.dp else 0.dp,
        label = "compactActionPress"
    )
    Box(
        modifier
            .height(34.dp)
            .offset(y = offsetY)
            .shadow(
                3.dp,
                shape,
                clip = false,
                ambientColor = if (dark) AppShadow else Color(0xFF64748B).copy(alpha = 0.18f),
                spotColor = if (dark) AppShadow else Color(0xFF64748B).copy(alpha = 0.18f)
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .border(1.dp, border, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
            .graphicsLayer(alpha = if (enabled) 1f else 0.50f)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = content,
                maxLines = 1
            )
        }
    }
}

@Composable
fun InfoBanner(
    text: String,
    title: String? = null,
    tone: Tone = Tone.INFO,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    val (container, content) = toneColors(tone)
    val resolved = icon ?: when (tone) {
        Tone.SUCCESS -> Icons.Outlined.CheckCircle
        Tone.WARNING -> Icons.Outlined.WarningAmber
        Tone.ERROR -> Icons.Outlined.ErrorOutline
        else -> Icons.Outlined.Info
    }
    Surface(
        color = container,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, content.copy(alpha = 0.14f)),
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(resolved, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (title != null) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = content)
                }
                Text(text, style = MaterialTheme.typography.bodySmall, color = content)
            }
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 22.dp, horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        IconTile(icon, MaterialTheme.colorScheme.primary, size = 60)
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(
            message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Box(Modifier.fillMaxWidth(0.72f)) {
                SecondaryButton(actionLabel, onClick = onAction)
            }
        }
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    icon: ImageVector? = null,
    tone: Tone = Tone.INFO,
    modifier: Modifier = Modifier
) {
    val (container, content) = toneColors(tone)
    Surface(
        color = container.copy(alpha = 0.9f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, content.copy(alpha = 0.14f)),
        shadowElevation = 4.dp,
        modifier = modifier
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(17.dp))
            }
            Text(value, style = MaterialTheme.typography.titleLarge, color = content, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelMedium, color = content.copy(alpha = 0.9f), maxLines = 2)
        }
    }
}

@Composable
fun KeyValueRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.4f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> LabeledDropdown(
    label: String,
    options: List<T>,
    selected: T,
    display: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = display(selected),
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
            
        )
        ExposedDropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(display(option)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun LabeledTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minLines: Int = 1,
    supporting: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = singleLine,
        minLines = minLines,
        supportingText = supporting?.let { { Text(it) } },
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun SelectRow(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clickable(enabled = enabled) { expanded = true },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun Stepper(
    label: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { onValueChange((value - 1).coerceIn(range)) },
                    enabled = value > range.first
                ) { Text("−", style = MaterialTheme.typography.titleMedium) }
                Text(
                    value.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.width(34.dp),
                    textAlign = TextAlign.Center
                )
                TextButton(
                    onClick = { onValueChange((value + 1).coerceIn(range)) },
                    enabled = value < range.last
                ) { Text("+", style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}

@Composable
fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    valueText: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(valueText, style = MaterialTheme.typography.labelLarge)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range, steps = steps)
    }
}

@Composable
fun SwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Hapus",
    dismissLabel: String = "Batal",
    destructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    confirmLabel,
                    color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissLabel) } }
    )
}

@Composable
fun DividerLine(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(vertical = 6.dp),
        color = MaterialTheme.colorScheme.outline
    )
}

@Composable
fun LoadingRow(text: String = "Memproses…", modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun IconTile(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Int = 44,
    solid: Boolean = false
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape((size * 0.28f).dp)
    val top = if (solid) lerp(tint, Color.White, 0.16f) else tint.copy(alpha = if (dark) 0.30f else 0.20f)
    val bottom = if (solid) lerp(tint, Color.Black, 0.10f) else tint.copy(alpha = if (dark) 0.08f else 0.04f)
    val glow = tint.copy(alpha = if (solid) 0.34f else if (dark) 0.32f else 0.18f)
    Box(
        modifier
            .size(size.dp)
            .shadow(6.dp, shape, clip = false, ambientColor = glow, spotColor = glow)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .border(1.dp, if (solid) Color.White.copy(alpha = 0.20f) else tint.copy(alpha = if (dark) 0.35f else 0.22f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (solid) Color.White else tint,
            modifier = Modifier.size((size * 0.5f).dp)
        )
    }
}

@Composable
fun HeaderIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    IconAction3D(
        icon = icon,
        contentDescription = contentDescription,
        onClick = onClick,
        size = 42.dp,
        iconSize = 20.dp,
        shape = CircleShape,
        tint = tint
    )
}

@Composable
fun ActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(modifier = modifier, onClick = onClick, padding = 10) {
        IconTile(icon, accent, size = 40, solid = true)
        Spacer(Modifier.height(9.dp))
        Text(
            title,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, lineHeight = 15.sp),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, lineHeight = 14.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StatBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Column(
        modifier
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp))
            }
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 0.8.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun PillTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(12.dp)
    val itemShape = RoundedCornerShape(9.dp)
    val fill = if (dark) Color.White.copy(alpha = 0.045f) else Color.White
    val border = if (dark) Color.White.copy(alpha = 0.10f) else Color(0xFFDCE3EC)
    Row(
        modifier
            .fillMaxWidth()
            .shadow(
                4.dp,
                shape,
                clip = false,
                ambientColor = if (dark) AppShadow else Color(0xFF64748B).copy(alpha = 0.18f),
                spotColor = if (dark) AppShadow else Color(0xFF64748B).copy(alpha = 0.18f)
            )
            .clip(shape)
            .background(fill)
            .border(1.dp, border, shape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                Modifier
                    .weight(1f)
                    .shadow(
                        if (selected) 4.dp else 0.dp,
                        itemShape,
                        clip = false,
                        ambientColor = ActionBlue.copy(alpha = 0.35f),
                        spotColor = ActionBlue.copy(alpha = 0.35f)
                    )
                    .clip(itemShape)
                    .background(
                        if (selected) {
                            Brush.verticalGradient(listOf(Color(0xFF4B84FF), ActionBlue))
                        } else {
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        },
                        itemShape
                    )
                    .clickable { onSelect(index) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 0.8.sp,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun NavigationRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(icon, accent, size = 32)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun StatusDot(color: Color, size: Int = 7) {
    Box(Modifier.size(size.dp).background(color, CircleShape))
}

fun Float.formatPercent(): String = "${(this * 100).roundToInt()}%"
