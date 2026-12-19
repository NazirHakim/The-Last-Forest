package com.example.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.data.PlayerProfileEntity
import com.example.game.model.CharacterCosmetic
import com.example.game.model.GameTheme
import com.example.game.model.RunnerEffect
import com.example.game.model.SceneryKit
import com.example.game.ui.components.WandererLevelPreview
import com.example.ui.theme.ForestNight
import com.example.ui.theme.ForestVoid
import kotlinx.coroutines.launch

private sealed interface PendingPurchase {
    val label: String
    val cost: Int
    data class ThemeItem(val theme: GameTheme) : PendingPurchase {
        override val label: String = theme.displayName
        override val cost: Int = theme.unlockPointsCost
    }
    data class CosmeticItem(val cosmetic: CharacterCosmetic) : PendingPurchase {
        override val label: String = cosmetic.displayName
        override val cost: Int = cosmetic.unlockPointsCost
    }
    data class EffectItem(val effect: RunnerEffect) : PendingPurchase {
        override val label: String = effect.displayName
        override val cost: Int = effect.unlockPointsCost
    }
}

@Composable
fun ThemesScreen(
    profile: PlayerProfileEntity,
    initialTab: Int = 0,
    shopMessage: String? = null,
    onSelectOrBuyTheme: (GameTheme) -> Unit,
    onSelectOrBuyCosmetic: (CharacterCosmetic) -> Unit,
    onSelectOrBuyEffect: (RunnerEffect) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var pendingPurchase by remember { mutableStateOf<PendingPurchase?>(null) }

    val selectedTheme = GameTheme.fromId(profile.selectedThemeId)
    val selectedCosmetic = CharacterCosmetic.fromId(profile.selectedCosmeticId)
    val selectedEffect = RunnerEffect.fromId(profile.selectedEffectId)

    val unlockedThemes = remember(profile.unlockedThemesCsv, profile.selectedThemeId) {
        profile.unlockedThemesCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet() +
            setOf(GameTheme.DARK_SPOOKY.id, selectedTheme.id)
    }
    val unlockedCosmetics = remember(profile.unlockedCosmeticsCsv, profile.selectedCosmeticId) {
        profile.unlockedCosmeticsCsv.split(",").map { CharacterCosmetic.fromId(it.trim()).id }.toSet() +
            setOf(CharacterCosmetic.FOREST_EXPLORER.id, selectedCosmetic.id)
    }
    val unlockedEffects = remember(profile.unlockedEffectsCsv, profile.selectedEffectId) {
        profile.unlockedEffectsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet() +
            setOf(RunnerEffect.NONE.id, selectedEffect.id)
    }

    val points = profile.forestPoints
    val allWorlds = GameTheme.entries
    val initialPage = allWorlds.indexOf(selectedTheme).coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { allWorlds.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ForestVoid.copy(alpha = 0.97f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        // Header bar with Forest Points balance
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("themes_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "WORLD SELECT & SHOP",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = ForestNight,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                modifier = Modifier.testTag("shop_points_balance")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.Park,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "$points pts",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        TabRow(
            selectedTabIndex = selectedTab,
            modifier = Modifier.fillMaxWidth(),
            containerColor = ForestNight
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Worlds (${allWorlds.size})") },
                modifier = Modifier.testTag("shop_tab_themes")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Runner Lv 1-5") },
                modifier = Modifier.testTag("shop_tab_characters")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Effects") },
                modifier = Modifier.testTag("shop_tab_effects")
            )
        }

        if (shopMessage != null) {
            Spacer(Modifier.height(6.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Text(
                    text = shopMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        when (selectedTab) {
            // A. Cinematic Horizontal-Swiping 24-World Selector
            0 -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 36.dp),
                        pageSpacing = 16.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("world_selector_pager")
                    ) { page ->
                        val theme = allWorlds[page]
                        val unlocked = unlockedThemes.contains(theme.id) || theme.unlockPointsCost == 0
                        val isSelected = theme == selectedTheme
                        val accent = theme.composeAccent()
                        val canAfford = points >= theme.unlockPointsCost

                        Surface(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(20.dp)),
                            shape = RoundedCornerShape(20.dp),
                            color = ForestNight,
                            border = BorderStroke(
                                width = if (isSelected) 2.2.dp else 1.2.dp,
                                color = if (isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            )
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                // Large full-bleed cinematic preview background
                                RoadWorldPreviewArt(
                                    theme = theme,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Readable bottom-left scrim gradient for title, description & action button
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                0.0f to ForestVoid.copy(alpha = 0.88f),
                                                0.55f to ForestVoid.copy(alpha = 0.56f),
                                                1.0f to ForestVoid.copy(alpha = 0.16f)
                                            )
                                        )
                                )

                                // Top-right honest stage build status badge
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = ForestVoid.copy(alpha = 0.82f),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = if (theme.isFullCustomStage) "FULL 3D" else "BIOME KIT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (theme.isFullCustomStage) accent else Color.White.copy(alpha = 0.88f),
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    StatusBadge(
                                        unlocked = unlocked,
                                        isSelected = isSelected,
                                        price = theme.unlockPointsCost,
                                        canAfford = canAfford,
                                        accent = accent
                                    )
                                }

                                // Foreground details + outfit preview + Select/Unlock CTA
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(18.dp),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "WORLD ${theme.worldNumber.toString().padStart(2, '0')} / ${allWorlds.size}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = accent
                                        )
                                        Text(
                                            text = theme.displayName,
                                            style = MaterialTheme.typography.displaySmall,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = theme.subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.86f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Button(
                                                onClick = {
                                                    if (unlocked) {
                                                        onSelectOrBuyTheme(theme)
                                                    } else if (canAfford) {
                                                        pendingPurchase = PendingPurchase.ThemeItem(theme)
                                                    } else {
                                                        onSelectOrBuyTheme(theme)
                                                    }
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (isSelected) Color(0xFF284738) else accent,
                                                    contentColor = if (isSelected) accent else ForestVoid
                                                ),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("theme_card_${theme.id}")
                                            ) {
                                                Icon(
                                                    imageVector = when {
                                                        isSelected -> Icons.Filled.CheckCircle
                                                        unlocked -> Icons.Outlined.Park
                                                        else -> Icons.Filled.Lock
                                                    },
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = when {
                                                        isSelected -> "Equipped"
                                                        unlocked -> "Select World"
                                                        else -> "Unlock (${theme.unlockPointsCost} pts)"
                                                    },
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            }
                                            if (!unlocked && !canAfford) {
                                                Text(
                                                    text = "Need ${theme.unlockPointsCost - points} more pts",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White.copy(alpha = 0.72f)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.width(12.dp))

                                    // Compact equipped outfit preview pill
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = ForestVoid.copy(alpha = 0.74f),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxHeight(0.56f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            WandererLevelPreview(
                                                cosmetic = selectedCosmetic,
                                                modifier = Modifier.size(48.dp)
                                            )
                                            Text(
                                                text = "Lv ${selectedCosmetic.level}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accent
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Left / Right navigation chevrons (>= 48.dp touch target)
                    IconButton(
                        onClick = {
                            if (pagerState.currentPage > 0) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            }
                        },
                        enabled = pagerState.currentPage > 0,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .background(ForestVoid.copy(alpha = 0.72f), CircleShape)
                            .testTag("world_prev_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous world",
                            tint = if (pagerState.currentPage > 0) Color.White else Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            if (pagerState.currentPage < allWorlds.lastIndex) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                        },
                        enabled = pagerState.currentPage < allWorlds.lastIndex,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .background(ForestVoid.copy(alpha = 0.72f), CircleShape)
                            .testTag("world_next_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next world",
                            tint = if (pagerState.currentPage < allWorlds.lastIndex) Color.White else Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Quick indicator strip for all 24 worlds
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val current = pagerState.currentPage
                    val accent = allWorlds[current].composeAccent()
                    for (i in allWorlds.indices) {
                        val isCur = i == current
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .height(6.dp)
                                .width(if (isCur) 18.dp else 6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    when {
                                        isCur -> accent
                                        unlockedThemes.contains(allWorlds[i].id) || allWorlds[i].unlockPointsCost == 0 ->
                                            Color.White.copy(alpha = 0.45f)
                                        else -> Color.White.copy(alpha = 0.16f)
                                    }
                                )
                        )
                    }
                }
            }

            // B. Runner Progression (Levels 1-5)
            1 -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f).testTag("shop_characters_grid")
                ) {
                    items(CharacterCosmetic.entries) { cosmetic ->
                        val unlocked = unlockedCosmetics.contains(cosmetic.id) || cosmetic.unlockPointsCost == 0
                        val isSelected = cosmetic == selectedCosmetic
                        val accent = Color(cosmetic.scarfHex)
                        val canAfford = points >= cosmetic.unlockPointsCost

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (unlocked) {
                                        onSelectOrBuyCosmetic(cosmetic)
                                    } else if (canAfford) {
                                        pendingPurchase = PendingPurchase.CosmeticItem(cosmetic)
                                    } else {
                                        onSelectOrBuyCosmetic(cosmetic)
                                    }
                                }
                                .testTag("cosmetic_${cosmetic.id}"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) Color(0xFF163225) else ForestNight,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ForestVoid
                                ) {
                                    WandererLevelPreview(
                                        cosmetic = cosmetic,
                                        modifier = Modifier.padding(8.dp).size(56.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    StatusBadge(
                                        unlocked = unlocked,
                                        isSelected = isSelected,
                                        price = cosmetic.unlockPointsCost,
                                        canAfford = canAfford,
                                        accent = accent
                                    )
                                    Text(
                                        text = cosmetic.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = cosmetic.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // C. Special Visual Effects
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 250.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(RunnerEffect.entries) { effect ->
                        val unlocked = unlockedEffects.contains(effect.id) || effect.unlockPointsCost == 0
                        val isSelected = effect == selectedEffect
                        val accent = Color(effect.primaryHex)
                        val canAfford = points >= effect.unlockPointsCost

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (unlocked) {
                                        onSelectOrBuyEffect(effect)
                                    } else if (canAfford) {
                                        pendingPurchase = PendingPurchase.EffectItem(effect)
                                    } else {
                                        onSelectOrBuyEffect(effect)
                                    }
                                }
                                .testTag("effect_card_${effect.id}"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) Color(0xFF163225) else ForestNight,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(
                                            Brush.radialGradient(
                                                listOf(Color(effect.primaryHex), Color(effect.secondaryHex).copy(alpha = 0.25f))
                                            ),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    StatusBadge(
                                        unlocked = unlocked,
                                        isSelected = isSelected,
                                        price = effect.unlockPointsCost,
                                        canAfford = canAfford,
                                        accent = accent
                                    )
                                    Text(
                                        text = effect.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = effect.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val confirm = pendingPurchase
    if (confirm != null) {
        AlertDialog(
            onDismissRequest = { pendingPurchase = null },
            title = { Text("Unlock ${confirm.label}?") },
            text = { Text("Spend ${confirm.cost} Forest Points to permanently unlock and equip ${confirm.label}?") },
            confirmButton = {
                Button(
                    onClick = {
                        when (confirm) {
                            is PendingPurchase.ThemeItem -> onSelectOrBuyTheme(confirm.theme)
                            is PendingPurchase.CosmeticItem -> onSelectOrBuyCosmetic(confirm.cosmetic)
                            is PendingPurchase.EffectItem -> onSelectOrBuyEffect(confirm.effect)
                        }
                        pendingPurchase = null
                    },
                    modifier = Modifier.testTag("shop_confirm_purchase")
                ) {
                    Text("Unlock (${confirm.cost} pts)")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPurchase = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun RoadWorldPreviewArt(
    theme: GameTheme,
    modifier: Modifier = Modifier
) {
    val heroRes = when (theme) {
        GameTheme.DARK_SPOOKY -> R.drawable.img_world_dark_highway_1797694809452
        GameTheme.CYBERPUNK -> R.drawable.img_world_neon_city_1797694808617
        GameTheme.GREEN_DAYLIGHT -> R.drawable.img_world_village_life_1797694809887
        else -> null
    }
    if (heroRes != null) {
        Image(
            painter = painterResource(id = heroRes),
            contentDescription = "${theme.displayName} preview",
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
        return
    }

    val skyTop = Color(theme.skyTopColor)
    val skyBot = Color(theme.skyBottomColor)
    val fog = Color(theme.fogColor)
    val shoulder = Color(theme.groundPrimaryColor)
    val road = Color(theme.pathColor)
    val accent = Color(theme.accentGlowColor)
    val celestial = Color(theme.celestialColor)
    val propColor = Color(theme.trunkColor)

    Canvas(modifier = modifier.background(skyTop)) {
        val w = size.width
        val h = size.height
        val horizonY = h * 0.50f

        drawRect(
            brush = Brush.verticalGradient(listOf(skyTop, skyBot)),
            size = Size(w, horizonY + 12f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(celestial.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(w * 0.68f, h * 0.24f),
                radius = h * 0.26f
            ),
            radius = h * 0.26f,
            center = Offset(w * 0.68f, h * 0.24f)
        )
        drawCircle(color = celestial.copy(alpha = 0.90f), radius = h * 0.06f, center = Offset(w * 0.68f, h * 0.24f))

        // Horizon mist + shoulder terrain
        drawRect(
            brush = Brush.verticalGradient(listOf(fog.copy(alpha = 0.85f), shoulder)),
            topLeft = Offset(0f, horizonY),
            size = Size(w, h - horizonY)
        )

        // Clean perspective road corridor (NO center stripes)
        val roadPath = Path().apply {
            moveTo(w * 0.56f, horizonY)
            lineTo(w * 0.62f, horizonY)
            lineTo(w * 0.90f, h)
            lineTo(w * 0.30f, h)
            close()
        }
        drawPath(roadPath, color = road)

        // Subtle biome silhouettes flanking the road
        when (theme.sceneryKit) {
            SceneryKit.NEON_CITY, SceneryKit.CITY_URBAN -> {
                val heights = floatArrayOf(0.32f, 0.42f, 0.26f, 0.36f)
                for (i in heights.indices) {
                    val bx = w * (if (i < 2) 0.14f + i * 0.12f else 0.72f + (i - 2) * 0.11f)
                    val bh = h * heights[i]
                    drawRect(color = propColor.copy(alpha = 0.85f), topLeft = Offset(bx, horizonY - bh * 0.65f), size = Size(w * 0.09f, bh))
                    drawRect(color = accent.copy(alpha = 0.75f), topLeft = Offset(bx + 6f, horizonY - bh * 0.52f), size = Size(w * 0.015f, bh * 0.45f))
                }
            }
            SceneryKit.UNDERGROUND_TUNNEL -> {
                drawRect(color = Color.Black.copy(alpha = 0.28f), size = Size(w, h * 0.18f))
                drawRect(color = accent.copy(alpha = 0.85f), topLeft = Offset(w * 0.52f, h * 0.12f), size = Size(w * 0.14f, 6f))
            }
            SceneryKit.ANCIENT_STONE -> {
                for (xFrac in floatArrayOf(0.34f, 0.84f)) {
                    drawRect(color = propColor, topLeft = Offset(w * xFrac, h * 0.34f), size = Size(w * 0.03f, h * 0.40f))
                    drawCircle(color = accent, radius = 6f, center = Offset(w * (xFrac + 0.015f), h * 0.32f))
                }
            }
            else -> {
                // Distant cottages / hills / lamps
                drawRect(color = propColor.copy(alpha = 0.7f), topLeft = Offset(w * 0.78f, horizonY - h * 0.10f), size = Size(w * 0.10f, h * 0.14f))
                drawCircle(color = accent.copy(alpha = 0.85f), radius = 4f, center = Offset(w * 0.45f, h * 0.44f))
                drawCircle(color = accent.copy(alpha = 0.75f), radius = 3.5f, center = Offset(w * 0.74f, h * 0.46f))
            }
        }
    }
}

@Composable
private fun StatusBadge(
    unlocked: Boolean,
    isSelected: Boolean,
    price: Int,
    canAfford: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = ForestVoid.copy(alpha = 0.86f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = when {
                    isSelected -> Icons.Filled.CheckCircle
                    unlocked -> Icons.Outlined.Park
                    else -> Icons.Filled.Lock
                },
                contentDescription = null,
                tint = when {
                    unlocked -> accent
                    canAfford -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = when {
                    isSelected -> "EQUIPPED"
                    unlocked -> "UNLOCKED"
                    else -> "$price PTS"
                },
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    unlocked -> accent
                    canAfford -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}
