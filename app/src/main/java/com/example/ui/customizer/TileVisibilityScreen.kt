package com.example.ui.customizer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import com.example.model.icon
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PrivilegeMode
import com.example.system.ExternalTileIcon
import com.example.ui.MainViewModel
import com.example.ui.theme.ExpressiveButton
import com.example.ui.theme.ExpressiveIconButton

/**
 * Card shapes for Tile Visibility screen.
 * Follows the 4dp padding between cards rule, with inner corners strictly 5dp.
 */
private object VisibilityCardShapes {
    val OuterCorner = 16.dp
    val InsideCorner = 5.dp
    val CardSpacing = 4.dp

    val TopCard = RoundedCornerShape(
        topStart = OuterCorner,
        topEnd = OuterCorner,
        bottomStart = InsideCorner,
        bottomEnd = InsideCorner
    )
    val CenterCard = RoundedCornerShape(InsideCorner)
    val BottomCard = RoundedCornerShape(
        topStart = InsideCorner,
        topEnd = InsideCorner,
        bottomStart = OuterCorner,
        bottomEnd = OuterCorner
    )
    val SingleCard = RoundedCornerShape(OuterCorner)
}

@Composable
fun TileVisibilityScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val allTiles by viewModel.allRawTiles.collectAsState()
    val hiddenTileIds by viewModel.hiddenTileIds.collectAsState()
    val experimentalAdvancedEditMode by com.example.data.PanelPreferences.experimentalAdvancedEditMode.collectAsState()
    val privilegeMode by viewModel.privilegeEngine.currentMode.collectAsState()

    val visibleUniverseTiles = remember(allTiles, experimentalAdvancedEditMode) {
        if (experimentalAdvancedEditMode) {
            allTiles
        } else {
            allTiles.filterNot {
                it.category == com.example.model.TileCategory.WIDGET || com.example.ui.overlay.isAppWidgetTileId(it.id)
            }
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    val expandedCategories = remember { mutableStateMapOf<String, Boolean>() }
    fun isCatExpanded(catKey: String): Boolean = expandedCategories.getOrDefault(catKey, true)
    fun toggleCatExpanded(catKey: String) {
        expandedCategories[catKey] = !isCatExpanded(catKey)
    }

    // Definition of ADB/Root required tiles
    val requiresAdbRootSet = remember {
        setOf(
            "wifi", "cellular", "hotspot", "location", "airplane", "nfc",
            "battery_saver", "dnd", "dark_mode", "aod", "ambient_display",
            "screenshot", "screenrecord", "cpu_info", "fps_info", "sound_search",
            "bluetooth", "caffeine", "heads_up", "reading_mode"
        )
    }

    val filteredTiles = remember(visibleUniverseTiles, searchQuery) {
        if (searchQuery.isBlank()) {
            visibleUniverseTiles
        } else {
            val q = searchQuery.trim().lowercase()
            visibleUniverseTiles.filter {
                it.label.lowercase().contains(q) ||
                it.subtitle.lowercase().contains(q) ||
                it.id.lowercase().contains(q)
            }
        }
    }

    val colorScheme = MaterialTheme.colorScheme
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val isMaterial2 = com.example.ui.theme.LocalIsMaterial2Settings.current
    val screenBg = com.example.ui.theme.getSettingsScreenBackgroundColor(isDark)
    val cardBg = com.example.ui.theme.getSettingsCardBackgroundColor(isDark)
    val inputBg = com.example.ui.theme.getSettingsInputContainerColor(isDark)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(screenBg)
            .padding(
                horizontal = if (isMaterial2) 0.dp else 16.dp,
                vertical = if (isMaterial2) 8.dp else 16.dp
            )
            .verticalScroll(rememberScrollState())
            .testTag("tile_visibility_screen"),
        verticalArrangement = Arrangement.spacedBy(if (isMaterial2) 0.dp else VisibilityCardShapes.CardSpacing)
    ) {
        // Section Header with Monet Pill Badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isMaterial2) 16.dp else 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "TILE VISIBILITY & BLACKLIST",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
                color = colorScheme.primary
            )

            Surface(
                color = colorScheme.secondaryContainer,
                shape = RoundedCornerShape(if (isMaterial2) 4.dp else 8.dp)
            ) {
                val visibleCount = remember(visibleUniverseTiles, hiddenTileIds) {
                    visibleUniverseTiles.count { it.id !in hiddenTileIds }
                }
                Text(
                    text = "$visibleCount/${visibleUniverseTiles.size} Visible in App",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        // Search Bar with Monet / Material 2 Styling
        TextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isMaterial2) 16.dp else 0.dp,
                    vertical = if (isMaterial2) 6.dp else 0.dp
                )
                .then(
                    if (isMaterial2) {
                        Modifier.border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(4.dp))
                    } else {
                        Modifier
                    }
                ),
            placeholder = {
                Text(
                    text = "Search tiles",
                    fontSize = 13.sp,
                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    ExpressiveIconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            shape = if (isMaterial2) RoundedCornerShape(4.dp) else CircleShape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = inputBg,
                unfocusedContainerColor = inputBg,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                focusedTextColor = colorScheme.onSurface,
                unfocusedTextColor = colorScheme.onSurface
            ),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(2.dp))

        // Smart Suggestion Action Card
        SettingsCard(
            shape = VisibilityCardShapes.SingleCard,
            canPin = false,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(com.example.ui.theme.settingsOptionIconBackground(colorScheme.primary)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = com.example.ui.theme.settingsOptionIconTint(colorScheme.onPrimary),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    SettingsTitleDescription(
                        title = "Compatibility Auto-Hide",
                        titleColor = colorScheme.onSurface,
                        description = "Mode: ${privilegeMode.badge}",
                        descriptionFontWeight = FontWeight.Medium,
                        descriptionColor = colorScheme.primary
                    )
                }

                Text(
                    text = "Automatically hide tiles that are unsupported in your current operational mode (${privilegeMode.badge}) to declutter your Quick Settings panel.",
                    fontSize = 12.sp,
                    lineHeight = SettingsTypographyDefaults.compactLineHeight(12.sp),
                    style = SettingsTypographyDefaults.CompactTextStyle,
                    color = colorScheme.onSurfaceVariant
                )

                ExpressiveButton(
                    onClick = { viewModel.applySmartHideUnsupportedTiles() },
                    restingCorner = 50.dp,
                    pressedCorner = 12.dp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Smart Hide Unsupported Tiles",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // List of Tiles Heading
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (isMaterial2) 16.dp else 4.dp,
                    end = if (isMaterial2) 16.dp else 4.dp,
                    top = 8.dp,
                    bottom = 2.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "TILES (${filteredTiles.size})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = colorScheme.onSurfaceVariant
            )

            if (hiddenTileIds.isNotEmpty()) {
                Surface(
                    color = colorScheme.errorContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(if (isMaterial2) 4.dp else 6.dp)
                ) {
                    Text(
                        text = "${hiddenTileIds.size} Blacklisted",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // Group tiles by category with expandable headers and icons
        val categoriesWithTiles = remember(filteredTiles) {
            val grouped = filteredTiles.groupBy { it.category }
            val orderedCats = listOf(
                com.example.model.TileCategory.CONNECTIVITY,
                com.example.model.TileCategory.HARDWARE,
                com.example.model.TileCategory.AUDIO_DISPLAY,
                com.example.model.TileCategory.SYSTEM,
                com.example.model.TileCategory.THIRD_PARTY,
                com.example.model.TileCategory.EXTERNAL,
                com.example.model.TileCategory.COMPLICATION,
                com.example.model.TileCategory.WIDGET
            ).distinctBy { if (it == com.example.model.TileCategory.EXTERNAL) com.example.model.TileCategory.THIRD_PARTY else it }

            val result = mutableListOf<Pair<com.example.model.TileCategory, List<com.example.model.QsTileModel>>>()
            for (cat in orderedCats) {
                val list = grouped[cat]
                if (!list.isNullOrEmpty()) {
                    result.add(cat to list)
                }
            }
            for ((cat, list) in grouped) {
                if (result.none { it.first == cat } && list.isNotEmpty()) {
                    result.add(cat to list)
                }
            }
            result
        }

        if (categoriesWithTiles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (searchQuery.isBlank()) "No tiles available" else "No tiles match \"$searchQuery\"",
                    fontSize = 13.sp,
                    color = colorScheme.onSurfaceVariant
                )
            }
        } else {
            categoriesWithTiles.forEach { (category, tilesInCat) ->
                val isCatExp = isCatExpanded(category.name)
                if (isMaterial2) {
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = colorScheme.outlineVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                Surface(
                    onClick = { toggleCatExpanded(category.name) },
                    shape = if (isMaterial2) RectangleShape else RoundedCornerShape(12.dp),
                    color = if (isMaterial2) Color.Transparent else colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (isMaterial2) 2.dp else 10.dp, bottom = if (isMaterial2) 0.dp else 4.dp)
                        .testTag("visibility_category_${category.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isMaterial2) 16.dp else 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            if (!isMaterial2) {
                                Icon(
                                    imageVector = category.icon,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = if (isMaterial2) "${category.title} (${tilesInCat.size})" else "${category.title.uppercase()} (${tilesInCat.size})",
                                fontSize = if (isMaterial2) 13.sp else 11.sp,
                                fontWeight = if (isMaterial2) FontWeight.Medium else FontWeight.Bold,
                                letterSpacing = if (isMaterial2) 0.1.sp else 0.8.sp,
                                color = colorScheme.primary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val hiddenInCat = tilesInCat.count { hiddenTileIds.contains(it.id) }
                            if (hiddenInCat > 0) {
                                Surface(
                                    color = colorScheme.errorContainer.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(if (isMaterial2) 4.dp else 6.dp)
                                ) {
                                    Text(
                                        text = "$hiddenInCat Hidden",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (isCatExp) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = if (isCatExp) "Collapse ${category.title}" else "Expand ${category.title}",
                                tint = colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = isCatExp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(if (isMaterial2) 0.dp else 4.dp)
                    ) {
                        tilesInCat.forEachIndexed { index, tile ->
                            val isHidden = hiddenTileIds.contains(tile.id)
                            val requiresAdbRoot = requiresAdbRootSet.contains(tile.id)
                            val isUnsupported = requiresAdbRoot && privilegeMode == PrivilegeMode.STANDARD

                            // Card shape with 5dp inner corners
                            val cardShape = when {
                                tilesInCat.size == 1 -> VisibilityCardShapes.SingleCard
                                index == 0 -> VisibilityCardShapes.TopCard
                                index == tilesInCat.size - 1 -> VisibilityCardShapes.BottomCard
                                else -> VisibilityCardShapes.CenterCard
                            }

                            SettingsCard(
                                shape = cardShape,
                                canPin = false,
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isHidden) screenBg else cardBg
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("visibility_tile_${tile.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    // Tile Details & Icon
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        // Tile Icon with Active QS Tile primary background and white icon
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    com.example.ui.theme.settingsOptionIconBackground(
                                                        if (isHidden) {
                                                            colorScheme.primary.copy(alpha = 0.35f)
                                                        } else {
                                                            colorScheme.primary
                                                        }
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val isThirdParty = tile.isExternal || tile.category == com.example.model.TileCategory.THIRD_PARTY || tile.id.contains("/")
                                            val iconTint = com.example.ui.theme.settingsOptionIconTint(
                                                material3Tint = colorScheme.onPrimary,
                                                material2Tint = if (isHidden) colorScheme.primary.copy(alpha = 0.35f) else colorScheme.primary
                                            )

                                            if (isThirdParty) {
                                                val pkg = tile.packageName ?: if (tile.id.contains("/")) tile.id.substringBefore('/') else null
                                                val cls = tile.serviceClassName ?: if (tile.id.contains("/")) tile.id.substringAfter('/') else null
                                                ExternalTileIcon(
                                                    packageName = pkg,
                                                    serviceClassName = cls,
                                                    tintColor = iconTint,
                                                    contentDescription = tile.label,
                                                    fallbackDrawable = tile.externalDrawable,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            } else {
                                                tile.iconVector?.let { vector ->
                                                    Icon(
                                                        imageVector = vector,
                                                        contentDescription = tile.label,
                                                        tint = iconTint,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                } ?: Icon(
                                                    imageVector = Icons.Default.Settings,
                                                    contentDescription = tile.label,
                                                    tint = iconTint,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        // Label, Subtitle & Badges
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(SettingsTypographyDefaults.TitleDescriptionSpacing)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = tile.label,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    lineHeight = SettingsTypographyDefaults.compactLineHeight(13.sp),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                    style = SettingsTypographyDefaults.CompactTextStyle,
                                                    color = if (isHidden) {
                                                        colorScheme.onSurface.copy(alpha = 0.5f)
                                                    } else {
                                                        colorScheme.onSurface
                                                    }
                                                )

                                                if (tile.isExternal) {
                                                    Surface(
                                                        color = colorScheme.tertiaryContainer,
                                                        contentColor = colorScheme.onTertiaryContainer,
                                                        shape = if (isMaterial2) RoundedCornerShape(4.dp) else CircleShape
                                                    ) {
                                                        Text(
                                                            text = "3rd Party",
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Text(
                                                text = tile.subtitle,
                                                fontSize = 11.sp,
                                                lineHeight = SettingsTypographyDefaults.compactLineHeight(11.sp),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = SettingsTypographyDefaults.CompactTextStyle,
                                                color = colorScheme.onSurfaceVariant.copy(alpha = if (isHidden) 0.5f else 0.75f)
                                            )

                                            // Privilege / Support Badges with Monet styling
                                            Row(
                                                modifier = Modifier.padding(top = 2.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (isUnsupported) {
                                                    Surface(
                                                        color = colorScheme.errorContainer,
                                                        contentColor = colorScheme.onErrorContainer,
                                                        shape = if (isMaterial2) RoundedCornerShape(4.dp) else CircleShape
                                                    ) {
                                                        Text(
                                                            text = "Unsupported in Standard Mode",
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                } else {
                                                    val (badgeBg, badgeTextCol, badgeText) = if (requiresAdbRoot) {
                                                        Triple(colorScheme.primaryContainer, colorScheme.onPrimaryContainer, "Requires ADB/Root")
                                                    } else {
                                                        Triple(colorScheme.secondaryContainer, colorScheme.onSecondaryContainer, "Standard API")
                                                    }
                                                    Surface(
                                                        color = badgeBg,
                                                        contentColor = badgeTextCol,
                                                        shape = if (isMaterial2) RoundedCornerShape(4.dp) else CircleShape
                                                    ) {
                                                        Text(
                                                            text = badgeText,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    // Show / Hide Switch with Monet colors
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (isHidden) "Hidden" else "Visible",
                                            tint = if (isHidden) colorScheme.outline else colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Switch(
                                            checked = !isHidden,
                                            onCheckedChange = { isVisible ->
                                                viewModel.setTileHidden(tile.id, !isVisible)
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = colorScheme.onPrimary,
                                                checkedTrackColor = colorScheme.primary,
                                                uncheckedThumbColor = colorScheme.outline,
                                                uncheckedTrackColor = colorScheme.surfaceVariant
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}
