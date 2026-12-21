package com.example.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.data.PlayerProfileEntity
import com.example.game.model.CharacterCosmetic
import com.example.game.ui.components.MetallicGoldCoinIcon
import com.example.game.ui.components.WandererLevelPreview
import com.example.ui.theme.ForestNight
import com.example.ui.theme.ForestVoid

/**
 * Dedicated 3D Character Showroom overlaid on the live OpenGL ES turntable scene.
 * The center viewport stays completely clear so the player can inspect each character in 360°,
 * drag horizontally to rotate, preview locked runners, and unlock/select with Coins only.
 */
@Composable
fun CharacterShowroomScreen(
    profile: PlayerProfileEntity,
    previewedCosmetic: CharacterCosmetic,
    showroomYawDeg: Float,
    shopMessage: String? = null,
    onPreviewCharacter: (CharacterCosmetic) -> Unit,
    onRotateBy: (Float) -> Unit,
    onResetRotation: () -> Unit,
    onSelectOrBuyCharacter: (CharacterCosmetic) -> Unit,
    onOpenShop: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val equipped = CharacterCosmetic.fromId(profile.selectedCosmeticId)
    val unlockedSet = remember(profile.unlockedCosmeticsCsv, profile.selectedCosmeticId) {
        profile.unlockedCosmeticsCsv.split(",")
            .map { CharacterCosmetic.fromId(it.trim()).id }
            .toSet() + setOf(CharacterCosmetic.FOREST_EXPLORER.id, equipped.id)
    }
    val coins = profile.totalCoins
    val isUnlocked = unlockedSet.contains(previewedCosmetic.id) || previewedCosmetic.unlockPointsCost == 0
    val isEquipped = previewedCosmetic == equipped
    val canAfford = coins >= previewedCosmetic.unlockPointsCost
    val accent = Color(previewedCosmetic.scarfHex)
    val coinGold = Color(0xFFF2C94C)

    var showUnlockConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("character_showroom_screen")
    ) {
        // Gentle edge vignette keeps the central 3D character turntable completely clear and bright
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ForestVoid.copy(alpha = 0.45f),
                        0.28f to Color.Transparent,
                        0.68f to Color.Transparent,
                        1.0f to ForestVoid.copy(alpha = 0.78f)
                    )
                )
        )

        // Full-height left/center drag canvas for smooth 360-degree turntable rotation
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { _, dragAmount ->
                        onRotateBy(-dragAmount * 0.55f)
                    }
                }
                .testTag("showroom_drag_turntable")
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Back, Title, Coins balance, and Shop shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = onBack,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .widthIn(min = 92.dp)
                            .testTag("showroom_back_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Close", maxLines = 1, softWrap = false)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "CHARACTERS",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            maxLines = 1
                        )
                        Text(
                            text = "Drag to rotate 360° • ${showroomYawDeg.toInt()}°",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onResetRotation,
                        modifier = Modifier
                            .background(ForestNight.copy(alpha = 0.78f), CircleShape)
                            .testTag("showroom_reset_rotation")
                    ) {
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = "Reset rotation",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenShop,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("showroom_open_worlds_button")
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Worlds", softWrap = false, maxLines = 1)
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ForestNight.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, coinGold.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("showroom_coins_balance")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MetallicGoldCoinIcon(size = 18.dp)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "$coins",
                                style = MaterialTheme.typography.labelLarge,
                                color = coinGold,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Middle row: open left turntable window + right character detail card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Subtle non-intrusive rotation hint pinned at bottom-left of open turntable
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ForestNight.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.RotateRight,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Swipe to spin",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }

                // Right info & action panel
                Surface(
                    modifier = Modifier
                        .widthIn(min = 250.dp, max = 330.dp)
                        .fillMaxWidth(0.42f),
                    shape = RoundedCornerShape(20.dp),
                    color = ForestNight.copy(alpha = 0.90f),
                    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ForestVoid.copy(alpha = 0.9f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "LV ${previewedCosmetic.level}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ForestVoid.copy(alpha = 0.85f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isEquipped) {
                                        Icon(
                                            Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "EQUIPPED",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent
                                        )
                                    } else if (isUnlocked) {
                                        Text(
                                            text = "UNLOCKED",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                    } else {
                                        MetallicGoldCoinIcon(size = 13.dp)
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "${previewedCosmetic.unlockPointsCost}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (canAfford) coinGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = previewedCosmetic.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = previewedCosmetic.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (shopMessage != null) {
                            Text(
                                text = shopMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = coinGold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.height(2.dp))

                        Button(
                            onClick = {
                                if (isUnlocked) {
                                    onSelectOrBuyCharacter(previewedCosmetic)
                                } else if (canAfford) {
                                    showUnlockConfirm = true
                                } else {
                                    onSelectOrBuyCharacter(previewedCosmetic)
                                }
                            },
                            enabled = !isEquipped,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isUnlocked) accent else coinGold,
                                contentColor = ForestVoid,
                                disabledContainerColor = Color(0xFF284738),
                                disabledContentColor = accent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("showroom_action_button")
                        ) {
                            Icon(
                                imageVector = when {
                                    isEquipped -> Icons.Filled.CheckCircle
                                    isUnlocked -> Icons.Filled.CheckCircle
                                    else -> Icons.Filled.Lock
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isEquipped -> "Selected"
                                    isUnlocked -> "Select Runner"
                                    else -> "Unlock (${previewedCosmetic.unlockPointsCost} Coins)"
                                },
                                softWrap = false,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (!isUnlocked && !canAfford) {
                            Text(
                                text = "Need ${previewedCosmetic.unlockPointsCost - coins} more coins from runs",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
            }

            // Bottom horizontal character picker strip
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("showroom_character_strip"),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(CharacterCosmetic.entries) { cosmetic ->
                    val unlocked = unlockedSet.contains(cosmetic.id) || cosmetic.unlockPointsCost == 0
                    val isSelected = cosmetic == previewedCosmetic
                    val isCurrentlyEquipped = cosmetic == equipped
                    val chipAccent = Color(cosmetic.scarfHex)
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPreviewCharacter(cosmetic) }
                            .testTag("showroom_pick_${cosmetic.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) Color(0xFF1A3A2B) else ForestNight.copy(alpha = 0.85f),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) chipAccent else Color.White.copy(alpha = 0.18f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WandererLevelPreview(
                                cosmetic = cosmetic,
                                modifier = Modifier.size(28.dp)
                            )
                            if (isCurrentlyEquipped) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = "Equipped",
                                    tint = chipAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else if (!unlocked) {
                                Icon(
                                    Icons.Filled.Lock,
                                    contentDescription = "Locked",
                                    tint = coinGold.copy(alpha = 0.85f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = cosmetic.rankTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.85f),
                                softWrap = false,
                                maxLines = 1
                            )
                            if (!unlocked) {
                                Text(
                                    text = "${cosmetic.unlockPointsCost}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = coinGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUnlockConfirm) {
        AlertDialog(
            onDismissRequest = { showUnlockConfirm = false },
            title = { Text("Unlock ${previewedCosmetic.displayName}?") },
            text = {
                Text("Spend ${previewedCosmetic.unlockPointsCost} Coins to permanently unlock and equip ${previewedCosmetic.displayName}?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSelectOrBuyCharacter(previewedCosmetic)
                        showUnlockConfirm = false
                    },
                    modifier = Modifier.testTag("showroom_confirm_unlock")
                ) {
                    Text("Unlock (${previewedCosmetic.unlockPointsCost} Coins)")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnlockConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
