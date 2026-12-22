package com.example.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.data.PlayerProfileEntity
import com.example.game.data.RunHistoryEntity
import com.example.game.model.Achievement
import com.example.game.model.ControlMode
import com.example.game.model.GameTheme
import com.example.game.ui.components.formatDurationMs
import com.example.game.ui.components.formatRunDate
import com.example.ui.theme.ForestNight
import com.example.ui.theme.ForestVoid

@Composable
fun HistoryStatsScreen(
    profile: PlayerProfileEntity,
    history: List<RunHistoryEntity>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    val avgScore = if (profile.totalGamesPlayed > 0) {
        String.format("%.1f", profile.totalTreesPassed.toDouble() / profile.totalGamesPlayed)
    } else "0.0"
    val highestRun = history.maxByOrNull { it.score }?.score ?: profile.personalBest
    val unlockedSet = remember(profile.unlockedAchievementsCsv) {
        profile.unlockedAchievementsCsv.split(",").filter { it.isNotBlank() }.toSet()
    }
    val unlockedThemeCount = remember(profile.unlockedThemesCsv, profile.selectedThemeId) {
        (profile.unlockedThemesCsv.split(",").map { it.trim() }.filter { it.isNotBlank() } +
            listOf(GameTheme.DARK_SPOOKY.id, profile.selectedThemeId)).toSet().size
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ForestVoid)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val wideHeader = maxWidth >= 720.dp
            if (wideHeader) {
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
                            modifier = Modifier.testTag("history_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "SURVIVOR RECORDS",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TabRow(
                            selectedTabIndex = selectedTab,
                            modifier = Modifier.width(248.dp),
                            containerColor = ForestNight
                        ) {
                            Tab(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                text = { Text("Run History", maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag("tab_history")
                            )
                            Tab(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                text = { Text("Achievements", maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag("tab_achievements")
                            )
                        }
                        OutlinedButton(
                            onClick = onBack,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .widthIn(min = 100.dp)
                                .testTag("history_close_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Close", maxLines = 1, softWrap = false)
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                modifier = Modifier.testTag("history_back_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "SURVIVOR RECORDS",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onBack,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .widthIn(min = 96.dp)
                                .testTag("history_close_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Close", maxLines = 1, softWrap = false)
                        }
                    }
                    TabRow(
                        selectedTabIndex = selectedTab,
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = ForestNight
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("Run History", maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("tab_history")
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("Achievements", maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("tab_achievements")
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left summary column: all lifetime stats (scrollable on short screens)
            Surface(
                modifier = Modifier
                    .weight(0.85f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(18.dp),
                color = ForestNight,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${profile.playerName.ifBlank { "Survivor" }}'S STATISTICS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    StatLine("Personal Best", profile.personalBest.toString(), highlight = true)
                    StatLine("Total Coins", profile.totalCoins.toString(), highlight = true)
                    StatLine("Total Games Played", profile.totalGamesPlayed.toString())
                    StatLine("Total Obstacles Cleared", profile.totalTreesPassed.toString())
                    StatLine("Longest Survival", formatDurationMs(profile.longestSurvivalMs))
                    StatLine("Average Score", avgScore)
                    StatLine("Highest-Scoring Run", highestRun.toString())
                    StatLine("Total Time Played", formatDurationMs(profile.totalTimePlayedMs))
                }
            }

            // Right detail pane: Run History or Achievements
            Box(modifier = Modifier.weight(1.25f).fillMaxHeight()) {
                if (selectedTab == 0) {
                    if (history.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(18.dp),
                            color = ForestNight
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Outlined.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "No Runs Recorded Yet",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "Enter the forest to start building your permanent survival log.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(history, key = { it.id }) { run ->
                                val theme = GameTheme.fromId(run.themeId)
                                val ctrl = ControlMode.fromId(run.controlModeId)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = ForestNight,
                                    border = BorderStroke(
                                        1.dp,
                                        if (run.isNewRecord) theme.composeAccent().copy(alpha = 0.6f)
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "${run.playerName} • ${theme.displayName}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                if (run.isNewRecord) {
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = "RECORD",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = theme.composeAccent()
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${formatRunDate(run.timestampMillis)}  •  ${ctrl.label}  •  Best at run: ${run.personalBestAtRun}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "${run.score} trees",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = theme.composeAccent()
                                            )
                                            Text(
                                                text = formatDurationMs(run.survivalDurationMs),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(Achievement.entries) { achievement ->
                            val currentVal = when (achievement.metricType) {
                                Achievement.MetricType.TOTAL_TREES -> profile.totalTreesPassed
                                Achievement.MetricType.TOTAL_GAMES -> profile.totalGamesPlayed
                                Achievement.MetricType.BEST_RUN_SCORE -> profile.personalBest
                                Achievement.MetricType.BEST_SURVIVAL_SECONDS -> (profile.longestSurvivalMs / 1000L).toInt()
                                Achievement.MetricType.TOTAL_SURVIVAL_SECONDS -> (profile.totalTimePlayedMs / 1000L).toInt()
                                Achievement.MetricType.UNLOCKED_THEMES -> unlockedThemeCount
                            }
                            val unlocked = unlockedSet.contains(achievement.id) || currentVal >= achievement.targetValue
                            val progress = (currentVal.toFloat() / achievement.targetValue).coerceIn(0f, 1f)

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = ForestNight,
                                border = BorderStroke(
                                    1.dp,
                                    if (unlocked) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (unlocked) Icons.Filled.CheckCircle else Icons.Outlined.EmojiEvents,
                                        contentDescription = null,
                                        tint = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = achievement.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${minOf(currentVal, achievement.targetValue)}/${achievement.targetValue}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = achievement.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                                            color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                            trackColor = ForestVoid
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatLine(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0E2118), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
