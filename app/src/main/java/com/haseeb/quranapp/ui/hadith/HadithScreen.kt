package com.haseeb.quranapp.ui.hadith

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HadithScreen(
    viewModel: HadithViewModel = hiltViewModel(),
    onBackClick: () -> Unit
) {
    val language by viewModel.language.collectAsState()
    val visibleCategories by viewModel.visibleCategories.collectAsState()
    val breadcrumbs by viewModel.breadcrumbs.collectAsState()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsState()
    val hadiths by viewModel.hadiths.collectAsState()
    val selectedDetail by viewModel.selectedDetail.collectAsState()
    val referenceResult by viewModel.referenceResult.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val searchHint by viewModel.searchHint.collectAsState()
    val error by viewModel.error.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showRefDialog by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Hadith & Verification", fontWeight = FontWeight.Bold)
                        Text(
                            "Source: HadeethEnc.com",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    listOf("en" to "EN", "ur" to "UR", "ar" to "AR").forEach { (code, label) ->
                        FilterChip(
                            selected = language == code,
                            onClick = { viewModel.changeLanguage(code) },
                            label = { Text(label) },
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    viewModel.onSearchQueryChanged(it)
                },
                placeholder = { Text("Search topic or ref (e.g. prayer, namaz, Bukhari 1)...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = {
                                focusManager.clearFocus()
                                viewModel.search(searchQuery)
                            }) { Text("Go") }
                            IconButton(onClick = {
                                searchQuery = ""
                                viewModel.search("")
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear")
                            }
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    focusManager.clearFocus()
                    viewModel.search(searchQuery)
                }),
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Quick Reference Lookup & Dorar Authenticity Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = { showRefDialog = true },
                    label = { Text("Lookup Reference & Grade") },
                    leadingIcon = { Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                AssistChip(
                    onClick = {
                        val q = Uri.encode(searchQuery.ifBlank { "" })
                        val url = "https://dorar.net/hadith/search?q=$q"
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    },
                    label = { Text("Verify on Dorar") },
                    leadingIcon = { Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }

            if (breadcrumbs.isNotEmpty() && searchQuery.isBlank()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        AssistChip(
                            onClick = { viewModel.navigateToRoot() },
                            label = { Text("All Topics") },
                            leadingIcon = { Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                    items(breadcrumbs, key = { "bc_${it.id}" }) { crumb ->
                        AssistChip(
                            onClick = { viewModel.navigateToBreadcrumb(crumb) },
                            label = { Text(crumb.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }

            if (visibleCategories.isNotEmpty() && searchQuery.isBlank()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visibleCategories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = { viewModel.selectCategory(cat) },
                            label = { Text("${cat.title} (${cat.hadeeths_count})") }
                        )
                    }
                }
            }

            if (!searchHint.isNullOrBlank()) {
                Text(
                    text = searchHint ?: "",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    error != null -> Column(
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(error ?: "", color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = {
                            if (searchQuery.isNotBlank()) viewModel.search(searchQuery)
                            else viewModel.loadCategories()
                        }) { Text("Retry") }
                    }
                    else -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(hadiths, key = { it.id }) { item ->
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.openHadithDetail(item.id) }
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (!item.preview.isNullOrBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            item.preview,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "Tap to read full Hadith & Sharh • Source: HadeethEnc.com",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRefDialog) {
        var selectedBook by remember { mutableStateOf("bukhari") }
        var numberInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRefDialog = false },
            title = { Text("Lookup Hadith by Reference") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Verify narration text and scholarly grading (Sahih / Hasan / Da'if / Mawdu').",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(viewModel.referenceCollections) { (slug, label) ->
                            FilterChip(
                                selected = selectedBook == slug,
                                onClick = { selectedBook = slug },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = numberInput,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) numberInput = it },
                        label = { Text("Hadith Number (e.g. 1, 395, 2875)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val num = numberInput.toIntOrNull()
                        if (num != null && num > 0) {
                            showRefDialog = false
                            viewModel.lookupReference(selectedBook, num)
                        }
                    }
                ) { Text("Verify") }
            },
            dismissButton = {
                TextButton(onClick = { showRefDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (referenceResult != null) {
        val ref = referenceResult!!
        ModalBottomSheet(onDismissRequest = { viewModel.clearReferenceResult() }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("${ref.bookTitle} #${ref.hadithNumber}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (ref.sectionName.isNotBlank()) {
                    Text(ref.sectionName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                if (ref.grades.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ref.grades.forEach { g ->
                            val isWeakOrFabricated = g.grade.contains("Da'if", true) ||
                                g.grade.contains("Daif", true) ||
                                g.grade.contains("Mawdu", true) ||
                                g.grade.contains("Weak", true)
                            val badgeColor = if (isWeakOrFabricated) Color(0xFFC62828) else Color(0xFF2E7D32)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = badgeColor, modifier = Modifier.size(16.dp))
                                Text("${g.name}: ${g.grade}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = badgeColor)
                            }
                        }
                    }
                }
                if (!ref.arabicText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(ref.arabicText, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp))
                    }
                }
                Text(ref.text, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }

    if (selectedDetail != null) {
        val detail = selectedDetail!!
        ModalBottomSheet(onDismissRequest = { viewModel.clearDetail() }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(detail.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (detail.grade.isNotBlank()) {
                        AssistChip(onClick = {}, label = { Text(detail.grade) })
                    }
                    if (detail.attribution.isNotBlank()) {
                        AssistChip(onClick = {}, label = { Text(detail.attribution) })
                    }
                }

                if (!detail.hadeeth_ar.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            detail.hadeeth_ar,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                Text(detail.hadeeth, style = MaterialTheme.typography.bodyLarge)

                if (detail.explanation.isNotBlank()) {
                    HorizontalDivider()
                    Text("Explanation (Sharh)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(detail.explanation, style = MaterialTheme.typography.bodyMedium)
                }

                Text(
                    "Source: HadeethEnc.com (Only authentic Sahih/Hasan narrations are indexed)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
