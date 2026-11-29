package com.haseeb.quranapp.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

private val DownloadedGreen = Color(0xFF2E7D32)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    onBackClick: () -> Unit,
    onPrayerSettingsClick: () -> Unit = {}
) {
    val selectedReciter by viewModel.selectedReciterId.collectAsState()
    val selectedTranslation by viewModel.selectedTranslationId.collectAsState()
    val selectedTafsir by viewModel.selectedTafsirId.collectAsState()
    val activeQuranEncTafsirKey by viewModel.activeQuranEncTafsirKey.collectAsState()
    val activeQuranEncTafsirTitle by viewModel.activeQuranEncTafsirTitle.collectAsState()
    val activeQuranEncKey by viewModel.activeQuranEncKey.collectAsState()
    val activeQuranEncTitle by viewModel.activeQuranEncTitle.collectAsState()
    val quranEncList by viewModel.quranEncList.collectAsState()
    val allTafsirs by viewModel.allTafsirs.collectAsState()
    val isLoadingTafsirs by viewModel.isLoadingTafsirs.collectAsState()
    val downloadedCounts by viewModel.downloadedQuranEncCounts.collectAsState()
    val isLoadingQuranEnc by viewModel.isLoadingQuranEnc.collectAsState()
    val quranEncProgress by viewModel.quranEncProgress.collectAsState()

    val updateInfo by viewModel.appUpdateManager.updateInfo.collectAsState()
    val isCheckingUpdate by viewModel.appUpdateManager.isChecking.collectAsState()
    val updateProgress by viewModel.appUpdateManager.downloadProgress.collectAsState()
    val updateStatus by viewModel.appUpdateManager.statusMessage.collectAsState()

    var showQuranEncDialog by remember { mutableStateOf(false) }
    var showTafsirDialog by remember { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Preferences", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                    titleContentColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SettingsCard(
                title = "Audio Reciter",
                description = "Choose your preferred reciter for audio playback.",
                icon = Icons.Rounded.Headset,
                options = viewModel.reciterOptions,
                selectedId = selectedReciter,
                onSelected = { viewModel.updateReciter(it) }
            )

            SettingsCard(
                title = "Bundled Translation",
                description = "Pre-downloaded offline Urdu & English translations.",
                icon = Icons.Rounded.Translate,
                options = viewModel.translationOptions,
                selectedId = if (activeQuranEncKey == null) selectedTranslation else -1,
                allDownloaded = true,
                onSelected = { viewModel.updateTranslation(it) }
            )

            // QuranEnc Multilingual Translations Card
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("QuranEnc Translations (70+ Languages)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Source: QuranEnc.com • ${downloadedCounts.size} downloaded",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (!activeQuranEncTitle.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = DownloadedGreen, modifier = Modifier.size(18.dp))
                            Text(
                                "Active: $activeQuranEncTitle",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = DownloadedGreen
                            )
                        }
                    }
                    if (quranEncProgress != null) {
                        Text(quranEncProgress ?: "", style = MaterialTheme.typography.bodySmall)
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.loadQuranEncTranslations()
                                showQuranEncDialog = true
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Browse & Download")
                        }
                        if (!activeQuranEncTitle.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = { viewModel.clearQuranEnc() },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Use Bundled")
                            }
                        }
                    }
                }
            }

            // Bundled Quick Tafsirs + All Languages Tafsir Browser
            SettingsCard(
                title = "Bundled Tafsir Source",
                description = "Select bundled exegesis or browse all supported languages below.",
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                options = viewModel.tafsirOptions,
                selectedId = if (activeQuranEncTafsirKey == null) selectedTafsir else -1,
                allDownloaded = true,
                fallbackText = activeQuranEncTafsirTitle ?: "Online Tafsir Selected",
                onSelected = { viewModel.updateTafsir(it) }
            )

            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("All-Language Tafsirs (11 Languages)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Arabic, Urdu, English, Turkish, Persian, Indonesian, Bengali, Russian, Kurdish, Swahili, Chinese", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (!activeQuranEncTafsirTitle.isNullOrBlank()) {
                        Text(
                            "Active: $activeQuranEncTafsirTitle",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = DownloadedGreen
                        )
                    }
                    Button(
                        onClick = {
                            viewModel.loadAllTafsirs()
                            showTafsirDialog = true
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Browse All Tafsirs")
                    }
                }
            }

            ElevatedCard(
                onClick = onPrayerSettingsClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(20.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Mosque, contentDescription = null)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Prayer Times & Qibla Settings", fontWeight = FontWeight.Bold)
                            Text("GPS detection, City, Hanafi / Shafi'i & Method", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                }
            }

            // In-App Auto Updater Card
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("App Updates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Installed: v${viewModel.appUpdateManager.getCurrentVersionName()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!updateStatus.isNullOrBlank()) {
                        Text(updateStatus ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }

                    Button(
                        onClick = { viewModel.checkForAppUpdates() },
                        enabled = !isCheckingUpdate,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (isCheckingUpdate) "Checking..." else "Check for Updates")
                    }
                }
            }
        }
    }

    if (showQuranEncDialog) {
        var filter by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showQuranEncDialog = false },
            title = { Text("QuranEnc Translations") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = filter,
                        onValueChange = { filter = it },
                        placeholder = { Text("Filter by language or title...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isLoadingQuranEnc) {
                        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        val filtered = quranEncList
                            .filter {
                                it.title.contains(filter, ignoreCase = true) ||
                                    it.language_iso_code.contains(filter, ignoreCase = true)
                            }
                            .sortedByDescending { (downloadedCounts[it.key] ?: 0) > 0 }
                        LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                            items(filtered, key = { it.key }) { item ->
                                val surahCount = downloadedCounts[item.key] ?: 0
                                val isDownloaded = surahCount >= 114
                                val isPartiallyCached = surahCount in 1..113
                                val isActive = activeQuranEncKey == item.key

                                ListItem(
                                    headlineContent = {
                                        Text(
                                            item.title,
                                            fontWeight = if (isActive || isDownloaded) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    supportingContent = {
                                        val statusLabel = when {
                                            isActive && isDownloaded -> "Active • Downloaded (114/114)"
                                            isDownloaded -> "Downloaded (114/114 Surahs)"
                                            isPartiallyCached -> "Cached ($surahCount/114 Surahs) • Tap to finish"
                                            else -> "Tap to download"
                                        }
                                        Text("${item.language_iso_code.uppercase()} • $statusLabel")
                                    },
                                    trailingContent = {
                                        when {
                                            isDownloaded -> Icon(Icons.Rounded.CheckCircle, contentDescription = "Downloaded", tint = DownloadedGreen)
                                            isPartiallyCached -> Icon(Icons.Rounded.DownloadForOffline, contentDescription = "Partial", tint = Color(0xFFF57C00))
                                            else -> Icon(Icons.Rounded.Download, contentDescription = "Download", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    modifier = Modifier.clickable {
                                        viewModel.selectAndDownloadQuranEnc(item)
                                        showQuranEncDialog = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQuranEncDialog = false }) { Text("Close") }
            }
        )
    }

    if (showTafsirDialog) {
        var filter by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTafsirDialog = false },
            title = { Text("All Tafsir Sources") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = filter,
                        onValueChange = { filter = it },
                        placeholder = { Text("Filter language (e.g. Turkish, Urdu, Bengali)...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isLoadingTafsirs) {
                        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        val filtered = allTafsirs.filter {
                            it.title.contains(filter, ignoreCase = true) ||
                                it.language.contains(filter, ignoreCase = true)
                        }
                        LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                            items(filtered, key = { it.quranEncKey ?: "qc_${it.id}_${it.language}" }) { item ->
                                val isActive = if (item.quranEncKey != null) {
                                    activeQuranEncTafsirKey == item.quranEncKey
                                } else {
                                    activeQuranEncTafsirKey == null && selectedTafsir == item.id
                                }
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            item.title,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    supportingContent = {
                                        Text("${item.language}${if (item.isBundledOffline) " • Bundled Offline" else " • On-demand + Cached"}")
                                    },
                                    trailingContent = {
                                        when {
                                            isActive -> Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = DownloadedGreen)
                                            item.isBundledOffline -> Icon(Icons.Rounded.CheckCircleOutline, contentDescription = "Bundled", tint = DownloadedGreen)
                                            else -> Icon(Icons.Rounded.CloudDownload, contentDescription = "On-demand", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    modifier = Modifier.clickable {
                                        viewModel.selectTafsirItem(item)
                                        showTafsirDialog = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTafsirDialog = false }) { Text("Close") }
            }
        )
    }

    val availableUpdate = updateInfo
    if (availableUpdate != null && availableUpdate.isUpdateAvailable) {
        com.haseeb.quranapp.ui.components.UpdateDialog(
            info = availableUpdate,
            downloadProgress = updateProgress,
            statusMessage = updateStatus,
            onUpdateClick = { viewModel.startAppUpdate(availableUpdate) },
            onDismiss = { viewModel.appUpdateManager.dismissUpdateDialog() }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsCard(
    title: String,
    description: String,
    icon: ImageVector,
    options: List<SelectionOption>,
    selectedId: Int,
    allDownloaded: Boolean = false,
    fallbackText: String = "Using Online Source",
    onSelected: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedOption = options.find { it.id == selectedId }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                OutlinedTextField(
                    value = selectedOption?.name ?: fallbackText,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    shape = RoundedCornerShape(12.dp)
                )

                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    options.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option.name,
                                    fontWeight = if (option.id == selectedId) FontWeight.Bold else FontWeight.Normal,
                                    color = if (option.id == selectedId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            trailingIcon = if (allDownloaded) {
                                {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "Downloaded",
                                        tint = DownloadedGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                onSelected(option.id)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}
