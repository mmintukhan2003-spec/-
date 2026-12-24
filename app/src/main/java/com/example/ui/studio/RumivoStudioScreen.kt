package com.example.ui.studio

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.RumivoStudioAiService
import com.example.ai.StudioChatMessage
import com.example.ai.StudioChatMode
import com.example.ui.components.RoyalBackdrop
import com.example.ui.components.RoyalGlassCard
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.LightChampagneGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.RoyalBlueBorder
import com.example.ui.theme.RoyalBlueElevated
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextSilverBlue
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
fun RumivoStudioScreen(
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val aiService = remember { RumivoStudioAiService() }
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Chat" to Icons.Default.AutoAwesome,
        "Docs" to Icons.Default.Description,
        "Score" to Icons.Default.Verified,
        "Game" to Icons.Default.SportsEsports
    )

    RoyalBackdrop(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("studio_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BurnishedGold)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "RUMIVO STUDIO",
                        style = MaterialTheme.typography.titleMedium,
                        color = BurnishedGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Gemini Chat • Voice I/O • Docs • Scorer • 2D Game",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSilverBlue
                    )
                }
            }

            ScrollableTabRow(
                selectedTabIndex = activeTab,
                containerColor = RoyalNavyDeep,
                contentColor = BurnishedGold,
                edgePadding = 12.dp
            ) {
                tabs.forEachIndexed { index, (label, icon) ->
                    Tab(
                        selected = activeTab == index,
                        onClick = { activeTab = index },
                        text = { Text(label, fontWeight = if (activeTab == index) FontWeight.Bold else FontWeight.Normal) },
                        icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp)) },
                        selectedContentColor = BurnishedGold,
                        unselectedContentColor = TextSilverBlue,
                        modifier = Modifier.testTag("studio_tab_${label.lowercase()}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    when (activeTab) {
                        0 -> StudioChatTab(aiService = aiService)
                        1 -> StudioDocsTab(aiService = aiService)
                        2 -> StudioScoreTab(aiService = aiService)
                        else -> RoyalMatchMiniGame()
                    }
                }
                item {
                    StudioPlatformStatusNote()
                }
            }
        }
    }
}

@Composable
private fun StudioChatTab(aiService: RumivoStudioAiService) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messages = remember { mutableStateListOf<StudioChatMessage>() }

    var input by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(StudioChatMode.GENERAL) }
    var isStreaming by remember { mutableStateOf(false) }
    var streamingText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var speakReplies by remember { mutableStateOf(false) }

    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.getDefault()
                ttsReady = true
            }
        }
        instance
    }

    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    fun sendMessage(textToSend: String) {
        val clean = textToSend.trim()
        if (clean.isEmpty() || isStreaming) return
        val historySnapshot = messages.toList()
        messages.add(StudioChatMessage(id = UUID.randomUUID().toString(), isUser = true, text = clean))
        input = ""
        errorText = null
        streamingText = ""
        isStreaming = true

        scope.launch {
            val result = aiService.sendChatTurnStream(
                historyMessages = historySnapshot,
                userPrompt = clean,
                mode = mode,
                onPartial = { partial -> streamingText = partial }
            )
            result.onSuccess { reply ->
                messages.add(StudioChatMessage(id = UUID.randomUUID().toString(), isUser = false, text = reply))
                if (speakReplies && ttsReady) {
                    tts.speak(reply.take(800), TextToSpeech.QUEUE_FLUSH, null, "studio_reply")
                }
            }.onFailure { err ->
                errorText = err.localizedMessage ?: "Failed to reach Gemini."
            }
            streamingText = ""
            isStreaming = false
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                input = spoken
                sendMessage(spoken)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioChatMode.entries.forEach { entry ->
                        FilterChip(
                            selected = mode == entry,
                            onClick = { mode = entry },
                            label = { Text(entry.label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BurnishedGold,
                                selectedLabelColor = OnGoldDark,
                                containerColor = RoyalBlueElevated,
                                labelColor = TextSilverBlue
                            ),
                            modifier = Modifier.testTag("studio_mode_${entry.name.lowercase()}")
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = {
                            speakReplies = !speakReplies
                            if (!speakReplies) tts.stop()
                        },
                        modifier = Modifier.testTag("studio_tts_toggle")
                    ) {
                        Icon(
                            imageVector = if (speakReplies) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = "Toggle voice replies",
                            tint = if (speakReplies) LiveEmerald else TextSilverBlue
                        )
                    }
                    IconButton(
                        onClick = {
                            messages.clear()
                            errorText = null
                            streamingText = ""
                            tts.stop()
                        },
                        modifier = Modifier.testTag("studio_clear_chat_button")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear chat", tint = TextSilverBlue)
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            if (messages.isEmpty() && !isStreaming) {
                Text(
                    "Ask about room ideas, captions, hosting scripts, or tap the mic to transcribe & talk in Hindi, Hinglish, Bengali, or English.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSilverBlue
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    messages.forEach { msg ->
                        ChatBubble(isUser = msg.isUser, text = msg.text)
                    }
                    if (isStreaming) {
                        if (streamingText.isNotBlank()) {
                            ChatBubble(isUser = false, text = streamingText)
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(color = BurnishedGold, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("Thinking...", color = LightChampagneGold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            if (!errorText.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                StudioErrorCard(errorText.orEmpty())
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to RUMIVO Studio...")
                        }
                        runCatching { voiceLauncher.launch(intent) }
                            .onFailure { errorText = "Speech recognition unavailable on this device." }
                    },
                    modifier = Modifier.testTag("studio_mic_button")
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Voice transcribe", tint = StudioCyan)
                }

                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Ask Gemini...", fontSize = 13.sp) },
                    modifier = Modifier.weight(1f).testTag("studio_chat_input"),
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BurnishedGold,
                        unfocusedBorderColor = RoyalBlueBorder,
                        focusedTextColor = TextIvory,
                        unfocusedTextColor = TextIvory,
                        unfocusedPlaceholderColor = TextSilverBlue
                    )
                )

                IconButton(
                    onClick = { sendMessage(input) },
                    enabled = !isStreaming && input.isNotBlank(),
                    modifier = Modifier.testTag("studio_send_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = if (input.isNotBlank() && !isStreaming) BurnishedGold else TextSilverBlue
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(isUser: Boolean, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (isUser) BurnishedGold.copy(alpha = 0.22f) else RoyalBlueElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                1.dp,
                if (isUser) BurnishedGold.copy(alpha = 0.6f) else RoyalBlueBorder
            ),
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                if (!isUser) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextIvory
                )
            }
        }
    }
}
