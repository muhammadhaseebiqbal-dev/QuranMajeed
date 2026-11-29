package com.haseeb.quranapp.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.haseeb.quranapp.data.download.DownloadStatus
import com.haseeb.quranapp.data.download.SurahDownloadManager
import com.haseeb.quranapp.data.local.entity.SurahEntity
import com.haseeb.quranapp.ui.audio.AudioUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MainScreen(
    viewModel: HomeViewModel = hiltViewModel(),
    onSurahClick: (Int) -> Unit,
    onJuzClick: (Int) -> Unit,
    onResumeClick: (surahId: Int, ayahNum: Int) -> Unit,
    onPrayerTimesClick: () -> Unit = {},
    onHadithClick: () -> Unit = {},
    onSettingsClick: () -> Unit
) {
    val surahs by viewModel.surahs.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val bookmarkedSurahId by viewModel.bookmarkedSurahId.collectAsState()
    val bookmarkedAyahNum by viewModel.bookmarkedAyahNum.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val prayerSchedule by viewModel.prayerSchedule.collectAsState()
    val updateInfo by viewModel.appUpdateManager.updateInfo.collectAsState()
    val updateProgress by viewModel.appUpdateManager.downloadProgress.collectAsState()
    val updateStatus by viewModel.appUpdateManager.statusMessage.collectAsState()

    val downloadManager = viewModel.downloadManager
    var showSearchBar by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshBookmarks()
    }

    val tabs = listOf("Surah", "Juz")
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        floatingActionButton = {
            val audioVm = AudioUtils.getViewModel()
            val isGlobalPlaying by audioVm.isPlaying.collectAsState()
            val activeSurahId by audioVm.currentSurahId.collectAsState()
            val currentAyahIndex by audioVm.currentAyahIndex.collectAsState()

            if (activeSurahId != null) {
                ExtendedFloatingActionButton(
                    onClick = { onResumeClick(activeSurahId!!, currentAyahIndex + 1) },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    icon = {
                        IconButton(onClick = { audioVm.togglePlayPause() }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                if (isGlobalPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isGlobalPlaying) "Pause" else "Play",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    text = {
                        val sName = surahs.find { it.id == activeSurahId }?.nameSimple ?: "Surah"
                        Text("Active: $sName ${currentAyahIndex + 1}", style = MaterialTheme.typography.labelLarge)
                    }
                )
            }
        },
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Quran Majeed", fontWeight = FontWeight.Bold) },
                    actions = {
                        IconButton(onClick = {
                            showSearchBar = !showSearchBar
                            if (!showSearchBar) viewModel.onSearchQueryChange("")
                        }) {
                            Icon(
                                if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "Search"
                            )
                        }
                        if (bookmarks.isNotEmpty()) {
                            IconButton(onClick = { showBookmarksSheet = true }) {
                                Icon(Icons.Rounded.Bookmarks, contentDescription = "Bookmarks")
                            }
                        }
                        IconButton(onClick = onSettingsClick) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )

                if (showSearchBar) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.onSearchQueryChange(it) },
                        placeholder = { Text("Search Surahs or Ayahs...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                } else {
                    // Prayer & Hadith Expressive Quick Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Card(
                            onClick = onPrayerTimesClick,
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            modifier = Modifier.weight(1.25f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Mosque,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        "${prayerSchedule.nextPrayerName} • ${prayerSchedule.nextPrayerTime}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${prayerSchedule.countdownText} • ${prayerSchedule.cityName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Card(
                            onClick = onHadithClick,
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.weight(0.95f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        "Hadith",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "HadeethEnc",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }

                    // Resume Reading Button
                    if (bookmarkedSurahId != -1 && bookmarkedAyahNum != -1) {
                        val surahName = surahs.find { it.id == bookmarkedSurahId }?.nameSimple ?: "Surah $bookmarkedSurahId"
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .clickable { onResumeClick(bookmarkedSurahId, bookmarkedAyahNum) },
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Resume Reading", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                    Text("$surahName - Ayah $bookmarkedAyahNum", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                }
                                Icon(Icons.Default.PlayArrow, contentDescription = "Resume", tint = MaterialTheme.colorScheme.onTertiaryContainer)
                            }
                        }
                    }
                }

                if (!showSearchBar || searchQuery.isBlank()) {
                    TabRow(selectedTabIndex = pagerState.currentPage) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = pagerState.currentPage == index,
                                onClick = {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(index)
                                    }
                                },
                                text = { Text(title) }
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (showSearchBar && searchQuery.isNotBlank()) {
                val filteredSurahs = surahs.filter {
                    it.nameSimple.contains(searchQuery, ignoreCase = true) ||
                        it.nameArabic.contains(searchQuery) ||
                        it.id.toString() == searchQuery.trim()
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (filteredSurahs.isNotEmpty()) {
                        item {
                            Text("Surahs", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        items(filteredSurahs, key = { "s_${it.id}" }) { surah ->
                            SurahItem(surah = surah, onClick = { onSurahClick(surah.id) }, downloadManager = downloadManager)
                        }
                    }
                    if (searchResults.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(8.dp))
                            Text("Ayah Matches (${searchResults.size})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        items(searchResults, key = { "a_${it.id}" }) { ayah ->
                            val sName = surahs.find { it.id == ayah.surahId }?.nameSimple ?: "Surah ${ayah.surahId}"
                            Card(
                                onClick = { onResumeClick(ayah.surahId, ayah.ayahNumber) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("$sName • ${ayah.surahId}:${ayah.ayahNumber}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(4.dp))
                                    Text(ayah.textUthmani, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    if (!ayah.textTranslation.isNullOrBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(ayah.textTranslation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (isLoading && surahs.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (error != null && surahs.isEmpty()) {
                Text(
                    text = error ?: "Unknown error",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    if (page == 0) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(items = surahs, key = { it.id }) { surah ->
                                SurahItem(
                                    surah = surah,
                                    onClick = { onSurahClick(surah.id) },
                                    downloadManager = downloadManager
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(30) { index ->
                                val juzId = index + 1
                                JuzItem(
                                    juzId = juzId,
                                    onClick = { onJuzClick(juzId) },
                                    downloadManager = downloadManager
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBookmarksSheet) {
        ModalBottomSheet(onDismissRequest = { showBookmarksSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp).padding(bottom = 24.dp)) {
                Text("Saved Bookmarks", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 360.dp)) {
                    items(bookmarks, key = { it.id }) { bm ->
                        Card(
                            onClick = {
                                showBookmarksSheet = false
                                onResumeClick(bm.surahId, bm.ayahNumber)
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${bm.surahName} • Ayah ${bm.ayahNumber}", fontWeight = FontWeight.SemiBold)
                                Icon(Icons.Default.PlayArrow, contentDescription = "Open")
                            }
                        }
                    }
                }
            }
        }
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

@Composable
fun JuzItem(juzId: Int, onClick: () -> Unit, downloadManager: SurahDownloadManager? = null) {
    val juzNames = listOf(
        "Alm", "Sayaqool", "Tilkal Rusul", "Lan Tana Loo", "Wal Mohsanat",
        "La Yuhibbullah", "Wa Iza Samiu", "Wa Lau Annana", "Qalal Malao", "Wa A'lamu",
        "Yatazeroon", "Wa Mamin Da'abat", "Wa Ma Ubrioo", "Rubama", "Subhanallazi",
        "Qal Alam", "Iqtaraba", "Qadd Aflaha", "Wa Qalallazina", "A'man Khalaqa",
        "Utlu Ma Oohi", "Wa Manyaqnut", "Wa Mali", "Faman Azlam", "Elahe Yuruddo",
        "Ha'a Meem", "Qala Fama Khatbukum", "Qadd Sami Allah", "Tabarakallazi", "Amma Yatasa'aloon"
    )

    val juzArabicNames = listOf(
        "الم", "سيقول", "تلك الرسل", "لن تنالوا", "والمحصنات",
        "لا يحب الله", "وإذا سمعوا", "ولو أننا", "قال الملأ", "واعلموا",
        "يعتذرون", "وما من دابة", "وما أبرئ", "ربما", "سبحان الذي",
        "قال ألم", "اقترب", "قد أفلح", "وقال الذين", "أمن خلق",
        "اتل ما أوحى", "ومن يقنت", "وما لي", "فمن أظلم", "إليه يرد",
        "حم", "قال فما خطبكم", "قد سمع الله", "تبارك الذي", "عم يتساءلون"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.tertiaryContainer)
            ) {
                Text(
                    text = juzId.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Juz $juzId",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = juzNames.getOrElse(juzId - 1) { "Juz $juzId" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = juzArabicNames.getOrElse(juzId - 1) { "" },
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun SurahItem(surah: SurahEntity, onClick: () -> Unit, downloadManager: SurahDownloadManager? = null) {
    val downloadStates = if (downloadManager != null) {
        downloadManager.downloadStates.collectAsState().value
    } else {
        emptyMap()
    }
    val state = downloadStates[surah.id]

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 8.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Text(
                    text = surah.id.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = surah.nameSimple,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${surah.versesCount} Verses",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = surah.nameArabic,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.width(4.dp))

            if (downloadManager != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(40.dp)
                ) {
                    when (state?.status) {
                        DownloadStatus.DOWNLOADING -> {
                            com.haseeb.quranapp.ui.components.WavyCircularProgress(
                                progress = state.progress,
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.5.dp,
                                progressColor = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                        DownloadStatus.COMPLETED -> {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Downloaded",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        else -> {
                            IconButton(
                                onClick = { downloadManager.downloadSurah(surah.id) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Download Surah",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
