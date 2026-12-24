package com.example.ui.studio

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.RoyalGlassCard
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ImperialRose
import com.example.ui.theme.LightChampagneGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.RoyalBlueBorder
import com.example.ui.theme.RoyalBlueElevated
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextSilverBlue
import kotlinx.coroutines.delay

private data class MatchCard(
    val uid: Int,
    val pairId: Int,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val flipped: Boolean = false,
    val matched: Boolean = false
)

private data class RoyalSymbol(val label: String, val icon: ImageVector, val tint: Color)

private val royalSymbols = listOf(
    RoyalSymbol("Crown", Icons.Default.WorkspacePremium, BurnishedGold),
    RoyalSymbol("Gem", Icons.Default.Diamond, StudioCyan),
    RoyalSymbol("Heart", Icons.Default.Favorite, ImperialRose),
    RoyalSymbol("Star", Icons.Default.Star, LightChampagneGold),
    RoyalSymbol("Mic", Icons.Default.GraphicEq, LiveEmerald),
    RoyalSymbol("Music", Icons.Default.MusicNote, BurnishedGold),
    RoyalSymbol("Spark", Icons.Default.AutoAwesome, StudioCyan),
    RoyalSymbol("Trophy", Icons.Default.EmojiEvents, LightChampagneGold)
)

private fun createShuffledDeck(): List<MatchCard> {
    var uid = 0
    return royalSymbols.flatMapIndexed { pairId, sym ->
        listOf(
            MatchCard(uid = uid++, pairId = pairId, label = sym.label, icon = sym.icon, tint = sym.tint),
            MatchCard(uid = uid++, pairId = pairId, label = sym.label, icon = sym.icon, tint = sym.tint)
        )
    }.shuffled()
}

@Composable
fun RoyalMatchMiniGame(modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    var deck by remember { mutableStateOf(createShuffledDeck()) }
    var selectedIndices by remember { mutableStateOf<List<Int>>(emptyList()) }
    var moves by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var bestScore by remember { mutableIntStateOf(0) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var gameStarted by remember { mutableStateOf(false) }
    var gameWon by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }

    LaunchedEffect(gameStarted, gameWon) {
        if (gameStarted && !gameWon) {
            while (!gameWon) {
                delay(1000L)
                elapsedSeconds += 1
            }
        }
    }

    LaunchedEffect(selectedIndices) {
        if (selectedIndices.size == 2) {
            locked = true
            val firstIdx = selectedIndices[0]
            val secondIdx = selectedIndices[1]
            val first = deck[firstIdx]
            val second = deck[secondIdx]
            delay(520L)
            if (first.pairId == second.pairId) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val nextCombo = combo + 1
                combo = nextCombo
                score += 100 * nextCombo
                deck = deck.mapIndexed { idx, card ->
                    if (idx == firstIdx || idx == secondIdx) card.copy(matched = true, flipped = true) else card
                }
                if (deck.all { it.matched }) {
                    val timeBonus = (120 - elapsedSeconds).coerceAtLeast(0) * 5
                    val finalScore = score + timeBonus
                    score = finalScore
                    if (finalScore > bestScore) bestScore = finalScore
                    gameWon = true
                }
            } else {
                combo = 0
                deck = deck.mapIndexed { idx, card ->
                    if (idx == firstIdx || idx == secondIdx) card.copy(flipped = false) else card
                }
            }
            selectedIndices = emptyList()
            locked = false
        }
    }

    fun resetGame() {
        deck = createShuffledDeck()
        selectedIndices = emptyList()
        moves = 0
        score = 0
        combo = 0
        elapsedSeconds = 0
        gameStarted = false
        gameWon = false
        locked = false
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ROYAL CROWN MATCH",
                        style = MaterialTheme.typography.titleSmall,
                        color = BurnishedGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Native 2D memory game • Match all 8 royal pairs",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSilverBlue
                    )
                }
                Surface(
                    color = RoyalBlueElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .clickable { resetGame() }
                        .testTag("game_reset_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Restart Game", tint = BurnishedGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset", color = TextIvory, fontSize = 12.sp)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GameStatPill("Score", "$score", BurnishedGold)
                GameStatPill("Moves", "$moves", StudioCyan)
                GameStatPill("Time", "${elapsedSeconds}s", LiveEmerald)
                GameStatPill("Best", "$bestScore", LightChampagneGold)
            }
        }

        // 4x4 Interactive Card Grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (row in 0 until 4) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (col in 0 until 4) {
                        val idx = row * 4 + col
                        val card = deck[idx]
                        MatchCardTile(
                            card = card,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.92f)
                                .testTag("match_card_$idx"),
                            onClick = {
                                if (!locked && !card.flipped && !card.matched && selectedIndices.size < 2) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (!gameStarted) gameStarted = true
                                    deck = deck.mapIndexed { i, c ->
                                        if (i == idx) c.copy(flipped = true) else c
                                    }
                                    val nextSelected = selectedIndices + idx
                                    selectedIndices = nextSelected
                                    if (nextSelected.size == 2) moves += 1
                                }
                            }
                        )
                    }
                }
            }
        }

        if (gameWon) {
            RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "🏆 Royal Victory!",
                        style = MaterialTheme.typography.titleMedium,
                        color = BurnishedGold,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Completed in $moves moves • ${elapsedSeconds}s • Score: $score",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextIvory,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    GoldGradientButton(
                        text = "Play Again",
                        onClick = { resetGame() },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "game_play_again_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun GameStatPill(label: String, value: String, color: Color) {
    Surface(
        color = RoyalBlueElevated.copy(alpha = 0.8f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, fontSize = 10.sp, color = TextSilverBlue)
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun MatchCardTile(
    card: MatchCard,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isFaceUp = card.flipped || card.matched
    val rotation by animateFloatAsState(
        targetValue = if (isFaceUp) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "card_flip"
    )
    val showFront = rotation > 90f

    Surface(
        modifier = modifier
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clickable(enabled = !card.matched, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = when {
            card.matched -> LiveEmerald.copy(alpha = 0.18f)
            showFront -> RoyalBlueElevated
            else -> RoyalBlueElevated.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = if (card.matched) 1.5.dp else 1.dp,
            color = when {
                card.matched -> LiveEmerald
                showFront -> card.tint
                else -> RoyalBlueBorder
            }
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (showFront) rotationY = 180f
                },
            contentAlignment = Alignment.Center
        ) {
            if (showFront) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = card.icon,
                        contentDescription = card.label,
                        tint = card.tint,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = card.label,
                        fontSize = 10.sp,
                        color = TextIvory,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "Hidden royal card",
                    tint = BurnishedGold.copy(alpha = 0.65f),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
