package com.haseeb.quranapp.ui.reader

import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.text.HtmlCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.haseeb.quranapp.R
import com.haseeb.quranapp.data.local.entity.AyahEntity
import com.haseeb.quranapp.ui.audio.AudioPlayerSheet
import com.haseeb.quranapp.ui.audio.AudioUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    viewModel: ReaderViewModel = hiltViewModel(),
    onBackClick: () -> Unit,
    scrollToAyah: Int? = null
) {
    val ayahs by viewModel.ayahs.collectAsState()
    val screenTitle by viewModel.screenTitle.collectAsState()
    val tafsirText by viewModel.tafsirState.collectAsState()
    val quranEncMap by viewModel.quranEncTranslations.collectAsState()
    val quranEncAttribution by viewModel.quranEncAttribution.collectAsState()
    val arabicFontSize by viewModel.arabicFontSize.collectAsState()
    val translationFontSize by viewModel.translationFontSize.collectAsState()
    val showTranslation by viewModel.showTranslation.collectAsState()

    val sheetState = rememberModalBottomSheetState()
    var showBottomSheet by remember { mutableStateOf(false) }
    var showDisplaySheet by remember { mutableStateOf(false) }

    LaunchedEffect(tafsirText) {
        if (tafsirText != null && !showBottomSheet) {
            showBottomSheet = true
        }
    }

    val surahId = ayahs.firstOrNull()?.surahId ?: 1
    val audioViewModel = AudioUtils.getViewModel()
    val currentSurahId by audioViewModel.currentSurahId.collectAsState()
    val currentAyahIndex by audioViewModel.currentAyahIndex.collectAsState()
    val listState = rememberLazyListState()

    LaunchedEffect(currentAyahIndex, currentSurahId) {
        if (currentSurahId != null && ayahs.isNotEmpty()) {
            val idx = ayahs.indexOfFirst { it.surahId == currentSurahId && (it.ayahNumber - 1) == currentAyahIndex }
            if (idx >= 0) {
                listState.animateScrollToItem(idx)
            }
        }
    }

    LaunchedEffect(ayahs, scrollToAyah) {
        if (scrollToAyah != null && ayahs.isNotEmpty()) {
            val idx = ayahs.indexOfFirst { it.ayahNumber == scrollToAyah }
            if (idx != -1) {
                listState.scrollToItem(idx)
            }
        }
    }

    val bookmarkedSurahId by viewModel.bookmarkedSurahId.collectAsState()
    val bookmarkedAyahNum by viewModel.bookmarkedAyahNum.collectAsState()

    val bottomSheetState = rememberStandardBottomSheetState(
        initialValue = SheetValue.PartiallyExpanded,
        skipHiddenState = true
    )
    val scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = bottomSheetState)

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(screenTitle, fontWeight = FontWeight.Bold)
                        if (!quranEncAttribution.isNullOrBlank()) {
                            Text(
                                "Translation: QuranEnc.com ($quranEncAttribution)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showDisplaySheet = true }) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Display & Font Settings")
                    }
                }
            )
        },
        sheetContent = {
            if (ayahs.isNotEmpty()) {
                val isExpanded = bottomSheetState.targetValue == SheetValue.Expanded
                AudioPlayerSheet(surahId = surahId, isExpanded = isExpanded)
            } else {
                Spacer(modifier = Modifier.height(1.dp))
            }
        },
        sheetPeekHeight = if (ayahs.isNotEmpty()) 110.dp else 0.dp
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(items = ayahs, key = { it.id }) { ayah ->
                val isCurrent = (currentSurahId == ayah.surahId) && (currentAyahIndex == (ayah.ayahNumber - 1))
                val isBookmarked = (bookmarkedSurahId == ayah.surahId && bookmarkedAyahNum == ayah.ayahNumber)
                val overrideTranslation = quranEncMap[ayah.ayahNumber] ?: ayah.textTranslation

                AyahItem(
                    ayah = ayah,
                    translationText = overrideTranslation,
                    showTranslation = showTranslation,
                    arabicFontSize = arabicFontSize,
                    translationFontSize = translationFontSize,
                    isHighlight = isCurrent,
                    isBookmarked = isBookmarked,
                    onBookmarkClick = { viewModel.toggleBookmark(ayah.surahId, ayah.ayahNumber) },
                    onTafsirClick = {
                        viewModel.fetchTafsir(ayah.surahId, ayah.ayahNumber)
                        showBottomSheet = true
                    },
                    onPlayClick = {
                        if (audioViewModel.currentSurahId.value != ayah.surahId) {
                            audioViewModel.playSurah(ayah.surahId, startAyahIndex = ayah.ayahNumber - 1)
                        } else {
                            audioViewModel.seekToAyah(ayah.ayahNumber - 1)
                        }
                    }
                )
            }
        }

        if (showDisplaySheet) {
            ModalBottomSheet(onDismissRequest = { showDisplaySheet = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Reader Display", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show Translation", style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = showTranslation, onCheckedChange = { viewModel.toggleShowTranslation() })
                    }
                    Text("Arabic Font Size: ${arabicFontSize.toInt()} sp", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = arabicFontSize,
                        onValueChange = { viewModel.updateArabicFontSize(it) },
                        valueRange = 20f..44f
                    )
                    Text("Translation Font Size: ${translationFontSize.toInt()} sp", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = translationFontSize,
                        onValueChange = { viewModel.updateTranslationFontSize(it) },
                        valueRange = 12f..26f
                    )
                }
            }
        }

        if (showBottomSheet) {
            ModalBottomSheet(
                onDismissRequest = {
                    showBottomSheet = false
                    viewModel.clearTafsir()
                },
                sheetState = sheetState
            ) {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .padding(bottom = 32.dp)
                ) {
                    Text(
                        text = "Tafsir (Explanation)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (!viewModel.activeQuranEncTafsirTitle.isNullOrBlank()) {
                        Text(
                            text = "Tafsir: QuranEnc.com (${viewModel.activeQuranEncTafsirTitle})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    if (tafsirText == "Loading Tafsir...") {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                    } else {
                        val tText = tafsirText ?: ""
                        val isRtlTafsir = viewModel.isCurrentTafsirRtl

                        Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(scrollState)) {
                            val cleanText = tText.replace(Regex("""(?:\[\d+\]|\(\d+\))"""), "")
                            val fontColor = MaterialTheme.colorScheme.onSurface.toArgb()

                            AndroidView(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                factory = { context ->
                                    TextView(context).apply {
                                        textSize = 18f
                                        setLineSpacing(0f, 1.4f)
                                    }
                                },
                                update = { textView ->
                                    textView.setTextColor(fontColor)
                                    textView.text = HtmlCompat.fromHtml(
                                        cleanText.replace("\n", "<br>"),
                                        HtmlCompat.FROM_HTML_MODE_COMPACT
                                    )
                                    textView.layoutDirection = if (isRtlTafsir) android.view.View.LAYOUT_DIRECTION_RTL else android.view.View.LAYOUT_DIRECTION_LTR
                                    textView.textAlignment = android.view.View.TEXT_ALIGNMENT_VIEW_START
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AyahItem(
    ayah: AyahEntity,
    translationText: String? = ayah.textTranslation,
    showTranslation: Boolean = true,
    arabicFontSize: Float = 28f,
    translationFontSize: Float = 16f,
    isHighlight: Boolean = false,
    isBookmarked: Boolean = false,
    onBookmarkClick: () -> Unit = {},
    onTafsirClick: () -> Unit = {},
    onPlayClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isHighlight) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isHighlight) 4.dp else 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                text = ayah.textUthmani,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = FontFamily(Font(R.font.amiri_quran)),
                    fontSize = arabicFontSize.sp,
                    lineHeight = (arabicFontSize * 1.75f).sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )

            if (showTranslation) {
                Spacer(modifier = Modifier.height(16.dp))

                if (!translationText.isNullOrEmpty()) {
                    val isRtl = translationText.any { it in '\u0600'..'\u06FF' }
                    val cleanText = HtmlCompat.fromHtml(
                        translationText,
                        HtmlCompat.FROM_HTML_MODE_COMPACT
                    ).toString().replace(Regex("""\s+"""), " ").trim()

                    val annotatedString = buildAnnotatedString {
                        val regex = Regex("""\[?(\d{1,3})\]?""")
                        var lastIndex = 0
                        regex.findAll(cleanText).forEach { matchResult ->
                            append(cleanText.substring(lastIndex, matchResult.range.first))
                            append(" ")
                            appendInlineContent(id = "footnote", alternateText = matchResult.groupValues[1])
                            append(" ")
                            lastIndex = matchResult.range.last + 1
                        }
                        append(cleanText.substring(lastIndex))
                    }

                    val inlineContent = mapOf(
                        "footnote" to InlineTextContent(
                            Placeholder(
                                width = 22.sp,
                                height = 22.sp,
                                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                            )
                        ) { text ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.primary, shape = CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = text,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    )

                    Text(
                        text = annotatedString,
                        inlineContent = inlineContent,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = translationFontSize.sp,
                            lineHeight = (translationFontSize * 1.65f).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = if (isRtl) TextAlign.Right else TextAlign.Left,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = "Loading Translation...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${ayah.surahId}:${ayah.ayahNumber}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.outline
                )

                Row {
                    IconButton(onClick = onPlayClick) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onBookmarkClick) {
                        Icon(
                            if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    }
                    IconButton(onClick = onTafsirClick) {
                        Icon(Icons.Default.Info, contentDescription = "Tafsir", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
