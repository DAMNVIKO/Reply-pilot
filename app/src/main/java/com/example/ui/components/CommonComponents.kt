package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.annotation.DrawableRes
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ChannelType
import com.example.ui.theme.ChannelInstagram
import com.example.ui.theme.ChannelTikTok
import com.example.ui.theme.ChannelWebsite
import com.example.ui.theme.ChannelWhatsApp
import com.example.ui.theme.LocalAdaptiveLayout
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.ReplyPilotBrandTokens
import com.example.ui.theme.StatusDanger

@Composable
fun ReplyPilotCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = LocalBrandTokens.current.cardBorder,
    elevation: Dp = 1.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    accentStripColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalBrandTokens.current
    val shape = RoundedCornerShape(24.dp)
    val effectiveBorder = borderColor.copy(alpha = if (tokens.isDark) 0.58f else 0.52f)
    val stripModifier = if (accentStripColor != null) {
        Modifier.drawBehind {
            val stripWidth = 4.dp.toPx()
            val inset = 18.dp.toPx().coerceAtMost(size.height * 0.28f)
            val stripHeight = (size.height - inset * 2f).coerceAtLeast(12.dp.toPx())
            drawRoundRect(
                color = accentStripColor,
                topLeft = Offset(0f, inset),
                size = Size(width = stripWidth, height = stripHeight),
                cornerRadius = CornerRadius(stripWidth, stripWidth)
            )
        }
    } else {
        Modifier
    }
    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val pressScale by animateFloatAsState(
            targetValue = if (isPressed) 0.985f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "card_press_scale"
        )
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = modifier.graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
            shape = shape,
            color = containerColor,
            border = BorderStroke(0.85.dp, effectiveBorder),
            tonalElevation = if (tokens.isDark) 1.dp else 0.5.dp,
            shadowElevation = if (tokens.isDark) 0.dp else elevation
        ) {
            Column(
                modifier = stripModifier.padding(contentPadding),
                content = content
            )
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(0.85.dp, effectiveBorder),
            tonalElevation = if (tokens.isDark) 1.dp else 0.5.dp,
            shadowElevation = if (tokens.isDark) 0.dp else elevation
        ) {
            Column(
                modifier = stripModifier.padding(contentPadding),
                content = content
            )
        }
    }
}

@Composable
fun ResponsiveTwoColumnGrid(
    isExpanded: Boolean,
    items: List<@Composable (Modifier) -> Unit>,
    modifier: Modifier = Modifier,
    horizontalGap: Dp = 12.dp,
    verticalGap: Dp = 12.dp
) {
    val adaptive = LocalAdaptiveLayout.current
    val columns = when {
        (adaptive.isExpanded || isExpanded) && items.size >= 4 -> 4
        else -> 2
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(verticalGap)
    ) {
        items.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(horizontalGap)
            ) {
                rowItems.forEach { cell ->
                    cell(Modifier.weight(1f))
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun ResponsiveTwoPaneRow(
    firstPane: @Composable (Modifier) -> Unit,
    secondPane: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    forceSingleColumn: Boolean = false,
    gap: Dp = 16.dp
) {
    val adaptive = LocalAdaptiveLayout.current
    if (!forceSingleColumn && adaptive.supportsMultiColumn) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.Top
        ) {
            firstPane(Modifier.weight(1f))
            secondPane(Modifier.weight(1f))
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            firstPane(Modifier.fillMaxWidth())
            secondPane(Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun ResponsiveFieldPair(
    firstField: @Composable (Modifier) -> Unit,
    secondField: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    gap: Dp = 10.dp
) {
    val adaptive = LocalAdaptiveLayout.current
    if (adaptive.isCompact) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            firstField(Modifier.fillMaxWidth())
            secondField(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            firstField(Modifier.weight(1f))
            secondField(Modifier.weight(1f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdaptiveFormModal(
    title: String,
    onDismiss: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    subtitle: String? = null,
    titleContent: (@Composable () -> Unit)? = null,
    maxDialogWidth: Dp = 560.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val adaptive = LocalAdaptiveLayout.current
    val tokens = LocalBrandTokens.current

    if (adaptive.isCompact) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (titleContent != null) {
                            titleContent()
                        } else {
                            Column {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (!subtitle.isNullOrBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.mutedText
                                    )
                                }
                            }
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close modal"
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = tokens.cardBorder.copy(alpha = 0.6f))
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
                HorizontalDivider(color = tokens.cardBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dismissButton?.invoke()
                    confirmButton()
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    } else {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(0.85.dp, tokens.cardBorder.copy(alpha = 0.6f)),
                tonalElevation = 4.dp,
                shadowElevation = 14.dp,
                modifier = Modifier
                    .padding(24.dp)
                    .widthIn(max = maxDialogWidth)
                    .fillMaxWidth()
                    .heightIn(max = 760.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 22.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (titleContent != null) {
                                titleContent()
                            } else {
                                Column {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (!subtitle.isNullOrBlank()) {
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.mutedText
                                        )
                                    }
                                }
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close dialog"
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = tokens.cardBorder.copy(alpha = 0.6f))
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = content
                    )
                    HorizontalDivider(color = tokens.cardBorder.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(14.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        dismissButton?.invoke()
                        confirmButton()
                    }
                }
            }
        }
    }
}

@Composable
fun SegmentedTabStrip(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTags: List<String> = emptyList()
) {
    val tokens = LocalBrandTokens.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(999.dp),
        color = tokens.subtleSurface,
        border = BorderStroke(0.85.dp, tokens.cardBorder.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                val tag = testTags.getOrNull(idx)
                val pillColor by animateColorAsState(
                    targetValue = if (selected) tokens.primaryBrand else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "tab_pill_bg_$idx"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (selected) tokens.onPrimaryBrand else tokens.mutedText,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "tab_pill_fg_$idx"
                )
                Surface(
                    onClick = { onSelect(idx) },
                    shape = RoundedCornerShape(999.dp),
                    color = pillColor,
                    shadowElevation = if (selected) 2.dp else 0.dp,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .let { if (!tag.isNullOrBlank()) it.testTag(tag) else it }
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = labelColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BrandAuraBackground(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalBrandTokens.current
    val baseBg = tokens.canvasBackground
    val primaryAuraAlpha = when {
        tokens.isCustomBrand && tokens.isDark -> 0.16f
        tokens.isCustomBrand -> 0.12f
        tokens.isDark -> 0.10f
        else -> 0.06f
    }
    val compAuraAlpha = when {
        tokens.isCustomBrand && tokens.isDark -> 0.10f
        tokens.isCustomBrand -> 0.08f
        tokens.isDark -> 0.06f
        else -> 0.04f
    }

    Box(
        modifier = modifier
            .background(baseBg)
            .drawBehind {
                val maxDim = size.maxDimension.coerceAtLeast(1f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tokens.auraPrimary.copy(alpha = primaryAuraAlpha),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.92f, size.height * 0.06f),
                        radius = maxDim * 0.62f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tokens.auraComplement.copy(alpha = compAuraAlpha),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.08f, size.height * 0.92f),
                        radius = maxDim * 0.55f
                    )
                )
            },
        contentAlignment = contentAlignment,
        content = content
    )
}

fun Modifier.brandMeshSidebarBackground(tokens: ReplyPilotBrandTokens): Modifier {
    val verticalBrush = Brush.verticalGradient(
        colors = listOf(tokens.sidebarBackground, tokens.charcoalSurface)
    )
    return this
        .background(verticalBrush)
        .drawBehind {
            val maxDim = size.maxDimension.coerceAtLeast(1f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tokens.primaryBrand.copy(alpha = 0.11f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.08f),
                    radius = maxDim * 0.45f
                )
            )
        }
}

@Composable
fun ReplyPilotBrandEmblem(
    size: Dp = 36.dp,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(cornerRadius),
        color = Color(0xFF0CB365),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
        shadowElevation = 2.dp
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_replypilot_icon_v2),
            contentDescription = "ReplyPilot logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun HeroGradientBanner(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    @DrawableRes coverDrawableRes: Int? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalBrandTokens.current
    val brush = Brush.linearGradient(
        colors = listOf(tokens.charcoalSurface, tokens.charcoalElevated)
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        color = tokens.charcoalSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        shadowElevation = if (tokens.isDark) 0.dp else 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush)
                .drawBehind {
                    val maxDim = size.maxDimension.coerceAtLeast(1f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.primaryBrand.copy(alpha = 0.28f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.92f, size.height * 0.14f),
                            radius = maxDim * 0.48f
                        )
                    )
                    drawCircle(
                        color = tokens.heroHighlight.copy(alpha = 0.08f),
                        radius = maxDim * 0.28f,
                        center = Offset(size.width * 0.90f, size.height * 0.18f),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
        ) {
            if (coverDrawableRes != null) {
                Image(
                    painter = painterResource(id = coverDrawableRes),
                    contentDescription = "ReplyPilot cover artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF131619).copy(alpha = 0.78f),
                                    Color(0xFF161A1E).copy(alpha = 0.68f),
                                    Color(0xFF131619).copy(alpha = 0.84f)
                                )
                            )
                        )
                )
            }
            Column(
                modifier = Modifier.padding(22.dp),
                content = content
            )
        }
    }
}

@Composable
fun KpiMetricCard(
    label: String,
    value: String,
    hint: String,
    icon: ImageVector,
    iconTint: Color,
    iconContainer: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current
    ReplyPilotCard(
        onClick = onClick,
        elevation = 1.dp,
        accentStripColor = iconTint.copy(alpha = 0.85f),
        contentPadding = PaddingValues(16.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(width = 18.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.35f))
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = hint,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.mutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun QuickActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ReplyPilotCard(
        onClick = onClick,
        elevation = 0.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        modifier = modifier.width(120.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(container),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalBrandTokens.current.mutedText
                )
            }
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onAction,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PageHeader(
    title: String,
    subtitle: String,
    primaryActionLabel: String? = null,
    primaryActionIcon: ImageVector? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveLayout.current
    val hasPrimary = !primaryActionLabel.isNullOrBlank() && onPrimaryAction != null
    val hasSecondary = !secondaryActionLabel.isNullOrBlank() && onSecondaryAction != null

    val actionsBlock: @Composable () -> Unit = {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (hasSecondary) {
                OutlinedButton(
                    onClick = onSecondaryAction!!,
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(secondaryActionLabel!!, maxLines = 1)
                }
            }
            if (hasPrimary) {
                Button(
                    onClick = onPrimaryAction!!,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    if (primaryActionIcon != null) {
                        Icon(
                            imageVector = primaryActionIcon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(primaryActionLabel!!, maxLines = 1)
                }
            }
        }
    }

    if (adaptive.supportsMultiColumn && (hasPrimary || hasSecondary)) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalBrandTokens.current.mutedText
                )
            }
            actionsBlock()
        }
    } else {
        Column(modifier = modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = LocalBrandTokens.current.mutedText
            )
            if (hasPrimary || hasSecondary) {
                Spacer(modifier = Modifier.height(12.dp))
                actionsBlock()
            }
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ChannelTag(channel: ChannelType, modifier: Modifier = Modifier) {
    val isDark = LocalBrandTokens.current.isDark
    val (bg, fg) = when (channel) {
        ChannelType.WHATSAPP -> if (isDark) {
            Color(0xFF14532D).copy(alpha = 0.55f) to Color(0xFF86EFAC)
        } else {
            ChannelWhatsApp.copy(alpha = 0.14f) to ChannelWhatsApp
        }
        ChannelType.INSTAGRAM -> if (isDark) {
            Color(0xFF701A75).copy(alpha = 0.55f) to Color(0xFFF5D0FE)
        } else {
            ChannelInstagram.copy(alpha = 0.14f) to ChannelInstagram
        }
        ChannelType.TIKTOK -> if (isDark) {
            Color(0xFF334155).copy(alpha = 0.65f) to Color(0xFFF1F5F9)
        } else {
            ChannelTikTok.copy(alpha = 0.12f) to MaterialTheme.colorScheme.onSurface
        }
        ChannelType.WEBSITE_CHAT -> if (isDark) {
            Color(0xFF0C4A6E).copy(alpha = 0.55f) to Color(0xFFBAE6FD)
        } else {
            ChannelWebsite.copy(alpha = 0.14f) to ChannelWebsite
        }
    }
    StatusPill(label = channel.label, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.85.dp, tokens.cardBorder.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(tokens.accentSoft.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(tokens.primaryBrand.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = tokens.primaryBrand,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.mutedText,
                textAlign = TextAlign.Center
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onAction,
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun BusinessAvatar(
    businessName: String,
    logoUrl: String?,
    sizeDp: Int = 36,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current
    val initials = businessName.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "RP" }

    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape((sizeDp * 0.34f).dp))
            .background(tokens.primaryBrand),
        contentAlignment = Alignment.Center
    ) {
        if (!logoUrl.isNullOrBlank()) {
            AsyncImage(
                model = logoUrl,
                contentDescription = "$businessName logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(sizeDp.dp)
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelLarge,
                color = tokens.onPrimaryBrand,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

data class DeliveryTimelineStep(
    val key: String,
    val label: String
)

@Composable
fun LiveDeliveryStepTimeline(
    steps: List<DeliveryTimelineStep>,
    activeStepIndex: Int,
    isCompleted: Boolean = false,
    isCancelled: Boolean = false,
    modifier: Modifier = Modifier,
    timelineTag: String = "live_delivery_timeline"
) {
    if (steps.isEmpty()) return
    val tokens = LocalBrandTokens.current
    val hasActivePulse = !isCompleted && !isCancelled && activeStepIndex in steps.indices

    var previousActiveStep by remember { mutableIntStateOf(activeStepIndex) }
    var previousCompleted by remember { mutableStateOf(isCompleted) }
    var previousCancelled by remember { mutableStateOf(isCancelled) }
    val changeBurstScale = remember { Animatable(1f) }
    val changeBurstAlpha = remember { Animatable(0f) }

    LaunchedEffect(activeStepIndex, isCompleted, isCancelled) {
        val statusChanged = previousActiveStep != activeStepIndex ||
            previousCompleted != isCompleted ||
            previousCancelled != isCancelled
        previousActiveStep = activeStepIndex
        previousCompleted = isCompleted
        previousCancelled = isCancelled
        if (statusChanged) {
            changeBurstScale.snapTo(0.85f)
            changeBurstAlpha.snapTo(0.75f)
            changeBurstScale.animateTo(
                targetValue = 2.45f,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
            )
            changeBurstAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "delivery_step_pulse")
    val haloScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 2.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "step_halo_scale"
    )
    val haloAlpha by transition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "step_halo_alpha"
    )
    val coreScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "step_core_scale"
    )
    val activeBarAlpha by transition.animateFloat(
        initialValue = 0.68f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "step_bar_alpha"
    )

    Row(
        modifier = modifier.fillMaxWidth().testTag(timelineTag),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Top
    ) {
        steps.forEachIndexed { idx, step ->
            val isActive = hasActivePulse && idx == activeStepIndex
            val isDone = !isCancelled && (idx < activeStepIndex || (isCompleted && idx <= activeStepIndex))
            val isCancelledNode = isCancelled && idx == 0
            val targetFill = if (isActive || isDone || isCancelledNode) 1f else 0f
            val barFillFraction by animateFloatAsState(
                targetValue = targetFill,
                animationSpec = tween(
                    durationMillis = 480,
                    delayMillis = if (targetFill > 0f) idx * 45 else 0,
                    easing = FastOutSlowInEasing
                ),
                label = "step_bar_fill_$idx"
            )
            val accentColor by animateColorAsState(
                targetValue = when {
                    isCancelledNode -> StatusDanger
                    isActive || isDone -> tokens.primaryBrand
                    else -> tokens.cardBorder
                },
                animationSpec = tween(durationMillis = 360),
                label = "step_accent_$idx"
            )
            val dotFillColor by animateColorAsState(
                targetValue = when {
                    isCancelledNode -> StatusDanger
                    isActive || isDone -> tokens.primaryBrand
                    else -> MaterialTheme.colorScheme.surface
                },
                animationSpec = tween(durationMillis = 360),
                label = "step_dot_fill_$idx"
            )
            val dotBorderColor by animateColorAsState(
                targetValue = if (isActive || isDone || isCancelledNode) {
                    MaterialTheme.colorScheme.surface
                } else {
                    tokens.cardBorder
                },
                animationSpec = tween(durationMillis = 360),
                label = "step_dot_border_$idx"
            )
            val isFocusChangedStep = isActive || (isCompleted && idx == activeStepIndex) || isCancelledNode

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(tokens.cardBorder.copy(alpha = 0.7f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(barFillFraction)
                                .height(5.dp)
                                .clip(CircleShape)
                                .graphicsLayer {
                                    alpha = if (isActive) activeBarAlpha else 1f
                                }
                                .background(accentColor)
                        )
                    }

                    Box(
                        modifier = Modifier.size(22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isFocusChangedStep && changeBurstAlpha.value > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .graphicsLayer {
                                        scaleX = changeBurstScale.value
                                        scaleY = changeBurstScale.value
                                        alpha = changeBurstAlpha.value
                                    }
                                    .border(2.dp, if (isCancelledNode) StatusDanger else tokens.primaryBrand, CircleShape)
                            )
                        }
                        if (isActive) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .graphicsLayer {
                                        scaleX = haloScale
                                        scaleY = haloScale
                                        alpha = haloAlpha
                                    }
                                    .clip(CircleShape)
                                    .background(tokens.primaryBrand)
                                    .testTag("${timelineTag}_active_pulse")
                            )
                        }

                        val nodeSize = if (isActive) 12.dp else 10.dp
                        Box(
                            modifier = Modifier
                                .size(nodeSize)
                                .graphicsLayer {
                                    if (isActive) {
                                        scaleX = coreScale
                                        scaleY = coreScale
                                    }
                                }
                                .clip(CircleShape)
                                .background(dotFillColor)
                                .border(
                                    width = 2.dp,
                                    color = dotBorderColor,
                                    shape = CircleShape
                                )
                                .testTag(
                                    when {
                                        isActive -> "${timelineTag}_step_active_$idx"
                                        isDone -> "${timelineTag}_step_done_$idx"
                                        else -> "${timelineTag}_step_pending_$idx"
                                    }
                                )
                        )
                    }
                }

                Text(
                    text = if (isCancelledNode) "Cancelled" else step.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isActive || isDone) FontWeight.Bold else FontWeight.Medium,
                    color = when {
                        isCancelledNode -> StatusDanger
                        isActive || isDone -> tokens.primaryBrand
                        else -> tokens.mutedText
                    },
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

