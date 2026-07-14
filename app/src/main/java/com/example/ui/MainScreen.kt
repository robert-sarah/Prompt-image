package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.TextStyle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.PromptEntity

// Styling Colors (High Density theme)
val SpaceDark = Color(0xFFFEF7FF)      // Main background: #fef7ff
val SpaceSurface = Color(0xFFF3EDF7)   // Lighter surface card: #f3edf7
val SpaceCard = Color(0xFFEADDFF)      // Border/Outline: #eaddff
val NeonBlue = Color(0xFF6750A4)       // Primary action: #6750a4
val AccentIndigo = Color(0xFFE8DEF8)   // Secondary soft background / highlight: #e8def8
val SuccessGreen = Color(0xFF10B981)   // Emerald Green
val SoftRed = Color(0xFFB3261E)        // M3 Error Red
val CoolText = Color(0xFF1D1B20)       // Main text color: #1d1b20
val MutedText = Color(0xFF49454F)      // Muted text color: #49454f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: PromptViewModel) {
    val context = LocalContext.current
    val prompts by viewModel.allPrompts.collectAsStateWithLifecycle()
    val isRunning by viewModel.isQueueRunning.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()

    // Config states
    val width by viewModel.width.collectAsStateWithLifecycle()
    val height by viewModel.height.collectAsStateWithLifecycle()
    val stylePreset by viewModel.stylePreset.collectAsStateWithLifecycle()
    val useRandomSeed by viewModel.useRandomSeed.collectAsStateWithLifecycle()
    val customSeed by viewModel.customSeed.collectAsStateWithLifecycle()
    val customPrefix by viewModel.customPrefix.collectAsStateWithLifecycle()
    val customSuffix by viewModel.customSuffix.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(0) } // 0 = Prompts, 1 = Galerie, 2 = Logs
    var showAddDialog by remember { mutableStateOf(false) }
    var showConfigPanel by remember { mutableStateOf(false) }
    var selectedPromptItem by remember { mutableStateOf<PromptEntity?>(null) }

    // File picker for .txt files
    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.importPromptsFromTxtUri(context, it)
        }
    }

    // Tab labels
    val tabs = listOf("📋 File d'attente", "🖼️ Galerie", "💻 Logs")

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    Brush.linearGradient(listOf(NeonBlue, AccentIndigo)),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "Txt2Image Downloader",
                            fontWeight = FontWeight.ExtraBold,
                            color = CoolText,
                            fontSize = 20.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SpaceDark,
                    titleContentColor = CoolText
                ),
                actions = {
                    IconButton(
                        onClick = { showConfigPanel = !showConfigPanel },
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Paramètres",
                            tint = if (showConfigPanel) NeonBlue else CoolText
                        )
                    }
                }
            )
        },
        bottomBar = {
            // Elegant Tab Bar
            NavigationBar(
                containerColor = SpaceDark,
                tonalElevation = 8.dp
            ) {
                tabs.forEachIndexed { index, title ->
                    NavigationBarItem(
                        selected = activeTab == index,
                        onClick = { activeTab = index },
                        label = {
                            Text(
                                text = title,
                                fontWeight = if (activeTab == index) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        icon = {
                            when (index) {
                                0 -> Icon(
                                    imageVector = if (activeTab == 0) Icons.Rounded.QueuePlayNext else Icons.Rounded.Queue,
                                    contentDescription = null
                                )
                                1 -> Icon(
                                    imageVector = if (activeTab == 1) Icons.Rounded.PhotoLibrary else Icons.Rounded.Collections,
                                    contentDescription = null
                                )
                                2 -> Icon(
                                    imageVector = if (activeTab == 2) Icons.Rounded.Terminal else Icons.Rounded.DeveloperMode,
                                    contentDescription = null
                                )
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SpaceDark,
                            selectedTextColor = NeonBlue,
                            indicatorColor = NeonBlue,
                            unselectedIconColor = MutedText,
                            unselectedTextColor = MutedText
                        )
                    )
                }
            }
        },
        containerColor = SpaceDark
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(SpaceDark)
        ) {
            // Summary Stats Banner
            StatsBanner(prompts = prompts, isRunning = isRunning, onToggleQueue = {
                if (isRunning) {
                    viewModel.stopQueue()
                } else {
                    viewModel.startQueue(context)
                }
            })

            // Collapsible Config Panel
            AnimatedVisibility(
                visible = showConfigPanel,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                ConfigCard(
                    width = width,
                    height = height,
                    stylePreset = stylePreset,
                    useRandomSeed = useRandomSeed,
                    customSeed = customSeed,
                    customPrefix = customPrefix,
                    customSuffix = customSuffix,
                    onWidthChange = { viewModel.setWidth(it) },
                    onHeightChange = { viewModel.setHeight(it) },
                    onStylePresetChange = { viewModel.setStylePreset(it) },
                    onUseRandomSeedChange = { viewModel.setUseRandomSeed(it) },
                    onCustomSeedChange = { viewModel.setCustomSeed(it) },
                    onPrefixChange = { viewModel.setCustomPrefix(it) },
                    onSuffixChange = { viewModel.setCustomSuffix(it) }
                )
            }

            // Quick Actions Bar
            QuickActionsRow(
                onImportClick = { documentPicker.launch("text/plain") },
                onAddClick = { showAddDialog = true },
                onClearClick = { viewModel.clearAllPrompts() },
                onResetClick = { viewModel.resetFailedAndPending() },
                hasItems = prompts.isNotEmpty()
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Main Content Area based on Tab
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                when (activeTab) {
                    0 -> PromptsTab(
                        prompts = prompts,
                        onDelete = { viewModel.deletePrompt(it) },
                        onSelect = { selectedPromptItem = it }
                    )
                    1 -> GalleryTab(
                        prompts = prompts,
                        onSelect = { selectedPromptItem = it }
                    )
                    2 -> LogsTab(
                        logs = logs,
                        onClearLogs = { viewModel.clearLogs() }
                    )
                }
            }
        }
    }

    // Manual Prompt Dialog
    if (showAddDialog) {
        AddPromptDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { prompt ->
                viewModel.addSinglePrompt(prompt)
                showAddDialog = false
            }
        )
    }

    // Immersive Image Detail Viewer
    selectedPromptItem?.let { item ->
        ImageDetailDialog(
            item = item,
            onDismiss = { selectedPromptItem = null },
            onDelete = {
                viewModel.deletePrompt(item.id)
                selectedPromptItem = null
            }
        )
    }
}

// Summary Stats Panel
@Composable
fun StatsBanner(
    prompts: List<PromptEntity>,
    isRunning: Boolean,
    onToggleQueue: () -> Unit
) {
    val total = prompts.size
    val pending = prompts.count { it.status == "PENDING" }
    val generating = prompts.count { it.status == "GENERATING" }
    val success = prompts.count { it.status == "SUCCESS" }
    val failed = prompts.count { it.status == "FAILED" }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SpaceSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isRunning) "⚡ Traitement actif" else "⏸️ File en pause",
                        color = if (isRunning) NeonBlue else MutedText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "$success / $total Images créées",
                        color = CoolText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Button(
                    onClick = onToggleQueue,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRunning) SoftRed else NeonBlue,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("toggle_queue_button")
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isRunning) "Pause" else "Démarrer",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            // Simple Linear Progress Bar
            val progress = if (total > 0) (success.toFloat() / total.toFloat()) else 0f
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = NeonBlue,
                trackColor = SpaceCard,
            )

            // Status Counters Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatCounter(label = "En Attente", count = pending, color = AccentIndigo)
                StatCounter(label = "Génération", count = generating, color = NeonBlue, isPulsating = generating > 0)
                StatCounter(label = "Réussis", count = success, color = SuccessGreen)
                StatCounter(label = "Échoués", count = failed, color = SoftRed)
            }
        }
    }
}

@Composable
fun StatCounter(
    label: String,
    count: Int,
    color: Color,
    isPulsating: Boolean = false
) {
    val alpha by if (isPulsating) {
        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
        infiniteTransition.animateFloat(
            initialValue = 0.4f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(800, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseAlpha"
        )
    } else {
        remember { mutableStateOf(1.0f) }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(2.dp)
    ) {
        Text(
            text = count.toString(),
            color = color.copy(alpha = alpha),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp
        )
        Text(
            text = label,
            color = MutedText,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// Compact Settings Configuration Panel
@Composable
fun ConfigCard(
    width: Int,
    height: Int,
    stylePreset: String,
    useRandomSeed: Boolean,
    customSeed: Long,
    customPrefix: String,
    customSuffix: String,
    onWidthChange: (Int) -> Unit,
    onHeightChange: (Int) -> Unit,
    onStylePresetChange: (String) -> Unit,
    onUseRandomSeedChange: (Boolean) -> Unit,
    onCustomSeedChange: (Long) -> Unit,
    onPrefixChange: (String) -> Unit,
    onSuffixChange: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SpaceSurface),
        border = BorderStroke(1.dp, SpaceCard)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "⚙️ Paramètres par défaut de génération",
                color = NeonBlue,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )

            // Dimensions Selectors
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Largeur (px)", color = MutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    DimensionSelector(currentValue = width, options = listOf(512, 768, 1024, 1280), onSelected = onWidthChange)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text("Hauteur (px)", color = MutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    DimensionSelector(currentValue = height, options = listOf(512, 768, 1024, 1280), onSelected = onHeightChange)
                }
            }

            // Style Preset Selection
            Column {
                Text("Style Prédéfini", color = MutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                val presets = listOf("None", "Photorealistic", "Anime", "Digital Art", "3D Render", "Cyberpunk", "Fantasy", "Watercolor")
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(presets) { preset ->
                        val selected = stylePreset == preset
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) NeonBlue else SpaceCard)
                                .clickable { onStylePresetChange(preset) }
                                .padding(vertical = 6.dp, horizontal = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset,
                                color = if (selected) SpaceDark else CoolText,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Bulk Prefix / Suffix customizers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customPrefix,
                    onValueChange = onPrefixChange,
                    label = { Text("Préfixe (ex: '8k photo')", fontSize = 10.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = CoolText,
                        unfocusedTextColor = CoolText,
                        focusedBorderColor = NeonBlue,
                        unfocusedBorderColor = SpaceCard,
                        focusedLabelColor = NeonBlue,
                        unfocusedLabelColor = MutedText
                    ),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 12.sp)
                )

                OutlinedTextField(
                    value = customSuffix,
                    onValueChange = onSuffixChange,
                    label = { Text("Suffixe (ex: 'unreal engine')", fontSize = 10.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = CoolText,
                        unfocusedTextColor = CoolText,
                        focusedBorderColor = NeonBlue,
                        unfocusedBorderColor = SpaceCard,
                        focusedLabelColor = NeonBlue,
                        unfocusedLabelColor = MutedText
                    ),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 12.sp)
                )
            }

            // Seed Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = useRandomSeed,
                        onCheckedChange = onUseRandomSeedChange,
                        colors = CheckboxDefaults.colors(
                            checkedColor = NeonBlue,
                            uncheckedColor = MutedText,
                            checkmarkColor = SpaceDark
                        )
                    )
                    Text("Graine aléatoire (Créativité max)", color = CoolText, fontSize = 12.sp)
                }

                if (!useRandomSeed) {
                    OutlinedTextField(
                        value = if (customSeed == 0L) "" else customSeed.toString(),
                        onValueChange = { input ->
                            val parsed = input.toLongOrNull() ?: 0L
                            onCustomSeedChange(parsed)
                        },
                        placeholder = { Text("Ex: 42") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = CoolText,
                            unfocusedTextColor = CoolText,
                            focusedBorderColor = NeonBlue,
                            unfocusedBorderColor = SpaceCard
                        ),
                        modifier = Modifier.width(90.dp),
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 12.sp)
                    )
                }
            }
        }
    }
}

@Composable
fun DimensionSelector(
    currentValue: Int,
    options: List<Int>,
    onSelected: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(SpaceCard)
            .clickable { expanded = true }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "$currentValue px", color = CoolText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Icon(imageVector = Icons.Rounded.ArrowDropDown, contentDescription = null, tint = CoolText, modifier = Modifier.size(16.dp))
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(SpaceSurface)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text("$option px", color = CoolText, fontWeight = FontWeight.Bold) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

// Quick Actions Buttons Row
@Composable
fun QuickActionsRow(
    onImportClick: () -> Unit,
    onAddClick: () -> Unit,
    onClearClick: () -> Unit,
    onResetClick: () -> Unit,
    hasItems: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Import TXT Button
        Button(
            onClick = onImportClick,
            colors = ButtonDefaults.buttonColors(containerColor = AccentIndigo),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .testTag("import_txt_button")
        ) {
            Icon(imageVector = Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Importer .txt", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        // Add Prompt Button
        Button(
            onClick = onAddClick,
            colors = ButtonDefaults.buttonColors(containerColor = SpaceSurface),
            border = BorderStroke(1.dp, SpaceCard),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .testTag("add_prompt_button")
        ) {
            Icon(imageVector = Icons.Rounded.Add, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Ajouter", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CoolText)
        }

        if (hasItems) {
            // Restart / Reset failed items
            IconButton(
                onClick = onResetClick,
                modifier = Modifier
                    .background(SpaceSurface, RoundedCornerShape(10.dp))
                    .border(BorderStroke(1.dp, SpaceCard), RoundedCornerShape(10.dp))
                    .size(44.dp),
                colors = IconButtonDefaults.iconButtonColors(contentColor = SuccessGreen)
            ) {
                Icon(imageVector = Icons.Rounded.Refresh, contentDescription = "Réinitialiser les échecs")
            }

            // Clear All Button
            IconButton(
                onClick = onClearClick,
                modifier = Modifier
                    .background(SpaceSurface, RoundedCornerShape(10.dp))
                    .border(BorderStroke(1.dp, SpaceCard), RoundedCornerShape(10.dp))
                    .size(44.dp),
                colors = IconButtonDefaults.iconButtonColors(contentColor = SoftRed)
            ) {
                Icon(imageVector = Icons.Rounded.DeleteForever, contentDescription = "Vider la liste")
            }
        }
    }
}

// Tab 1: Queue / Prompts List
@Composable
fun PromptsTab(
    prompts: List<PromptEntity>,
    onDelete: (Int) -> Unit,
    onSelect: (PromptEntity) -> Unit
) {
    if (prompts.isEmpty()) {
        EmptyStateView(
            icon = Icons.Rounded.Queue,
            title = "Aucun prompt disponible",
            description = "Utilisez le bouton 'Importer .txt' ou 'Ajouter' pour charger vos prompts de génération d'images."
        )
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(prompts, key = { it.id }) { item ->
                PromptItemRow(item = item, onDelete = { onDelete(item.id) }, onClick = { onSelect(item) })
            }
        }
    }
}

@Composable
fun PromptItemRow(
    item: PromptEntity,
    onDelete: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SpaceSurface),
        border = BorderStroke(1.dp, SpaceCard)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "#${item.id}",
                        color = NeonBlue,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                    StatusBadge(status = item.status)
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = item.originalPrompt,
                    color = CoolText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.errorMessage != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.errorMessage,
                        color = SoftRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📐 ${item.width}x${item.height}",
                        fontSize = 10.sp,
                        color = MutedText,
                        fontWeight = FontWeight.Bold
                    )
                    if (item.stylePreset != "None") {
                        Text(
                            text = "🎨 ${item.stylePreset}",
                            fontSize = 10.sp,
                            color = MutedText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (item.seed > 0) {
                        Text(
                            text = "🎲 Seed: ${item.seed}",
                            fontSize = 10.sp,
                            color = MutedText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            IconButton(
                onClick = onDelete,
                colors = IconButtonDefaults.iconButtonColors(contentColor = MutedText)
            ) {
                Icon(imageVector = Icons.Rounded.Close, contentDescription = "Supprimer", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun StatusBadge(status: String) {
    val (label, bg, text) = when (status) {
        "PENDING" -> Triple("En Attente", AccentIndigo.copy(alpha = 0.25f), AccentIndigo)
        "GENERATING" -> Triple("Création...", NeonBlue.copy(alpha = 0.25f), NeonBlue)
        "SUCCESS" -> Triple("Téléchargé", SuccessGreen.copy(alpha = 0.25f), SuccessGreen)
        "FAILED" -> Triple("Échoué", SoftRed.copy(alpha = 0.25f), SoftRed)
        else -> Triple(status, SpaceCard, CoolText)
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = label.uppercase(),
            color = text,
            fontSize = 8.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

// Tab 2: Gallery Grid
@Composable
fun GalleryTab(
    prompts: List<PromptEntity>,
    onSelect: (PromptEntity) -> Unit
) {
    val successfulImages = prompts.filter { it.status == "SUCCESS" && it.localUri != null }

    if (successfulImages.isEmpty()) {
        EmptyStateView(
            icon = Icons.Rounded.Collections,
            title = "Galerie vide",
            description = "Les images générées apparaîtront ici dès qu'elles seront téléchargées automatiquement."
        )
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(successfulImages, key = { it.id }) { item ->
                GalleryGridItem(item = item, onClick = { onSelect(item) })
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GalleryGridItem(
    item: PromptEntity,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SpaceSurface),
        border = BorderStroke(1.dp, SpaceCard)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = item.localUri,
                contentDescription = item.prompt,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Blur Gradient overlay for prompt overlay text
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
                    .padding(8.dp)
            ) {
                Column {
                    Text(
                        text = item.originalPrompt,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Seed: ${item.seed}",
                        color = NeonBlue,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// Tab 3: Terminal Log Panel
@Composable
fun LogsTab(
    logs: List<String>,
    onClearLogs: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SpaceSurface),
        border = BorderStroke(1.dp, SpaceCard)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Rounded.Terminal, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Logs d'Opérations", color = CoolText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                IconButton(onClick = onClearLogs) {
                    Icon(imageVector = Icons.Rounded.DeleteSweep, contentDescription = "Effacer les logs", tint = SoftRed)
                }
            }

            Divider(color = SpaceCard, modifier = Modifier.padding(vertical = 6.dp))

            if (logs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Aucun log d'opération", color = MutedText, fontSize = 12.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(logs) { logLine ->
                        // Detect color based on content
                        val textColor = when {
                            logLine.contains("❌") -> SoftRed
                            logLine.contains("💾") || logLine.contains("✅") -> SuccessGreen
                            logLine.contains("🔄") || logLine.contains("▶️") -> NeonBlue
                            else -> CoolText
                        }

                        Text(
                            text = logLine,
                            color = textColor,
                            fontSize = 11.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

// Empty State View Component
@Composable
fun EmptyStateView(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(SpaceSurface, CircleShape)
                    .border(BorderStroke(1.dp, SpaceCard), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = NeonBlue,
                    modifier = Modifier.size(32.dp)
                )
            }

            Text(
                text = title,
                color = CoolText,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )

            Text(
                text = description,
                color = MutedText,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
        }
    }
}

// Dialog to add a single prompt manually
@Composable
fun AddPromptDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var promptInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpaceSurface,
        title = {
            Text("📝 Ajouter un prompt", color = CoolText, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Saisissez votre prompt pour la file d'attente.",
                    color = MutedText,
                    fontSize = 13.sp
                )

                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    placeholder = { Text("Un chat mignon chevauchant une licorne dans l'espace", color = MutedText) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .testTag("manual_prompt_input"),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = CoolText,
                        unfocusedTextColor = CoolText,
                        focusedBorderColor = NeonBlue,
                        unfocusedBorderColor = SpaceCard
                    ),
                    maxLines = 4
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(promptInput) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue)
            ) {
                Text("Enregistrer", color = SpaceDark, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = CoolText)
            }
        }
    )
}

// Dialog to view full image and its details
@Composable
fun ImageDetailDialog(
    item: PromptEntity,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(SpaceDark),
            color = SpaceDark
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header details
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Rounded.ArrowBack, contentDescription = "Retour", tint = CoolText)
                    }

                    Text(
                        text = "Détails de l'image #${item.id}",
                        color = CoolText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )

                    IconButton(
                        onClick = onDelete,
                        colors = IconButtonDefaults.iconButtonColors(contentColor = SoftRed)
                    ) {
                        Icon(imageVector = Icons.Rounded.Delete, contentDescription = "Supprimer l'image")
                    }
                }

                // Interactive Image Card (Displays download path or success)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 12.dp)
                        .border(BorderStroke(1.dp, SpaceCard), RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SpaceSurface)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (item.status == "SUCCESS" && item.localUri != null) {
                            AsyncImage(
                                model = item.localUri,
                                contentDescription = item.prompt,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = NeonBlue)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("Chargement de l'image...", color = MutedText)
                                }
                            }
                        }
                    }
                }

                // Technical prompt configuration data panel
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SpaceSurface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Prompt enrichi:",
                            color = NeonBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Text(
                            text = item.prompt,
                            color = CoolText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        Divider(color = SpaceCard, modifier = Modifier.padding(vertical = 4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Résolution", color = MutedText, fontSize = 9.sp)
                                Text("${item.width} x ${item.height} px", color = CoolText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            Column {
                                Text("Graine (Seed)", color = MutedText, fontSize = 9.sp)
                                Text(item.seed.toString(), color = CoolText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            Column {
                                Text("Style", color = MutedText, fontSize = 9.sp)
                                Text(item.stylePreset, color = CoolText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (item.fileName != null) {
                            Text(
                                text = "📁 Stocké sous: ${item.fileName}",
                                color = MutedText,
                                fontSize = 10.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Action Sharing Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { copyToClipboard(context, item.prompt) },
                                colors = ButtonDefaults.buttonColors(containerColor = SpaceCard),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(imageVector = Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copier prompt", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            if (item.localUri != null) {
                                Button(
                                    onClick = { shareImage(context, item.localUri) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentIndigo),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(imageVector = Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Partager", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = { openImageInGallery(context, item.localUri) },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonBlue),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(imageVector = Icons.Rounded.OpenInNew, contentDescription = null, tint = SpaceDark, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ouvrir", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SpaceDark)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Helpers
fun shareImage(context: Context, uriStr: String) {
    try {
        val uri = Uri.parse(uriStr)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Partager l'image"))
    } catch (e: Exception) {
        Toast.makeText(context, "Impossible de partager l'image", Toast.LENGTH_SHORT).show()
    }
}

fun openImageInGallery(context: Context, uriStr: String) {
    try {
        val uri = Uri.parse(uriStr)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "image/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Impossible d'ouvrir l'image", Toast.LENGTH_SHORT).show()
    }
}

fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    val clip = android.content.ClipData.newPlainText("Prompt", text)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "Prompt copié dans le presse-papiers !", Toast.LENGTH_SHORT).show()
}
