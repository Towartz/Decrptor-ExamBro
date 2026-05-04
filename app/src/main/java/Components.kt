package com.ridev.cbtmanager.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.ridev.cbtmanager.ui.theme.*

// ─── File Picker Card ─────────────────────────────────────────────────────────

@Composable
fun FilePickerCard(
    label: String,
    fileName: String,
    icon: ImageVector,
    accentColor: Color = Emerald,
    onClick: () -> Unit,
    onClear: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val hasFile = fileName.isNotEmpty()
    val borderColor by animateColorAsState(
        if (hasFile) accentColor else Surface4,
        animationSpec = tween(300), label = "border"
    )
    val bgColor by animateColorAsState(
        if (hasFile) accentColor.copy(alpha = 0.08f) else Surface2,
        animationSpec = tween(300), label = "bg"
    )

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (hasFile) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(14.dp)
            ),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Icon slot
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        if (hasFile) accentColor.copy(alpha = 0.15f) else Surface3,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (hasFile) accentColor else OnSurfaceMid,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Text
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (hasFile) accentColor else OnSurfaceMid
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (hasFile) fileName else "Tap to select…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (hasFile) OnSurface else OnSurfaceDim,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }

            // Trailing: clear button if file selected, else folder icon
            if (hasFile && onClear != null) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Rounded.Cancel,
                        contentDescription = "Clear",
                        tint = OnSurfaceDim,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = if (hasFile) Icons.Rounded.CheckCircle else Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = if (hasFile) accentColor else OnSurfaceDim,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ─── Action Button ────────────────────────────────────────────────────────────

@Composable
fun ActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    color: Color = Emerald,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
    val shimmerAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "shimmerAlpha"
    )

    val bgBrush = when {
        isLoading -> Brush.horizontalGradient(
            colors = listOf(color.copy(alpha = shimmerAlpha * 0.7f), color.copy(alpha = shimmerAlpha))
        )
        enabled -> Brush.horizontalGradient(
            colors = listOf(color, color.copy(green = (color.green * 0.82f).coerceIn(0f, 1f)))
        )
        else -> Brush.horizontalGradient(colors = listOf(Surface3, Surface3))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .shadow(
                elevation = if (enabled && !isLoading) 6.dp else 0.dp,
                spotColor = color.copy(alpha = 0.4f),
                shape = RoundedCornerShape(14.dp)
            )
            .background(bgBrush, RoundedCornerShape(14.dp))
            .then(
                if (enabled && !isLoading)
                    Modifier.border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                else Modifier
            )
            .clickable(enabled = enabled && !isLoading) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isLoading,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
            label = "btn_content"
        ) { loading ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(17.dp),
                        strokeWidth = 2.dp,
                        color = Color.Black.copy(alpha = 0.75f)
                    )
                    Text(
                        "Processing…",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.Black.copy(alpha = 0.75f)
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (enabled) Color.Black.copy(alpha = 0.85f) else OnSurfaceDim
                    )
                    Text(
                        text,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) Color.Black.copy(alpha = 0.85f) else OnSurfaceDim
                    )
                }
            }
        }
    }
}

// ─── Result Card ──────────────────────────────────────────────────────────────

@Composable
fun ResultCard(
    title: String,
    body: String,
    isError: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color   = if (isError) RedErr else Emerald
    val bgColor = if (isError) Color(0xFF1E0808) else Color(0xFF071A14)

    AnimatedVisibility(
        visible = true,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(tween(300)),
        modifier = modifier
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape    = RoundedCornerShape(14.dp),
            colors   = CardDefaults.cardColors(containerColor = bgColor),
            border   = BorderStroke(1.dp, color.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(color.copy(alpha = 0.15f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = color
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Rounded.Close, null,
                            tint = OnSurfaceDim, modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (body.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = color.copy(alpha = 0.15f))
                    Spacer(Modifier.height(10.dp))
                    Text(
                        body,
                        style    = MaterialTheme.typography.bodySmall,
                        color    = OnSurfaceMid,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

// ─── Section Label ────────────────────────────────────────────────────────────

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(11.dp)
                .background(Emerald.copy(alpha = 0.7f), RoundedCornerShape(2.dp))
        )
        Text(
            text  = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = OnSurfaceDim,
            letterSpacing = 1.sp
        )
    }
}

// ─── Status Chip ─────────────────────────────────────────────────────────────

@Composable
fun StatusChip(label: String, active: Boolean) {
    val color = if (active) Emerald else OnSurfaceDim
    Surface(
        shape  = RoundedCornerShape(6.dp),
        color  = if (active) EmeraldBg else Surface3,
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            label,
            style    = MaterialTheme.typography.labelSmall,
            color    = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

// ─── App Header ───────────────────────────────────────────────────────────────

@Composable
fun AppHeader() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        EmeraldBg.copy(alpha = 0.9f),
                        Surface1.copy(alpha = 0.7f),
                        Color.Transparent
                    )
                )
            )
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Logo box
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Emerald.copy(alpha = 0.3f), EmeraldBg.copy(alpha = 0.6f))
                            ),
                            RoundedCornerShape(12.dp)
                        )
                        .border(1.dp, Emerald.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("⚙", fontSize = 20.sp)
                }

                Column {
                    Text(
                        "CBT Manager",
                        style = MaterialTheme.typography.headlineMedium,
                        color = OnSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Mimik Ridev Tools",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnSurfaceDim
                        )
                        Box(Modifier.size(3.dp).background(OnSurfaceDim, CircleShape))
                        Text(
                            "AES-256-CBC",
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            Surface(
                shape  = RoundedCornerShape(8.dp),
                color  = EmeraldBg.copy(alpha = 0.5f),
                border = BorderStroke(0.5.dp, Emerald.copy(alpha = 0.3f))
            ) {
                Text(
                    "v2.1",
                    style    = MaterialTheme.typography.labelSmall,
                    color    = Emerald,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

// ─── Bottom Nav ───────────────────────────────────────────────────────────────

data class NavTab(val label: String, val icon: ImageVector)

@Composable
fun CbtBottomBar(
    tabs: List<NavTab>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    NavigationBar(
        containerColor = Surface1,
        tonalElevation = 0.dp,
        modifier = Modifier
            .border(
                BorderStroke(0.5.dp, Surface3),
                RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            )
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
    ) {
        tabs.forEachIndexed { i, tab ->
            val isSelected = selected == i
            NavigationBarItem(
                selected = isSelected,
                onClick  = { onSelect(i) },
                icon     = {
                    Box(contentAlignment = Alignment.Center) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                Emerald.copy(alpha = 0.18f),
                                                Color.Transparent
                                            )
                                        ),
                                        CircleShape
                                    )
                            )
                        }
                        Icon(tab.icon, tab.label, modifier = Modifier.size(22.dp))
                    }
                },
                label = {
                    Text(tab.label, style = MaterialTheme.typography.labelSmall)
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor   = Emerald,
                    selectedTextColor   = Emerald,
                    indicatorColor      = Color.Transparent,
                    unselectedIconColor = OnSurfaceDim,
                    unselectedTextColor = OnSurfaceDim
                )
            )
        }
    }
}

// ─── Code Preview Box ─────────────────────────────────────────────────────────

@Composable
fun CodePreviewBox(
    text: String,
    maxLines: Int = 12,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            kotlinx.coroutines.delay(2000)
            copied = false
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Toolbar row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Surface3, RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "JSON Preview",
                style = MaterialTheme.typography.labelSmall,
                color = OnSurfaceDim
            )
            AnimatedContent(
                targetState = copied,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "copy_btn"
            ) { isCopied ->
                TextButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(text))
                        copied = true
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(
                        if (isCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        null,
                        Modifier.size(13.dp),
                        tint = if (isCopied) Emerald else OnSurfaceMid
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (isCopied) "Copied!" else "Copy",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCopied) Emerald else OnSurfaceMid
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = (maxLines * 18).dp)
                .background(Color(0xFF0A0A0A), RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                .border(
                    1.dp,
                    Surface3,
                    RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
                )
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
        ) {
            Text(
                text       = text,
                style      = MaterialTheme.typography.bodySmall,
                color      = Color(0xFF7EC8A0),
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}



// ─── Info Banner ─────────────────────────────────────────────────────────────

@Composable
fun InfoBanner(message: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF0D1A14), RoundedCornerShape(10.dp))
            .border(1.dp, Emerald.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = Emerald.copy(alpha = 0.7f),
            modifier = Modifier.size(15.dp)
        )
        Text(
            text  = message,
            style = MaterialTheme.typography.bodySmall,
            color = OnSurfaceMid
        )
    }
}

// ─── Divider with label ───────────────────────────────────────────────────────

@Composable
fun LabeledDivider(label: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = Surface3)
        Text(label, style = MaterialTheme.typography.labelSmall, color = OnSurfaceDim)
        HorizontalDivider(modifier = Modifier.weight(1f), color = Surface3)
    }
}
