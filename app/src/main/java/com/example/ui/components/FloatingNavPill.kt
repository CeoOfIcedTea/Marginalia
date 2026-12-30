package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalUiTextScale

enum class HomeTab {
    LIBRARY,
    ATMOSPHERE
}

@Composable
fun FloatingNavPillDock(
    currentTab: HomeTab,
    onSelectTab: (HomeTab) -> Unit,
    activeSoundsCount: Int,
    isMasterPaused: Boolean,
    onToggleMasterPause: () -> Unit,
    visible: Boolean = true,
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(340)),
        exit = fadeOut(tween(130)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = activeSoundsCount > 0,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                BlurryGlassPanel(
                    backdropLayer = backdropLayer,
                    backdropOriginInRoot = backdropOriginInRoot,
                    shape = CircleShape,
                    blurRadius = 22.dp,
                    elevation = 12.dp,
                    topAlpha = 0.68f,
                    bottomAlpha = 0.54f
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isMasterPaused) {
                                "${strings.soundscapeMiniPaused} ($activeSoundsCount)"
                            } else {
                                "${strings.tabAtmosphere} • ${strings.soundscapeActiveCount(activeSoundsCount)}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = onToggleMasterPause,
                            modifier = Modifier.testTag("mini_bar_audio_toggle")
                        ) {
                            Icon(
                                imageVector = if (isMasterPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = if (isMasterPaused) strings.soundscapeAmbientPlayCd else strings.soundscapeAmbientPauseCd,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Centered Pill-Shaped Floating Glass Bottom Toolbar (Phones & Tablets)
            BlurryGlassPanel(
                backdropLayer = backdropLayer,
                backdropOriginInRoot = backdropOriginInRoot,
                shape = CircleShape,
                blurRadius = 24.dp,
                elevation = 20.dp,
                topAlpha = 0.68f,
                bottomAlpha = 0.54f,
                modifier = Modifier.testTag("floating_bottom_pill_bar")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FloatingPillTabButton(
                        selected = currentTab == HomeTab.LIBRARY,
                        label = strings.tabLibrary,
                        icon = if (currentTab == HomeTab.LIBRARY) Icons.Rounded.LibraryBooks else Icons.Outlined.LibraryBooks,
                        onClick = { onSelectTab(HomeTab.LIBRARY) },
                        modifier = Modifier.testTag("nav_tab_library")
                    )

                    FloatingPillTabButton(
                        selected = currentTab == HomeTab.ATMOSPHERE,
                        label = strings.tabAtmosphere,
                        icon = if (currentTab == HomeTab.ATMOSPHERE) Icons.Rounded.GraphicEq else Icons.Outlined.GraphicEq,
                        onClick = { onSelectTab(HomeTab.ATMOSPHERE) },
                        modifier = Modifier.testTag("nav_tab_atmosphere")
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingPillTabButton(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Transparent
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pill_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pill_fg"
    )

    val horizontalPad = if (LocalUiTextScale.current < 0.95f) 16.dp else 22.dp
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = horizontalPad),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
