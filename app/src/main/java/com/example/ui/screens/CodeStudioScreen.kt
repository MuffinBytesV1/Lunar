package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LunarSpaceBackdrop
import com.example.ui.components.NexisBrandMark
import com.example.ui.components.NexisFormattedMessage
import com.example.ui.theme.NexisBlack
import com.example.ui.theme.NexisCharcoal
import com.example.ui.theme.NexisOrange
import com.example.ui.theme.NexisOrangeBright
import com.example.ui.theme.NexisOrangeContainer
import com.example.ui.theme.NexisOrangeCore
import com.example.ui.theme.NexisSerifFontFamily
import com.example.ui.theme.NexisSurfaceElevated
import com.example.ui.theme.NexisTextMuted
import com.example.ui.theme.NexisTextPrimary
import com.example.ui.theme.NexisTextSecondary

private val CodeLanguages = listOf("Kotlin", "Python", "JavaScript", "HTML/CSS", "Java", "C++", "SQL", "Lua")
private val CodeModes = listOf("Generate", "Debug", "Explain", "Optimize", "Convert")

@Composable
fun CodeStudioScreen(
    outputText: String,
    isRunning: Boolean,
    errorText: String?,
    onRunCodePrompt: (language: String, mode: String, code: String, prompt: String) -> Unit,
    onStop: () -> Unit,
    onClearOutput: () -> Unit,
    onSendToChat: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedLanguage by remember { mutableStateOf("Kotlin") }
    var selectedMode by remember { mutableStateOf("Generate") }
    var editorCode by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NexisBlack),
    ) {
        LunarSpaceBackdrop(
            energy = if (isRunning) 0.78f else 0.14f,
            scrimAlpha = 0.62f,
            showMeteors = true,
            modifier = Modifier.fillMaxSize(),
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
                .testTag("code_studio_screen"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NexisBrandMark(size = 24.dp, glowEnergy = if (isRunning) 0.9f else 0.25f)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Code Studio",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = NexisSerifFontFamily,
                            ),
                            color = NexisTextPrimary,
                        )
                        Text(
                            text = "Write, debug, explain & optimize with Lunar",
                            style = MaterialTheme.typography.labelSmall,
                            color = NexisTextMuted,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = NexisOrangeContainer,
                        border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Filled.Code, contentDescription = null, tint = NexisOrangeCore, modifier = Modifier.size(14.dp))
                            Text(selectedLanguage, style = MaterialTheme.typography.labelSmall, color = NexisOrangeCore)
                        }
                    }
                }
            }

            // Language picker strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CodeLanguages.forEach { lang ->
                        val selected = lang == selectedLanguage
                        Surface(
                            onClick = { selectedLanguage = lang },
                            shape = RoundedCornerShape(50),
                            color = if (selected) NexisOrangeContainer else NexisCharcoal.copy(alpha = 0.85f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) NexisOrangeBright else NexisOrange.copy(alpha = 0.20f),
                            ),
                        ) {
                            Text(
                                text = lang,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) NexisOrangeCore else NexisTextSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            // Mode strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CodeModes.forEach { mode ->
                        val selected = mode == selectedMode
                        Surface(
                            onClick = { selectedMode = mode },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) NexisOrangeBright else NexisSurfaceElevated.copy(alpha = 0.90f),
                            border = BorderStroke(1.dp, NexisOrange.copy(alpha = if (selected) 0.8f else 0.2f)),
                        ) {
                            Text(
                                text = mode,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) NexisBlack else NexisTextPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            // Realistic dark monospace editor card with line numbers
            item {
                val lines = remember(editorCode) {
                    (editorCode.lines().size.coerceAtLeast(4))
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF0A0B0F).copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, NexisOrange.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF14161D))
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(9.dp).clip(RoundedCornerShape(50)).background(Color(0xFFFF5F56)))
                                Box(Modifier.size(9.dp).clip(RoundedCornerShape(50)).background(Color(0xFFFFBD2E)))
                                Box(Modifier.size(9.dp).clip(RoundedCornerShape(50)).background(Color(0xFF27C93F)))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "editor.${extensionFor(selectedLanguage)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = NexisTextMuted,
                                modifier = Modifier.weight(1f),
                            )
                            if (editorCode.isNotEmpty()) {
                                IconButton(
                                    onClick = { editorCode = "" },
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Clear editor code",
                                        tint = NexisTextMuted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(end = 10.dp),
                                horizontalAlignment = Alignment.End,
                            ) {
                                for (n in 1..lines) {
                                    Text(
                                        text = n.toString(),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            lineHeight = 19.sp,
                                        ),
                                        color = NexisTextMuted.copy(alpha = 0.55f),
                                    )
                                }
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                if (editorCode.isEmpty()) {
                                    Text(
                                        text = "// Paste code here (optional) to debug, explain, or optimize...",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.5.sp,
                                            lineHeight = 19.sp,
                                        ),
                                        color = NexisTextMuted.copy(alpha = 0.6f),
                                    )
                                }
                                BasicTextField(
                                    value = editorCode,
                                    onValueChange = { editorCode = it },
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.5.sp,
                                        lineHeight = 19.sp,
                                        color = Color(0xFFFFE5B8),
                                    ),
                                    cursorBrush = SolidColor(NexisOrangeCore),
                                    minLines = 4,
                                    maxLines = 14,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("code_editor_input"),
                                )
                            }
                        }
                    }
                }
            }

            // Prompt input + Run CTA
            item {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = { Text("Describe what to build, e.g. \"Roblox leaderstats script\" or \"Login screen in Kotlin\"") },
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NexisOrangeBright,
                        unfocusedBorderColor = NexisOrange.copy(alpha = 0.30f),
                        focusedContainerColor = NexisCharcoal.copy(alpha = 0.88f),
                        unfocusedContainerColor = NexisCharcoal.copy(alpha = 0.82f),
                        focusedTextColor = NexisTextPrimary,
                        unfocusedTextColor = NexisTextPrimary,
                    ),
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("code_prompt_input"),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            if (isRunning) {
                                onStop()
                            } else {
                                val effectivePrompt = prompt.trim().ifBlank {
                                    "$selectedMode the code in the editor."
                                }
                                if (prompt.isBlank() && editorCode.isBlank()) {
                                    onNotify("Enter a request or paste code first.")
                                } else {
                                    onRunCodePrompt(selectedLanguage, selectedMode, editorCode, effectivePrompt)
                                }
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NexisOrangeBright,
                            contentColor = NexisBlack,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("code_run_button"),
                    ) {
                        if (isRunning) {
                            CircularProgressIndicator(
                                color = NexisBlack,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stop", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Run with Lunar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (errorText != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF3A1614),
                        border = BorderStroke(1.dp, Color(0xFFFF6B5B).copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errorText,
                            style = MaterialTheme.typography.bodySmall,
                            color = NexisTextPrimary,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }

            // Streaming / completed AI output panel
            if (outputText.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = NexisCharcoal.copy(alpha = 0.92f),
                        border = BorderStroke(
                            1.dp,
                            Brush.linearGradient(listOf(NexisOrangeCore.copy(alpha = 0.65f), NexisOrange.copy(alpha = 0.25f))),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                NexisBrandMark(size = 18.dp, glowEnergy = if (isRunning) 0.85f else 0.25f)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isRunning) "Lunar is coding..." else "Output",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = NexisOrangeCore,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = {
                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cb?.setPrimaryClip(ClipData.newPlainText("Lunar Code", outputText))
                                        onNotify("Code copied to clipboard")
                                    },
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy output", tint = NexisTextSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onSendToChat(outputText) },
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Continue in Chat", tint = NexisOrangeBright, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = onClearOutput) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Clear output", tint = NexisTextMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                            NexisFormattedMessage(text = outputText, textColor = NexisTextPrimary)
                        }
                    }
                }
            }
        }
    }
}

private fun extensionFor(language: String): String = when (language) {
    "Kotlin" -> "kt"
    "Python" -> "py"
    "JavaScript" -> "js"
    "HTML/CSS" -> "html"
    "Java" -> "java"
    "C++" -> "cpp"
    "SQL" -> "sql"
    "Lua" -> "lua"
    else -> "txt"
}
