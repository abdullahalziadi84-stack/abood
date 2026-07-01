package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChatMessage
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.NutriViewModel
import kotlinx.coroutines.launch

@Composable
fun CoachChatScreen(viewModel: NutriViewModel) {
    val chatHistory by viewModel.chatMessages.collectAsState()
    val isSending by viewModel.isSendingChatMessage.collectAsState()
    val chatError by viewModel.chatError.collectAsState()
    val groundingMeta by viewModel.lastGroundingMetadata.collectAsState()

    var messageInput by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current

    // Horizontal category filter states
    val categories = listOf("All", "Vegan", "Protein", "Snacks", "Exercises")
    var selectedCategory by remember { mutableStateOf("All") }

    // Scroll chat to the last item on load / updates
    LaunchedEffect(chatHistory.size) {
        if (chatHistory.isNotEmpty()) {
            listState.animateScrollToItem(chatHistory.size - 1)
        }
    }

    PremiumBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            // --- Coach Bio Header ---
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .border(
                        1.dp,
                        PremiumBorder,
                        RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
                    ),
                color = PremiumCardBg
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(PremiumCoral.copy(alpha = 0.12f))
                                    .border(1.dp, PremiumCoral, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "👩‍⚕️", fontSize = 24.sp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Dietitian Health Coach",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(PremiumProteinGreen)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Active & Ready to advise",
                                        fontSize = 11.sp,
                                        color = PremiumTextSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "⚡ Personalized with Firestore history",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PremiumProteinGreen
                                )
                            }
                        }

                        // Clear button
                        IconButton(
                            onClick = { viewModel.clearChatHistory() },
                            modifier = Modifier
                                .testTag("clear_chat_button")
                                .clip(CircleShape)
                                .background(PremiumCardBgSecondary)
                                .border(1.dp, PremiumBorder, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Clear chat",
                                tint = Color.Red.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // --- Category Filters ---
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(categories) { category ->
                    val isSelected = category == selectedCategory
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) PremiumCoral else PremiumCardBg)
                            .border(1.dp, PremiumBorder, RoundedCornerShape(20.dp))
                            .clickable { selectedCategory = category }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = category,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else PremiumTextSecondary
                        )
                    }
                }
            }

            // --- Chat Thread Flow ---
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                if (chatHistory.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "🍎", fontSize = 52.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Hello! I am your personal fitness dietitian.",
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Ask me anything about macros, exercise plans, or protein ratios. Enable Google Grounding above to seek live internet wellness research!",
                            fontSize = 12.sp,
                            color = PremiumTextSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(top = 4.dp),
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(chatHistory) { msg ->
                            ChatBubbleRow(message = msg)
                        }

                        // Display online reference grounding sources from Gemini if available
                        if (groundingMeta?.groundingChunks?.isNotEmpty() == true) {
                            item {
                                GroundingMetadataCard(groundingMeta!!)
                            }
                        }

                        // Streaming loader
                        if (isSending) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.Start
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(bottomEnd = 16.dp, topStart = 16.dp, topEnd = 16.dp))
                                            .background(PremiumCardBg)
                                            .border(1.dp, PremiumBorder, RoundedCornerShape(bottomEnd = 16.dp, topStart = 16.dp, topEnd = 16.dp))
                                            .padding(14.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = PremiumCoral, strokeWidth = 2.dp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(text = "Coach is thinking...", fontSize = 12.sp, color = PremiumTextSecondary, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // --- Quick Prompts Horizontal Bar ---
            val quickPrompts = listOf(
                "Suggest protein-rich breakfast",
                "Is 10,000 steps daily ideal?",
                "Create a high-macro workout plan"
            )
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(quickPrompts) { prompt ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(PremiumCardBg)
                            .border(1.dp, PremiumBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                messageInput = prompt
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(text = prompt, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // --- Input Send Field Box ---
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .border(
                        1.dp,
                        PremiumBorder,
                        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                    ),
                color = PremiumCardBg
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (chatError != null) {
                        Text(
                            text = chatError ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextField(
                            value = messageInput,
                            onValueChange = { messageInput = it },
                            placeholder = { Text("Ask Coach (e.g., 'What is my protein deficit?')", fontSize = 13.sp, color = PremiumTextSecondary) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_input_field"),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = PremiumCardBgSecondary,
                                unfocusedContainerColor = PremiumCardBgSecondary,
                                focusedIndicatorColor = PremiumCoral,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            maxLines = 3
                        )

                        IconButton(
                            onClick = {
                                if (messageInput.isNotBlank()) {
                                    viewModel.sendCoachChatMessage(messageInput)
                                    messageInput = ""
                                    keyboardController?.hide()
                                }
                            },
                            enabled = !isSending && messageInput.isNotBlank(),
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (messageInput.isNotBlank()) PremiumCoral else PremiumCardBgSecondary)
                                .border(1.dp, if (messageInput.isNotBlank()) PremiumCoralLight else PremiumBorder, CircleShape)
                                .size(48.dp)
                                .testTag("chat_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Send Coach Message",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatBubbleRow(message: ChatMessage) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp
                    )
                )
                .background(if (isUser) PremiumCoral else PremiumCardBg)
                .border(
                    1.dp,
                    if (isUser) PremiumCoralLight else PremiumBorder,
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp
                    )
                )
                .padding(14.dp)
        ) {
            SelectionContainer {
                Text(
                    text = cleanMarkdownBold(message.content),
                    color = Color.White,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun GroundingMetadataCard(meta: com.example.data.network.GeminiGroundingMetadata) {
    val context = LocalContext.current
    PremiumCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = PremiumWaterBlue,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Google Search Citations & Sources",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            meta.groundingChunks?.forEach { chunk ->
                val web = chunk.web
                if (web?.title != null && web.uri != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(web.uri))
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    // Handle missing browser
                                }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "🔗 ", fontSize = 12.sp)
                        Text(
                            text = web.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PremiumWaterBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

fun cleanMarkdownBold(text: String): String {
    return text.replace("**", "")
}
