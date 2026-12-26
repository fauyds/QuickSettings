package com.example.ui.customizer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.animateContentSize
import androidx.compose.runtime.collectAsState
import com.example.ui.theme.ExpressiveButton
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveSurfaceButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.key

object CustomizeNavigationState {
    var selectedCategory by mutableStateOf<CustomizeCategory?>(null)
    var selectedDesignSubPage by mutableStateOf<QsDesignSubPage?>(null)
    var selectedTweaksSubPage by mutableStateOf<QsTweaksSubPage?>(null)

    private val scrollPositions = mutableMapOf<String, Int>()

    fun getScrollPosition(key: String): Int = scrollPositions[key] ?: 0

    fun saveScrollPosition(key: String, position: Int) {
        if (position >= 0) {
            scrollPositions[key] = position
        }
    }

    fun reset() {
        selectedCategory = null
        selectedDesignSubPage = null
        selectedTweaksSubPage = null
        scrollPositions.clear()
    }
}

@Composable
fun CustomizeScreen(modifier: Modifier = Modifier) {
    val selectedCategory = CustomizeNavigationState.selectedCategory
    val selectedDesignSubPage = CustomizeNavigationState.selectedDesignSubPage
    val selectedTweaksSubPage = CustomizeNavigationState.selectedTweaksSubPage

    // Intercept back button cleanly across 3 levels: Sub-page -> Category Bento Hub -> Main Categories
    BackHandler(enabled = selectedCategory != null) {
        when {
            selectedCategory == CustomizeCategory.QS_DESIGN && selectedDesignSubPage != null -> {
                CustomizeNavigationState.selectedDesignSubPage = null
            }
            selectedCategory == CustomizeCategory.QS_TWEAKS && selectedTweaksSubPage != null -> {
                CustomizeNavigationState.selectedTweaksSubPage = null
            }
            else -> {
                CustomizeNavigationState.selectedCategory = null
                CustomizeNavigationState.selectedDesignSubPage = null
                CustomizeNavigationState.selectedTweaksSubPage = null
            }
        }
    }

    val isMaterial2 = com.example.ui.theme.LocalIsMaterial2Settings.current
    val listCardSpacing = if (isMaterial2) 0.dp else CustomizeCardShapes.CardSpacing

    CompositionLocalProvider(
        LocalTextStyle provides LocalTextStyle.current.copy(
            platformStyle = SettingsTypographyDefaults.CompactPlatformStyle,
            lineHeightStyle = SettingsTypographyDefaults.CompactLineHeightStyle
        )
    ) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(com.example.ui.theme.getSettingsScreenBackgroundColor(com.example.ui.theme.LocalIsDarkTheme.current))
        ) {
        val hiddenIds by com.example.data.PanelPreferences.hiddenFeatures.collectAsState()
        var showHiddenFeaturesDialog by remember { mutableStateOf(false) }

        AnimatedContent(
            targetState = selectedCategory,
            transitionSpec = {
                ExpressiveMotion.screenTransition(isForward = targetState != null)
            },
            contentKey = { it != null },
            label = "customize_category_transition",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { activeCategoryState ->
        if (activeCategoryState == null) {
            // ==========================================
            // SCREEN 1: CATEGORY BUTTONS HUB (NO TABS)
            // ==========================================
            val pinnedIds by com.example.data.PanelPreferences.pinnedFeatures.collectAsState()
            var globalSearchQuery by remember { mutableStateOf("") }
            val allCategories = listOf(
                CustomizeCategory.HEADS_UP,
                CustomizeCategory.HEADS_UP_DESIGN,
                CustomizeCategory.BASIC,
                CustomizeCategory.QS_DESIGN,
                CustomizeCategory.QS_TWEAKS,
                CustomizeCategory.THEMES,
                CustomizeCategory.MISCELLANEOUS,
                CustomizeCategory.ABOUT
            )
            val pinnedCategories = remember(pinnedIds, hiddenIds) {
                allCategories.filter {
                    pinnedIds.contains("cat_${it.name.lowercase()}") &&
                        !HiddenFeatureCatalog.isCategoryHidden(it, hiddenIds)
                }
            }
            val unpinnedCategories = remember(pinnedIds, hiddenIds) {
                allCategories.filter {
                    !pinnedIds.contains("cat_${it.name.lowercase()}") &&
                        !HiddenFeatureCatalog.isCategoryHidden(it, hiddenIds)
                }
            }

            val matchingFeatures = remember(globalSearchQuery, hiddenIds) {
                val tokens = globalSearchQuery.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                if (tokens.isEmpty()) emptyList()
                else FavoriteFeature.entries.filter { feat ->
                    feat.isSearchable &&
                        !HiddenFeatureCatalog.isSearchFeatureHidden(feat, hiddenIds) &&
                        tokens.all { token ->
                            feat.title.contains(token, ignoreCase = true) ||
                                feat.description.contains(token, ignoreCase = true) ||
                                feat.category.title.contains(token, ignoreCase = true) ||
                                feat.keywords.contains(token, ignoreCase = true)
                        }
                }
            }

            val hubScrollState = rememberScrollState(initial = CustomizeNavigationState.getScrollPosition("hub"))
            LaunchedEffect(hubScrollState.value) {
                CustomizeNavigationState.saveScrollPosition("hub", hubScrollState.value)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isMaterial2) 0.dp else 16.dp)
                    .verticalScroll(hubScrollState)
                    .animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(listCardSpacing)
            ) {
                // Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = 16.dp,
                            bottom = 4.dp,
                            start = if (isMaterial2) 16.dp else 4.dp,
                            end = if (isMaterial2) 16.dp else 4.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isMaterial2) "Customize" else "CUSTOMIZE",
                            fontSize = if (isMaterial2) 20.sp else 11.sp,
                            fontWeight = if (isMaterial2) FontWeight.Medium else FontWeight.Bold,
                            letterSpacing = if (isMaterial2) 0.15.sp else 1.1.sp,
                            lineHeight = SettingsTypographyDefaults.compactLineHeight(if (isMaterial2) 20.sp else 11.sp),
                            style = SettingsTypographyDefaults.CompactTextStyle,
                            color = if (isMaterial2) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
                        )

                        ExpressiveSurfaceButton(
                            onClick = { showHiddenFeaturesDialog = true },
                            restingCorner = 50.dp,
                            pressedCorner = 12.dp,
                            pressedScale = 0.93f,
                            color = if (hiddenIds.isNotEmpty()) {
                                com.example.ui.theme.ExpressiveTheme.colors.buttonPrimary
                            } else {
                                com.example.ui.theme.getSettingsInputContainerColor(com.example.ui.theme.LocalIsDarkTheme.current)
                            },
                            border = if (isMaterial2 && hiddenIds.isEmpty()) {
                                androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            } else null,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .testTag("show_hidden_features_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Visibility,
                                    contentDescription = "Show hidden features",
                                    tint = if (hiddenIds.isNotEmpty()) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (hiddenIds.isNotEmpty()) {
                                        "Show Hidden (${hiddenIds.size})"
                                    } else {
                                        "Show Hidden Features"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (hiddenIds.isNotEmpty()) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                    Text(
                        text = "Select a category to customize Quick Settings (Hold any category or option to pin or hide it)",
                        fontSize = 13.sp,
                        lineHeight = SettingsTypographyDefaults.compactLineHeight(13.sp),
                        style = SettingsTypographyDefaults.CompactTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val isDark = com.example.ui.theme.LocalIsDarkTheme.current
                val cardBackgroundColor = com.example.ui.theme.getSettingsCardBackgroundColor(isDark)

                    val searchContainerColor = if (isMaterial2) {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    } else {
                        cardBackgroundColor
                    }
                    // Global Search Bar across all settings and features
                    OutlinedTextField(
                        value = globalSearchQuery,
                        onValueChange = { globalSearchQuery = it },
                        placeholder = { Text("Search all toggles & features...", fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (globalSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { globalSearchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = if (isMaterial2) RoundedCornerShape(4.dp) else CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = if (isMaterial2) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                            unfocusedBorderColor = if (isMaterial2) MaterialTheme.colorScheme.outlineVariant else androidx.compose.ui.graphics.Color.Transparent,
                            disabledBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                            errorBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                            focusedContainerColor = searchContainerColor,
                            unfocusedContainerColor = searchContainerColor,
                            disabledContainerColor = searchContainerColor,
                            errorContainerColor = searchContainerColor
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (isMaterial2) 16.dp else 0.dp,
                                vertical = 4.dp
                            )
                            .testTag("global_customize_search_input")
                    )

                AnimatedContent(
                    targetState = globalSearchQuery.isNotBlank(),
                    transitionSpec = {
                        fadeIn(animationSpec = ExpressiveMotion.effectsDefault()) togetherWith
                            fadeOut(animationSpec = ExpressiveMotion.effectsFast())
                    },
                    label = "customize_search_transition",
                    modifier = Modifier.fillMaxWidth()
                ) { isSearching ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(listCardSpacing)
                ) {
                if (isSearching) {
                    Text(
                        text = "SEARCH RESULTS (${matchingFeatures.size})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp, start = 4.dp)
                    )
                    if (matchingFeatures.isEmpty()) {
                        Surface(
                            shape = CustomizeCardShapes.SingleCard,
                            color = cardBackgroundColor,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No matching toggles or features found",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        matchingFeatures.forEachIndexed { index, feat ->
                            val cardShape = CustomizeCardShapes.getShapeForIndex(index, matchingFeatures.size)
                            GenericPinnedFeatureCard(
                                feature = feat,
                                shape = cardShape,
                                showPinnedBadge = false,
                                modifier = Modifier.testTag("search_result_${feat.id}")
                            )
                        }
                    }
                } else {
                    if (pinnedCategories.isNotEmpty()) {
                        Text(
                            text = "PINNED CATEGORIES",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp)
                        )
                        CustomizeCategoryBentoGrid(
                            categories = pinnedCategories,
                            onSelectCategory = { category ->
                                CustomizeNavigationState.saveScrollPosition("cat_${category.name}", 0)
                                CustomizeNavigationState.selectedDesignSubPage = null
                                CustomizeNavigationState.selectedTweaksSubPage = null
                                CustomizeNavigationState.selectedCategory = category
                            },
                            gridTestTag = "pinned_customize_bento_grid"
                        )
                    }

                    if (pinnedCategories.isEmpty() && unpinnedCategories.isEmpty()) {
                        Surface(
                            shape = CustomizeCardShapes.SingleCard,
                            color = cardBackgroundColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("all_categories_hidden_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VisibilityOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "All categories are hidden",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                ExpressiveButton(
                                    onClick = { showHiddenFeaturesDialog = true },
                                    restingCorner = 50.dp,
                                    pressedCorner = 12.dp,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = com.example.ui.theme.ExpressiveTheme.colors.buttonPrimary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("restore_categories_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Visibility,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Show Hidden Features", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    if (unpinnedCategories.isNotEmpty()) {
                        if (pinnedCategories.isNotEmpty()) {
                            Text(
                                text = "ALL CATEGORIES",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 10.dp, bottom = 2.dp, start = 4.dp)
                            )
                        }
                        CustomizeCategoryBentoGrid(
                            categories = unpinnedCategories,
                            onSelectCategory = { category ->
                                CustomizeNavigationState.saveScrollPosition("cat_${category.name}", 0)
                                CustomizeNavigationState.selectedDesignSubPage = null
                                CustomizeNavigationState.selectedTweaksSubPage = null
                                CustomizeNavigationState.selectedCategory = category
                            },
                            gridTestTag = "customize_bento_grid"
                        )
                    }
                }
                }
                }

                Spacer(modifier = Modifier.height(48.dp))
            }
        } else {
            // ==========================================
            // SCREEN 2: DEDICATED CATEGORY VIEW (NO TABS)
            // ==========================================
            val activeCategory = activeCategoryState
            val activeDesignSubPage = if (activeCategory == CustomizeCategory.QS_DESIGN) selectedDesignSubPage else null
            val activeTweaksSubPage = if (activeCategory == CustomizeCategory.QS_TWEAKS) selectedTweaksSubPage else null
            val currentScreenTitle = activeDesignSubPage?.title ?: activeTweaksSubPage?.title ?: activeCategory.title
            val currentBreadcrumb = when {
                activeDesignSubPage != null -> activeCategory.title.uppercase()
                activeTweaksSubPage != null -> activeCategory.title.uppercase()
                else -> null
            }
            val currentScreenKey = when {
                activeCategory == CustomizeCategory.QS_DESIGN && activeDesignSubPage != null -> "qs_design_${activeDesignSubPage.name}"
                activeCategory == CustomizeCategory.QS_TWEAKS && activeTweaksSubPage != null -> "qs_tweaks_${activeTweaksSubPage.name}"
                else -> "cat_${activeCategory.name}"
            }
            val categoryScrollState = key(currentScreenKey) {
                val initialPos = remember { CustomizeNavigationState.getScrollPosition(currentScreenKey) }
                rememberScrollState(initial = initialPos)
            }
            LaunchedEffect(categoryScrollState.value, currentScreenKey) {
                CustomizeNavigationState.saveScrollPosition(currentScreenKey, categoryScrollState.value)
            }
            val isScrolledToTop = categoryScrollState.value == 0

            val navigateBackOneLevel: () -> Unit = {
                when {
                    activeCategory == CustomizeCategory.QS_DESIGN && selectedDesignSubPage != null -> {
                        CustomizeNavigationState.selectedDesignSubPage = null
                    }
                    activeCategory == CustomizeCategory.QS_TWEAKS && selectedTweaksSubPage != null -> {
                        CustomizeNavigationState.selectedTweaksSubPage = null
                    }
                    else -> {
                        CustomizeNavigationState.selectedCategory = null
                        CustomizeNavigationState.selectedDesignSubPage = null
                        CustomizeNavigationState.selectedTweaksSubPage = null
                    }
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
            if (isMaterial2) {
                // Classic Material Design 2 elevated 56dp Top App Bar
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shadowElevation = 4.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = navigateBackOneLevel,
                            modifier = Modifier.testTag("back_to_categories_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            if (currentBreadcrumb != null) {
                                Text(
                                    text = currentBreadcrumb,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = currentScreenTitle,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (hiddenIds.isNotEmpty()) {
                            ExpressiveSurfaceButton(
                                onClick = { showHiddenFeaturesDialog = true },
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .defaultMinSize(minHeight = 36.dp)
                                    .testTag("category_show_hidden_features_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Visibility,
                                        contentDescription = "Show hidden features",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Hidden (${hiddenIds.size})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Top Header: Back Button and Dynamic Title
                // When scrolled down, title appears in the top app bar row beside the back button (like Android Settings)
                // When scrolled to the very top, header expands with large title below the back button
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(com.example.ui.theme.getSettingsScreenBackgroundColor(com.example.ui.theme.LocalIsDarkTheme.current))
                ) {
                    // Top Row: Back button and collapsed title
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val isDark = com.example.ui.theme.LocalIsDarkTheme.current
                        // Circle Back Button in corner with shrink, bounce, and corner morphing
                        ExpressiveSurfaceButton(
                            onClick = navigateBackOneLevel,
                            restingCorner = 24.dp,
                            pressedCorner = 10.dp,
                            pressedScale = 0.88f,
                            color = com.example.ui.theme.getSettingsCardBackgroundColor(isDark),
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("back_to_categories_btn")
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        // Collapsed title shown only when scrolled down (not at very top)
                        Box(modifier = Modifier.weight(1f)) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = !isScrolledToTop,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Text(
                                    text = currentScreenTitle,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 26.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (hiddenIds.isNotEmpty()) {
                            ExpressiveSurfaceButton(
                                onClick = { showHiddenFeaturesDialog = true },
                                restingCorner = 50.dp,
                                pressedCorner = 12.dp,
                                pressedScale = 0.93f,
                                color = com.example.ui.theme.ExpressiveTheme.colors.buttonPrimary,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 36.dp)
                                    .testTag("category_show_hidden_features_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Visibility,
                                        contentDescription = "Show hidden features",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Hidden (${hiddenIds.size})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Expanded Section: Shown only when scrolled to the very top
                    AnimatedVisibility(
                        visible = isScrolledToTop,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        AnimatedContent(
                            targetState = Pair(currentBreadcrumb, currentScreenTitle),
                            transitionSpec = {
                                ExpressiveMotion.tabTransition(isForward = targetState.first != null)
                            },
                            label = "category_title_transition"
                        ) { (crumb, title) ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (crumb != null) {
                                    Text(
                                        text = crumb,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.1.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                // Large Category Title (as seen in Android Settings)
                                Text(
                                    text = title,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.5).sp,
                                    lineHeight = 38.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Scrollable Content for Active Category Only
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = if (isMaterial2) 0.dp else 16.dp)
                    .padding(top = if (isMaterial2) 4.dp else 0.dp)
                    .verticalScroll(categoryScrollState),
                verticalArrangement = if (activeCategory == CustomizeCategory.BASIC && !isMaterial2) Arrangement.Center else Arrangement.spacedBy(listCardSpacing),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (activeCategory) {
                    CustomizeCategory.HEADS_UP -> HeadsUpSection()
                    CustomizeCategory.HEADS_UP_DESIGN -> HeadsUpDesignSection()
                    CustomizeCategory.BASIC -> BasicSettingsSection()
                    CustomizeCategory.QS_DESIGN -> {
                        AnimatedContent(
                            targetState = activeDesignSubPage,
                            transitionSpec = {
                                ExpressiveMotion.screenTransition(isForward = targetState != null)
                            },
                            label = "qs_design_subpage_transition",
                            modifier = Modifier.fillMaxWidth()
                        ) { subPage ->
                            if (subPage == null) {
                                QsDesignBentoHub(
                                    onSelectSubPage = {
                                        CustomizeNavigationState.saveScrollPosition("qs_design_${it.name}", 0)
                                        CustomizeNavigationState.selectedDesignSubPage = it
                                    }
                                )
                            } else {
                                QsDesignSection(subPage = subPage)
                            }
                        }
                    }
                    CustomizeCategory.QS_TWEAKS -> {
                        AnimatedContent(
                            targetState = activeTweaksSubPage,
                            transitionSpec = {
                                ExpressiveMotion.screenTransition(isForward = targetState != null)
                            },
                            label = "qs_tweaks_subpage_transition",
                            modifier = Modifier.fillMaxWidth()
                        ) { subPage ->
                            if (subPage == null) {
                                QsTweaksBentoHub(
                                    onSelectSubPage = {
                                        CustomizeNavigationState.saveScrollPosition("qs_tweaks_${it.name}", 0)
                                        CustomizeNavigationState.selectedTweaksSubPage = it
                                    }
                                )
                            } else {
                                QsTweaksSection(subPage = subPage)
                            }
                        }
                    }
                    CustomizeCategory.THEMES -> ThemesSection()
                    CustomizeCategory.MISCELLANEOUS -> MiscellaneousSection()
                    CustomizeCategory.ABOUT -> AboutSection()
                    CustomizeCategory.DEBUG -> MiscellaneousSection()
                    CustomizeCategory.TRIGGER -> MiscellaneousSection()
                    CustomizeCategory.GESTURES -> MiscellaneousSection()
                    CustomizeCategory.PERFORMANCE -> MiscellaneousSection()
                }

                if (activeCategory != CustomizeCategory.BASIC) {
                    Spacer(modifier = Modifier.height(48.dp))
                }
            }
            }
        }
        }

        if (showHiddenFeaturesDialog) {
            HiddenFeaturesDialog(onDismiss = { showHiddenFeaturesDialog = false })
        }
    }
}
}

/**
 * Category Button Card displayed on the main Customize screen
 * (Icons in circles on left, inside corners 5dp, 4dp spacing, no item indicator on right)
 */
@Composable
fun CategoryButton(
    category: CustomizeCategory,
    itemCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CustomizeCardShapes.SingleCard
) {
    val categoryId = "cat_${category.name.lowercase()}"
    val isMaterial2 = com.example.ui.theme.LocalIsMaterial2Settings.current
    SettingsCard(
        shape = shape,
        onClick = onClick,
        featureId = categoryId,
        featureTitle = category.title,
        modifier = modifier.testTag("category_btn_${category.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Icon on the left (no circular background in Material 2 mode)
            Box(
                modifier = Modifier
                    .size(if (isMaterial2) 24.dp else 42.dp)
                    .clip(CircleShape)
                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primary)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = null,
                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimary),
                    modifier = Modifier.size(if (isMaterial2) 24.dp else 22.dp)
                )
            }

            // Category Title & Description
            SettingsTitleDescription(
                title = category.title,
                description = category.description,
                modifier = Modifier.weight(1f),
                titleFontSize = 15.sp,
                descriptionFontSize = 12.sp
            )

            // Chevron Arrow on the right
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
