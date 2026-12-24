package com.example.ui.studio

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.ai.MAX_INLINE_DOC_BYTES
import com.example.ai.RumivoStudioAiService
import com.example.ai.StudioScoreResult
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.RoyalGlassCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.LightChampagneGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.RoyalBlueBorder
import com.example.ui.theme.RoyalBlueElevated
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextSilverBlue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun StudioDocsTab(aiService: RumivoStudioAiService) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedName by remember { mutableStateOf("") }
    var selectedMime by remember { mutableStateOf("") }
    var question by remember { mutableStateOf("Summarize key points and action items.") }
    var isLoading by remember { mutableStateOf(false) }
    var outputText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            selectedMime = context.contentResolver.getType(uri).orEmpty().ifBlank { "application/octet-stream" }
            selectedName = resolveDisplayName(context, uri)
            errorText = null
            outputText = ""
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
            Text("DOCUMENT & IMAGE ANALYZER", style = MaterialTheme.typography.titleSmall, color = BurnishedGold, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Pick a PDF, Word, Excel, PowerPoint, text file, or photo (up to 18 MB) for grounded analysis.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSilverBlue
            )
            Spacer(Modifier.height(10.dp))

            OutlinedButton(
                onClick = {
                    docPicker.launch(
                        arrayOf(
                            "application/pdf",
                            "text/*",
                            "image/*",
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("studio_pick_doc_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioCyan)
            ) {
                Icon(Icons.Default.AttachFile, contentDescription = "Pick document", tint = StudioCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (selectedName.isBlank()) "Choose File or Image" else selectedName,
                    color = TextIvory,
                    maxLines = 1
                )
            }

            if (selectedUri != null) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = LiveEmerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ready • $selectedMime", style = MaterialTheme.typography.labelSmall, color = LiveEmerald)
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                label = { Text("What should I analyze?") },
                modifier = Modifier.fillMaxWidth().testTag("studio_doc_question_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BurnishedGold,
                    unfocusedBorderColor = RoyalBlueBorder,
                    focusedTextColor = TextIvory,
                    unfocusedTextColor = TextIvory,
                    focusedLabelColor = BurnishedGold,
                    unfocusedLabelColor = TextSilverBlue
                )
            )

            Spacer(Modifier.height(10.dp))
            GoldGradientButton(
                text = if (isLoading) "Analyzing..." else "Analyze File",
                enabled = !isLoading && selectedUri != null,
                onClick = {
                    val uri = selectedUri ?: return@GoldGradientButton
                    isLoading = true
                    errorText = null
                    outputText = ""
                    scope.launch {
                        val bytesResult = withContext(Dispatchers.IO) {
                            runCatching {
                                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                    ?: throw IllegalStateException("Cannot read selected file.")
                                if (bytes.size > MAX_INLINE_DOC_BYTES) {
                                    throw IllegalArgumentException("File is larger than 18 MB.")
                                }
                                bytes
                            }
                        }
                        val bytes = bytesResult.getOrNull()
                        if (bytes == null) {
                            errorText = bytesResult.exceptionOrNull()?.localizedMessage ?: "Failed to read file."
                            isLoading = false
                            return@launch
                        }
                        val res = aiService.analyzeDocumentStream(
                            fileBytes = bytes,
                            mimeType = selectedMime,
                            fileName = selectedName,
                            question = question,
                            onPartial = { partial -> outputText = partial }
                        )
                        res.onSuccess { final -> outputText = final }
                            .onFailure { err -> errorText = err.localizedMessage ?: "Analysis failed." }
                        isLoading = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "studio_analyze_doc_button"
            )
        }

        if (isLoading && outputText.isBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(color = BurnishedGold, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text("Reading file with Gemini...", color = LightChampagneGold, fontSize = 12.sp)
            }
        }

        if (!errorText.isNullOrBlank()) {
            StudioErrorCard(errorText.orEmpty())
        }

        if (outputText.isNotBlank()) {
            RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("ANALYSIS RESULT", style = MaterialTheme.typography.labelSmall, color = LiveEmerald)
                Spacer(Modifier.height(6.dp))
                Text(outputText, style = MaterialTheme.typography.bodyMedium, color = TextIvory)
            }
        }
    }
}

@Composable
internal fun StudioScoreTab(aiService: RumivoStudioAiService) {
    val scope = rememberCoroutineScope()
    var inputText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<StudioScoreResult?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
            Text("SORT, SCORE & DECIDE", style = MaterialTheme.typography.titleSmall, color = BurnishedGold, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Evaluate a room title, bio, promo pitch, or chat caption with calibrated JSON scoring (0–100).",
                style = MaterialTheme.typography.bodySmall,
                color = TextSilverBlue
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text("Paste text to score") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth().testTag("studio_score_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BurnishedGold,
                    unfocusedBorderColor = RoyalBlueBorder,
                    focusedTextColor = TextIvory,
                    unfocusedTextColor = TextIvory,
                    focusedLabelColor = BurnishedGold,
                    unfocusedLabelColor = TextSilverBlue
                )
            )
            Spacer(Modifier.height(10.dp))
            GoldGradientButton(
                text = if (isLoading) "Scoring..." else "Score & Categorize",
                enabled = !isLoading && inputText.isNotBlank(),
                onClick = {
                    isLoading = true
                    errorText = null
                    result = null
                    scope.launch {
                        val res = aiService.scoreAndCategorize(inputText)
                        res.onSuccess { result = it }
                            .onFailure { errorText = it.localizedMessage ?: "Scoring failed." }
                        isLoading = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "studio_score_button"
            )
        }

        if (isLoading) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(color = BurnishedGold, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text("Evaluating...", color = LightChampagneGold, fontSize = 12.sp)
            }
        }

        if (!errorText.isNullOrBlank()) {
            StudioErrorCard(errorText.orEmpty())
        }

        val scored = result
        if (scored != null) {
            val badgeColor = when (scored.decision.uppercase()) {
                "YES" -> LiveEmerald
                "NO" -> AlertCrimson
                else -> BurnishedGold
            }
            RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("SCORE", style = MaterialTheme.typography.labelSmall, color = TextSilverBlue)
                        Text("${scored.score}/100", style = MaterialTheme.typography.headlineMedium, color = badgeColor, fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        color = badgeColor.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, badgeColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = badgeColor, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(scored.decision, color = badgeColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Category: ${scored.category}", style = MaterialTheme.typography.labelMedium, color = StudioCyan)
                if (scored.summary.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(scored.summary, style = MaterialTheme.typography.bodyMedium, color = TextIvory)
                }
                if (scored.tips.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    scored.tips.forEach { tip ->
                        Row(
                            modifier = Modifier.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = LiveEmerald, modifier = Modifier.size(14.dp).padding(top = 2.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tip, style = MaterialTheme.typography.bodySmall, color = TextIvory)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun StudioPlatformStatusNote() {
    RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Info, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("ANDROID CAPABILITY STATUS", style = MaterialTheme.typography.labelSmall, color = StudioCyan, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Live on Android: Firebase Auth + Firestore, Live Room Translation, Gemini Chat, Voice Mic/TTS Loop, Document Analyzer, JSON Scorer & 2D Royal Match Game.",
            style = MaterialTheme.typography.bodySmall,
            color = LiveEmerald
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Requires separate Web/Node.js backend or paid APIs (not included): Genie 4 WebRTC Worlds, Video Generation, Lyria Music, Layered SVG, Embeddings Search, Decisions API, Live Speech-to-Speech WebSocket, Google Search/Maps Grounding, Three.js 3D WebGL & Cloud SQL PostgreSQL.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSilverBlue
        )
    }
}

@Composable
internal fun StudioErrorCard(message: String) {
    Surface(
        color = AlertCrimson.copy(alpha = 0.16f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            color = TextIvory,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp)
        )
    }
}

private fun resolveDisplayName(context: android.content.Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull().orEmpty().ifBlank { uri.lastPathSegment ?: "Selected file" }
}
