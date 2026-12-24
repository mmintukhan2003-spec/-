package com.example.ui.moments

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.MomentPost
import com.example.data.UserAccount
import com.example.ui.UiState
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.RoyalFramedAvatar
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.UserPrivilegeBadges
import com.example.ui.room.ReportContentDialog
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ImperialRose
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextSilverBlue

@Composable
fun MomentsFeedScreen(
    user: UserAccount?,
    momentsState: UiState<List<MomentPost>>,
    directory: List<com.example.data.DirectoryProfile> = emptyList(),
    blockedUids: Set<String> = emptySet(),
    onCreateMoment: (caption: String, imageUri: String) -> Unit,
    onToggleLike: (MomentPost) -> Unit,
    onBlockUser: (String, String) -> Unit = { _, _ -> },
    onReportPost: (String, String, String, String) -> Unit = { _, _, _, _ -> }
) {
    val founderUids = remember(directory, user) {
        buildSet {
            directory.filter { it.isFounder() }.forEach { add(it.userId) }
            if (user?.isFounder() == true) add(user.userId)
        }
    }
    var caption by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf("") }
    var reportTarget by remember { mutableStateOf<MomentPost?>(null) }

    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            selectedImageUri = uri.toString()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("moments_feed_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "MOMENTS FEED",
                style = MaterialTheme.typography.headlineLarge,
                color = BurnishedGold
            )
            Text(
                text = "Share royal party highlights, frames & celebrations",
                style = MaterialTheme.typography.bodySmall,
                color = TextSilverBlue
            )
        }

        // Composer card
        item {
            RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(500) },
                    label = { Text("Share a royal moment...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("moment_caption_input"),
                    maxLines = 3
                )
                if (selectedImageUri.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    AsyncImage(
                        model = selectedImageUri,
                        contentDescription = "Selected moment photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .clickable {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("moment_pick_photo_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Pick photo", tint = BurnishedGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (selectedImageUri.isBlank()) "Photo" else "Change Photo", style = MaterialTheme.typography.labelMedium, color = TextIvory)
                        }
                    }

                    GoldGradientButton(
                        text = "Post Moment",
                        onClick = {
                            if (caption.isNotBlank()) {
                                onCreateMoment(caption, selectedImageUri)
                                caption = ""
                                selectedImageUri = ""
                            }
                        },
                        enabled = caption.isNotBlank(),
                        modifier = Modifier.width(148.dp),
                        testTag = "post_moment_button"
                    )
                }
            }
        }

        when (momentsState) {
            is UiState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BurnishedGold)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(momentsState.message, color = AlertCrimson, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            is UiState.Success -> {
                if (momentsState.data.isEmpty()) {
                    item {
                        RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("No moments shared yet", style = MaterialTheme.typography.titleMedium, color = TextIvory)
                            Spacer(Modifier.height(4.dp))
                            Text("Be the first to share a royal celebration with the RUMIVO community!", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                        }
                    }
                } else {
                    val visiblePosts = momentsState.data.filterNot { it.authorUid in blockedUids }
                    items(visiblePosts, key = { it.id }) { post ->
                        val likedByMe = user != null && user.userId in post.likedByUids
                        RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RoyalFramedAvatar(
                                    displayName = post.authorName,
                                    avatarUrl = "",
                                    frameId = post.authorFrameId,
                                    vipLevel = post.authorVipLevel,
                                    size = 44.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    val isAuthorFounder = post.authorUid in founderUids
                                    Text(
                                        post.authorName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isAuthorFounder) BurnishedGold else TextIvory
                                    )
                                    Text(post.authorDigitalId, style = MaterialTheme.typography.labelSmall, color = TextSilverBlue)
                                    Spacer(Modifier.height(2.dp))
                                    UserPrivilegeBadges(
                                        vipLevel = post.authorVipLevel,
                                        accountLevel = post.authorAccountLevel,
                                        hasGamerTag = post.authorGamerTag,
                                        isFounder = isAuthorFounder
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(post.caption, style = MaterialTheme.typography.bodyMedium, color = TextIvory)
                            if (post.imageUri.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                AsyncImage(
                                    model = post.imageUri,
                                    contentDescription = "Moment image",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onToggleLike(post) },
                                    modifier = Modifier.testTag("like_moment_${post.id}")
                                ) {
                                    Icon(
                                        imageVector = if (likedByMe) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "Like moment",
                                        tint = if (likedByMe) ImperialRose else TextSilverBlue
                                    )
                                }
                                Text("${post.likesCount} Likes", style = MaterialTheme.typography.labelMedium, color = TextSilverBlue)
                                Spacer(Modifier.weight(1f))
                                if (post.authorUid != user?.userId) {
                                    IconButton(onClick = { reportTarget = post }) {
                                        Icon(Icons.Default.Flag, contentDescription = "Report moment", tint = AlertCrimson, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onBlockUser(post.authorUid, post.authorName) }) {
                                        Icon(Icons.Default.Block, contentDescription = "Block author", tint = TextSilverBlue, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val toReport = reportTarget
    if (toReport != null) {
        ReportContentDialog(
            targetType = "MOMENT",
            targetName = "Post by ${toReport.authorName}",
            onDismiss = { reportTarget = null },
            onSubmitReport = { reason, details ->
                onReportPost(toReport.id, toReport.authorName, reason, details)
            }
        )
    }
}
