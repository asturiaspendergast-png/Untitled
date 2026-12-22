package com.example.qaz.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qaz.companion.QazAiTaskerCollaborationResult
import com.example.qaz.companion.QazAiTaskerEngine
import com.example.qaz.companion.QazAiTaskerFeatureId
import com.example.qaz.companion.QazAiTaskerFolderId
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazMuted
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazText
import com.example.ui.theme.QazViolet
import kotlin.math.cos
import kotlin.math.sin

private val QazElevated = QazSurfaceElevated
private val QazObsidian = QazTerminalBg
private val QazTextPrimary = QazText
private val QazTextSecondary = QazMuted
private val QazTextMuted = QazMuted.copy(alpha = 0.78f)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazAiTaskerPanel(
    selectedFeature: QazAiTaskerFeatureId,
    selectedFolder: QazAiTaskerFolderId?,
    lastCollaborationResult: QazAiTaskerCollaborationResult?,
    onSelectFeature: (QazAiTaskerFeatureId) -> Unit,
    onSelectFolder: (QazAiTaskerFolderId?) -> Unit,
    onExecuteCollaboration: (
        feature: QazAiTaskerFeatureId,
        selectedExternalModel: String,
        userRequest: String,
        requirements: String,
        promptRules: String,
    ) -> Unit,
    onSendToQazChat: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedExternalModel by remember(selectedFeature) {
        mutableStateOf(selectedFeature.externalCollaboratorModels.firstOrNull() ?: "qaz-native")
    }
    var userRequest by remember(selectedFeature) {
        mutableStateOf(selectedFeature.defaultUserRequest)
    }
    var requirements by remember(selectedFeature) {
        mutableStateOf(selectedFeature.defaultRequirements)
    }
    var promptRules by remember(selectedFeature) {
        mutableStateOf(selectedFeature.defaultPromptRules)
    }
    var localPreviewResult by remember(selectedFeature) {
        mutableStateOf(
            QazAiTaskerEngine.executeCollaboration(
                feature = selectedFeature,
                selectedExternalModel = selectedFeature.externalCollaboratorModels.firstOrNull() ?: "qaz-native",
                userRequest = selectedFeature.defaultUserRequest,
                requirements = selectedFeature.defaultRequirements,
                promptRules = selectedFeature.defaultPromptRules,
            )
        )
    }

    LaunchedEffect(lastCollaborationResult, selectedFeature) {
        if (lastCollaborationResult != null && lastCollaborationResult.feature == selectedFeature) {
            localPreviewResult = lastCollaborationResult
        }
    }

    val visibleFeatures = remember(selectedFolder) {
        QazAiTaskerEngine.featuresForFolder(selectedFolder)
    }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, QazCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .testTag("qaz_ai_tasker_section"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(QazCyan.copy(alpha = 0.28f), QazMagenta.copy(alpha = 0.28f))
                                )
                            )
                            .border(1.dp, QazCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Hub,
                            contentDescription = "QAZ AI Tasker",
                            tint = QazCyan,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "QAZ AI Tasker · External Model Collaborator Hub",
                            style = MaterialTheme.typography.titleSmall,
                            color = QazTextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "QAZ stays your original native orchestrator & speaks to external AI collaborator models using your request, requirements & prompt rules.",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazTextSecondary,
                        )
                    }
                }
                Surface(
                    color = QazEmerald.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = "9 CAPABILITIES · 4 FOLDERS",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazEmerald,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Folders Row in QAZ AI Tasker
            Text(
                text = "TASKER FOLDERS",
                style = MaterialTheme.typography.labelSmall,
                color = QazCyan,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("qaz_ai_tasker_folders_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TaskerFolderChip(
                    title = "All Folders",
                    subtitle = "${QazAiTaskerFeatureId.entries.size} tools",
                    selected = selectedFolder == null,
                    accent = QazCyan,
                    testTag = "tasker_folder_all",
                    onClick = { onSelectFolder(null) },
                )
                QazAiTaskerFolderId.entries.forEach { folder ->
                    val count = QazAiTaskerEngine.featuresForFolder(folder).size
                    TaskerFolderChip(
                        title = folder.title,
                        subtitle = "$count tools · ${folder.subtitle}",
                        selected = selectedFolder == folder,
                        accent = Color(folder.accentColorHex),
                        testTag = "tasker_folder_${folder.folderId}",
                        onClick = {
                            onSelectFolder(if (selectedFolder == folder) null else folder)
                        },
                    )
                }
            }

            // Individual Small Icons Grid in QAZ AI Tasker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "TASKER CAPABILITIES (SMALL ICONS)",
                    style = MaterialTheme.typography.labelSmall,
                    color = QazAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Tap any small icon to configure QAZ + External AI collaboration",
                    style = MaterialTheme.typography.labelSmall,
                    color = QazTextMuted,
                    fontSize = 10.sp,
                )
            }

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qaz_ai_tasker_small_icons_grid"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                visibleFeatures.forEach { feature ->
                    val isSelected = feature == selectedFeature
                    val folderAccent = Color(feature.taskerFolder.accentColorHex)
                    Surface(
                        color = if (isSelected) folderAccent.copy(alpha = 0.18f) else QazElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) folderAccent else QazBorder,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { onSelectFeature(feature) }
                            .testTag("tasker_feature_card_${feature.featureKey}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(folderAccent.copy(alpha = 0.22f))
                                    .border(1.dp, folderAccent.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                    .testTag("tasker_small_icon_${feature.featureKey}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = taskerFeatureIconVector(feature),
                                    contentDescription = feature.title,
                                    tint = folderAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = feature.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) folderAccent else QazTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${feature.iconName} · ${feature.externalCollaboratorModels.first()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazTextMuted,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Active Tasker Collaboration Studio
            val activeAccent = Color(selectedFeature.taskerFolder.accentColorHex)
            Surface(
                color = QazObsidian.copy(alpha = 0.86f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, activeAccent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .testTag("qaz_ai_tasker_active_workspace"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(activeAccent.copy(alpha = 0.24f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = taskerFeatureIconVector(selectedFeature),
                                    contentDescription = selectedFeature.title,
                                    tint = activeAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = "${selectedFeature.title} (${selectedFeature.iconName})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = activeAccent,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Folder: ${selectedFeature.taskerFolder.title} · Home App ID: ${selectedFeature.desktopAppId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazTextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                )
                            }
                        }
                        Surface(
                            color = activeAccent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "QAZ ORCHESTRATED",
                                style = MaterialTheme.typography.labelSmall,
                                color = activeAccent,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Text(
                        text = "External Collaborator Contract: ${selectedFeature.externalApiContractSummary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazCyan,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                    )
                    Text(
                        text = "Original QAZ Native Engine: ${selectedFeature.nativeQazCapabilitySummary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazEmerald,
                        fontSize = 11.sp,
                    )

                    // External AI Collaborator Model Selector
                    Text(
                        text = "EXTERNAL AI COLLABORATOR MODELS (QAZ SPEAKS TO):",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazTextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        selectedFeature.externalCollaboratorModels.forEach { modelId ->
                            val chosen = selectedExternalModel == modelId
                            Surface(
                                color = if (chosen) QazMagenta.copy(alpha = 0.24f) else QazElevated,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .border(
                                        1.dp,
                                        if (chosen) QazMagenta else QazBorder,
                                        RoundedCornerShape(8.dp),
                                    )
                                    .clickable { selectedExternalModel = modelId }
                                    .testTag("tasker_model_chip_$modelId"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (chosen) QazMagenta else QazTextMuted,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = modelId,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (chosen) QazMagenta else QazTextSecondary,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal,
                                    )
                                }
                            }
                        }
                    }

                    // Live Interactive Preview / Sandbox for the selected capability
                    QazAiTaskerInteractivePreview(
                        feature = selectedFeature,
                        selectedExternalModel = selectedExternalModel,
                        accent = activeAccent,
                    )

                    // User Request, Requirements, and Prompt Rules Inputs
                    OutlinedTextField(
                        value = userRequest,
                        onValueChange = { userRequest = it },
                        label = { Text("User Request (What you want QAZ + External AI to build)") },
                        singleLine = false,
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tasker_request_input"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = requirements,
                            onValueChange = { requirements = it },
                            label = { Text("Requirements & Constraints") },
                            singleLine = false,
                            maxLines = 2,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tasker_requirements_input"),
                        )
                        OutlinedTextField(
                            value = promptRules,
                            onValueChange = { promptRules = it },
                            label = { Text("Prompt Rules & Guardrails") },
                            singleLine = false,
                            maxLines = 2,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tasker_rules_input"),
                        )
                    }

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                val res = QazAiTaskerEngine.executeCollaboration(
                                    feature = selectedFeature,
                                    selectedExternalModel = selectedExternalModel,
                                    userRequest = userRequest,
                                    requirements = requirements,
                                    promptRules = promptRules,
                                )
                                localPreviewResult = res
                                onExecuteCollaboration(
                                    selectedFeature,
                                    selectedExternalModel,
                                    userRequest,
                                    requirements,
                                    promptRules,
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = activeAccent,
                                contentColor = QazObsidian,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tasker_collaborate_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Collaborate",
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "QAZ Collaborate ($selectedExternalModel)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val res = QazAiTaskerEngine.executeCollaboration(
                                    feature = selectedFeature,
                                    selectedExternalModel = selectedExternalModel,
                                    userRequest = userRequest,
                                    requirements = requirements,
                                    promptRules = promptRules,
                                )
                                localPreviewResult = res
                                onSendToQazChat(
                                    "[QAZ AI Tasker · ${selectedFeature.title} via $selectedExternalModel]\n" +
                                        "Request: $userRequest\nRequirements: $requirements\nPrompt Rules: $promptRules\n\n" +
                                        res.synthesizedArtifact
                                )
                            },
                            modifier = Modifier.testTag("tasker_send_chat_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send to QAZ Chat",
                                tint = QazCyan,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Send to QAZ Chat", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                        }
                    }

                    // Synthesized Collaboration Output Packet
                    Surface(
                        color = QazElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, QazBorder, RoundedCornerShape(10.dp))
                            .testTag("tasker_collaboration_output"),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "QAZ <-> ${localPreviewResult.externalCollaboratorModel} COLLABORATION PACKET",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazEmerald,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                )
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Verified",
                                    tint = QazEmerald,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Text(
                                text = localPreviewResult.qazOrchestrationHeader,
                                style = MaterialTheme.typography.labelSmall,
                                color = QazTextSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                            )
                            Text(
                                text = localPreviewResult.synthesizedArtifact,
                                style = MaterialTheme.typography.bodySmall,
                                color = QazTextPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskerFolderChip(
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.22f) else QazElevated,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else QazBorder,
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = if (selected) Icons.Default.FolderOpen else Icons.Default.Folder,
                contentDescription = title,
                tint = if (selected) accent else QazTextSecondary,
                modifier = Modifier.size(18.dp),
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) accent else QazTextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = QazTextMuted,
                    fontSize = 9.sp,
                )
            }
        }
    }
}

@Composable
private fun QazAiTaskerInteractivePreview(
    feature: QazAiTaskerFeatureId,
    selectedExternalModel: String,
    accent: Color,
) {
    Surface(
        color = QazElevated.copy(alpha = 0.85f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .testTag("tasker_live_preview_${feature.featureKey}"),
    ) {
        when (feature) {
            QazAiTaskerFeatureId.CREATE_GAME -> {
                var gameState by remember { mutableStateOf("PLAYING") } // TITLE, PLAYING, PAUSE, VICTORY, GAME_OVER
                var playerX by remember { mutableFloatStateOf(0.5f) }
                var score by remember { mutableIntStateOf(420) }
                var synthMuted by remember { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .padding(10.dp)
                        .testTag("tasker_game_shell_preview"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "GAME SHELL: $gameState · SCORE $score · VIEWPORT 88% UNOBSTRUCTED · dt<=0.05s",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        )
                        Text(
                            text = if (synthMuted) "SYNTH: MUTED" else "SYNTH: ON",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (synthMuted) QazAmber else QazEmerald,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.clickable { synthMuted = !synthMuted },
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF060913))
                            .clickable {
                                playerX = ((playerX + 0.18f) % 0.84f).coerceIn(0.12f, 0.88f)
                                score += 50
                            },
                    ) {
                        val w = size.width
                        val h = size.height
                        // Neon perspective grid
                        for (i in 1..7) {
                            val x = w * (i / 8f)
                            drawLine(
                                color = Color(0xFF00E5FF).copy(alpha = 0.18f),
                                start = Offset(x, 0f),
                                end = Offset(x, h),
                                strokeWidth = 1f,
                            )
                        }
                        for (j in 1..4) {
                            val y = h * (j / 5f)
                            drawLine(
                                color = Color(0xFFFF2A85).copy(alpha = 0.16f),
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1f,
                            )
                        }
                        // Collectibles & Obstacles
                        drawCircle(
                            color = Color(0xFF00E676),
                            radius = 9f,
                            center = Offset(w * 0.28f, h * 0.35f),
                        )
                        drawCircle(
                            color = Color(0xFF00E676),
                            radius = 9f,
                            center = Offset(w * 0.72f, h * 0.42f),
                        )
                        drawRoundRect(
                            color = Color(0xFFFF5252),
                            topLeft = Offset(w * 0.48f - 14f, h * 0.30f),
                            size = Size(28f, 16f),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                        // Player ship
                        val px = w * playerX
                        val py = h * 0.78f
                        val shipPath = Path().apply {
                            moveTo(px, py - 14f)
                            lineTo(px - 14f, py + 10f)
                            lineTo(px + 14f, py + 10f)
                            close()
                        }
                        drawPath(shipPath, color = Color(0xFF00E5FF))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("TITLE", "PLAYING", "PAUSE", "VICTORY", "GAME_OVER").forEach { st ->
                            Surface(
                                color = if (gameState == st) accent.copy(alpha = 0.24f) else QazSurface,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .clickable {
                                        gameState = st
                                        if (st == "PLAYING") score = 420
                                    },
                            ) {
                                Text(
                                    text = st,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (gameState == st) accent else QazTextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }

            QazAiTaskerFeatureId.THREEJS_3D_SCENES -> {
                var yawDeg by remember { mutableFloatStateOf(32f) }
                var wireframe by remember { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .padding(10.dp)
                        .testTag("tasker_threejs_3d_preview"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "THREE.Group (8-Part Composite Hero) · ACESFilmic · PMREM RoomEnvironment",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        )
                        Text(
                            text = if (wireframe) "MODE: WIREFRAME" else "MODE: PBR SHADED",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazCyan,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.clickable { wireframe = !wireframe },
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF070B14)),
                    ) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val rad = Math.toRadians(yawDeg.toDouble())
                        val rx = (cos(rad) * 44.0).toFloat()
                        val ry = (sin(rad) * 18.0).toFloat()

                        // Base pedestal & ground grid
                        drawOval(
                            color = Color(0xFF00E5FF).copy(alpha = 0.25f),
                            topLeft = Offset(cx - 80f, cy + 22f),
                            size = Size(160f, 24f),
                            style = Stroke(width = 2f),
                        )
                        // Gyro rings (Parts 2, 3, 4)
                        drawOval(
                            color = Color(0xFFB388FF),
                            topLeft = Offset(cx - 58f, cy - 32f),
                            size = Size(116f, 64f),
                            style = Stroke(width = 2.5f),
                        )
                        drawOval(
                            color = Color(0xFF00E5FF),
                            topLeft = Offset(cx - 42f, cy - 42f),
                            size = Size(84f, 84f),
                            style = Stroke(width = 2f),
                        )
                        // Octahedral core (Part 5)
                        val core = Path().apply {
                            moveTo(cx, cy - 34f)
                            lineTo(cx + rx.coerceAtLeast(18f), cy)
                            lineTo(cx, cy + 34f)
                            lineTo(cx - rx.coerceAtLeast(18f), cy)
                            close()
                        }
                        if (wireframe) {
                            drawPath(core, color = Color(0xFFFF2A85), style = Stroke(width = 2.5f))
                        } else {
                            drawPath(core, color = Color(0xFFFF2A85).copy(alpha = 0.65f))
                            drawPath(core, color = Color(0xFF00E5FF), style = Stroke(width = 2f))
                        }
                        // Orbiting satellites (Parts 6, 7, 8)
                        drawCircle(
                            color = Color(0xFF00E676),
                            radius = 6f,
                            center = Offset(cx + rx * 1.4f, cy - ry),
                        )
                        drawCircle(
                            color = Color(0xFFFFC400),
                            radius = 6f,
                            center = Offset(cx - rx * 1.4f, cy + ry),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Orbit Yaw (${yawDeg.toInt()}°)",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazTextSecondary,
                            fontFamily = FontFamily.Monospace,
                        )
                        Slider(
                            value = yawDeg,
                            onValueChange = { yawDeg = it },
                            valueRange = 0f..360f,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            QazAiTaskerFeatureId.GENERATE_MUSIC -> {
                val isProTrack = selectedExternalModel.contains("pro")
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (isProTrack) {
                            "LYRIA 3 PRO PREVIEW · Full-Length Multi-Stem Arrangement (audio/mpeg + QAZ 44.1kHz PCM)"
                        } else {
                            "LYRIA 3 CLIP PREVIEW · 30-Second Low-Latency Loop (audio/wav + QAZ 44.1kHz PCM)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                    )
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF070B14)),
                    ) {
                        val barCount = 32
                        val step = size.width / barCount
                        for (i in 0 until barCount) {
                            val norm = ((sin(i * 0.55) + 1.2) / 2.2).toFloat()
                            val barH = size.height * (0.2f + 0.7f * norm)
                            drawRoundRect(
                                color = if (i % 2 == 0) Color(0xFF00E5FF) else Color(0xFFFF2A85),
                                topLeft = Offset(i * step + 2f, (size.height - barH) / 2f),
                                size = Size((step - 4f).coerceAtLeast(3f), barH),
                                cornerRadius = CornerRadius(3f, 3f),
                            )
                        }
                    }
                }
            }

            else -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LIVE STUDIO: ${feature.title.uppercase()} · MODEL: $selectedExternalModel",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        )
                        Text(
                            text = feature.nativeQazCapabilitySummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = QazTextSecondary,
                            fontSize = 10.sp,
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Active Studio",
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

fun taskerFeatureIconVector(feature: QazAiTaskerFeatureId): ImageVector = when (feature) {
    QazAiTaskerFeatureId.GENERATE_MUSIC -> Icons.Default.MusicNote
    QazAiTaskerFeatureId.CREATE_GAME -> Icons.Default.SportsEsports
    QazAiTaskerFeatureId.ADD_SQL_DATABASE -> Icons.Default.Storage
    QazAiTaskerFeatureId.CREATE_EDIT_IMAGES -> Icons.Default.Image
    QazAiTaskerFeatureId.GENERATE_VIDEO -> Icons.Default.Videocam
    QazAiTaskerFeatureId.LIVE_TRANSLATION -> Icons.Default.Translate
    QazAiTaskerFeatureId.SORT_SCORE_DECIDE -> Icons.Default.Checklist
    QazAiTaskerFeatureId.ANALYZE_DOCS_FILES -> Icons.Default.Description
    QazAiTaskerFeatureId.THREEJS_3D_SCENES -> Icons.Default.ViewInAr
}
