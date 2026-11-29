package com.haseeb.quranapp.ui.hadith

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.haseeb.quranapp.data.local.prefs.UserPreferences
import com.haseeb.quranapp.data.remote.api.HadeethEncApiService
import com.haseeb.quranapp.data.remote.api.HadithReferenceApiService
import com.haseeb.quranapp.data.remote.dto.HadeethEncCategoryDto
import com.haseeb.quranapp.data.remote.dto.HadeethEncDetailDto
import com.haseeb.quranapp.data.remote.dto.HadeethEncSearchDto
import com.haseeb.quranapp.data.remote.dto.HadeethEncSummaryDto
import com.haseeb.quranapp.data.remote.dto.HadithRefGradeDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HadithReferenceResult(
    val bookTitle: String,
    val hadithNumber: Int,
    val sectionName: String,
    val text: String,
    val arabicText: String?,
    val grades: List<HadithRefGradeDto>
)

@HiltViewModel
class HadithViewModel @Inject constructor(
    private val api: HadeethEncApiService,
    private val refApi: HadithReferenceApiService,
    private val userPrefs: UserPreferences
) : ViewModel() {

    private val gson = Gson()

    private val _language = MutableStateFlow(userPrefs.hadithLanguage)
    val language: StateFlow<String> = _language.asStateFlow()

    private val _allCategories = MutableStateFlow<List<HadeethEncCategoryDto>>(emptyList())
    private val _visibleCategories = MutableStateFlow<List<HadeethEncCategoryDto>>(emptyList())
    val visibleCategories: StateFlow<List<HadeethEncCategoryDto>> = _visibleCategories.asStateFlow()

    private val _breadcrumbs = MutableStateFlow<List<HadeethEncCategoryDto>>(emptyList())
    val breadcrumbs: StateFlow<List<HadeethEncCategoryDto>> = _breadcrumbs.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId: StateFlow<String?> = _selectedCategoryId.asStateFlow()

    private val _hadiths = MutableStateFlow<List<HadeethEncSummaryDto>>(emptyList())
    val hadiths: StateFlow<List<HadeethEncSummaryDto>> = _hadiths.asStateFlow()

    private val _selectedDetail = MutableStateFlow<HadeethEncDetailDto?>(null)
    val selectedDetail: StateFlow<HadeethEncDetailDto?> = _selectedDetail.asStateFlow()

    private val _referenceResult = MutableStateFlow<HadithReferenceResult?>(null)
    val referenceResult: StateFlow<HadithReferenceResult?> = _referenceResult.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _searchHint = MutableStateFlow<String?>(null)
    val searchHint: StateFlow<String?> = _searchHint.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var searchJob: Job? = null

    private val englishAliasMap = mapOf(
        "namaz" to "prayer", "salah" to "prayer", "salat" to "prayer",
        "roza" to "fasting", "sawm" to "fasting", "wazu" to "ablution",
        "wudu" to "ablution", "zakat" to "zakah", "haj" to "hajj",
        "dua" to "supplication", "jannat" to "paradise", "jahannam" to "hell",
        "gunah" to "sin", "sadqa" to "charity", "sadaqah" to "charity",
        "nikah" to "marriage", "talaq" to "divorce", "waldain" to "parents",
        "maa" to "mother", "niyat" to "intention", "sabr" to "patience",
        "jhoot" to "lying", "sach" to "truth", "masjid" to "mosque"
    )

    private val urduKeywordMap = mapOf(
        "prayer" to "نماز", "namaz" to "نماز", "salah" to "نماز", "salat" to "نماز",
        "fasting" to "روزہ", "fast" to "روزہ", "roza" to "روزہ", "ramadan" to "رمضان",
        "zakat" to "زکوٰۃ", "zakah" to "زکوٰۃ", "charity" to "صدقہ", "sadqa" to "صدقہ", "sadaqah" to "صدقہ",
        "ablution" to "وضو", "wudu" to "وضو", "wazu" to "وضو",
        "hajj" to "حج", "umrah" to "عمرہ",
        "dua" to "دعا", "supplication" to "دعا",
        "paradise" to "جنت", "jannat" to "جنت", "hell" to "جہنم", "jahannam" to "جہنم",
        "parents" to "والدین", "waldain" to "والدین", "mother" to "ماں", "maa" to "ماں",
        "intention" to "نیت", "intentions" to "نیت", "niyat" to "نیت",
        "patience" to "صبر", "sabr" to "صبر", "quran" to "قرآن",
        "mosque" to "مسجد", "masjid" to "مسجد", "marriage" to "نکاح", "nikah" to "نکاح",
        "divorce" to "طلاق", "talaq" to "طلاق", "sin" to "گناہ", "gunah" to "گناہ",
        "lying" to "جھوٹ", "lie" to "جھوٹ", "jhoot" to "جھوٹ", "truth" to "سچ", "sach" to "سچ"
    )

    val referenceCollections = listOf(
        "bukhari" to "Sahih al-Bukhari",
        "muslim" to "Sahih Muslim",
        "tirmidhi" to "Jami' at-Tirmidhi",
        "abudawud" to "Sunan Abi Dawud",
        "nasai" to "Sunan an-Nasa'i",
        "ibnmajah" to "Sunan Ibn Majah",
        "malik" to "Muwatta Malik"
    )

    init {
        loadCategories()
    }

    fun changeLanguage(lang: String) {
        userPrefs.hadithLanguage = lang
        _language.value = lang
        _selectedCategoryId.value = null
        _breadcrumbs.value = emptyList()
        _searchHint.value = null
        loadCategories()
    }

    fun loadCategories() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val cats = api.getAllCategories(_language.value)
                _allCategories.value = cats
                val roots = cats.filter { it.parent_id == null }
                _visibleCategories.value = roots
                _breadcrumbs.value = emptyList()

                val preferred = roots.find { it.id == "4" } ?: roots.firstOrNull()
                if (preferred != null) {
                    selectCategory(preferred)
                } else {
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                _error.value = "Could not load HadeethEnc categories. Check your internet connection."
                _isLoading.value = false
            }
        }
    }

    fun selectCategory(category: HadeethEncCategoryDto) {
        _searchHint.value = null
        _selectedCategoryId.value = category.id

        val all = _allCategories.value
        val children = all.filter { it.parent_id == category.id }
        if (children.isNotEmpty()) {
            val path = mutableListOf<HadeethEncCategoryDto>()
            var cur: HadeethEncCategoryDto? = category
            while (cur != null) {
                path.add(0, cur)
                cur = cur.parent_id?.let { pid -> all.find { it.id == pid } }
            }
            _breadcrumbs.value = path
            _visibleCategories.value = children
        }

        loadCategoryHadiths(category.id)
    }

    fun navigateToRoot() {
        _searchHint.value = null
        val roots = _allCategories.value.filter { it.parent_id == null }
        _breadcrumbs.value = emptyList()
        _visibleCategories.value = roots
        val preferred = roots.find { it.id == "4" } ?: roots.firstOrNull()
        if (preferred != null) {
            _selectedCategoryId.value = preferred.id
            loadCategoryHadiths(preferred.id)
        }
    }

    fun navigateToBreadcrumb(category: HadeethEncCategoryDto) {
        selectCategory(category)
    }

    private fun loadCategoryHadiths(categoryId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val res = api.getHadithsByCategory(_language.value, categoryId, page = 1, perPage = 30)
                _hadiths.value = res.data
            } catch (e: Exception) {
                _error.value = "Failed to load hadiths: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchHint.value = null
            _selectedCategoryId.value?.let { loadCategoryHadiths(it) }
            return
        }
        if (query.trim().length < 2) return
        searchJob = viewModelScope.launch {
            delay(450)
            executeSearch(query)
        }
    }

    fun search(query: String) {
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchHint.value = null
            _selectedCategoryId.value?.let { loadCategoryHadiths(it) }
            return
        }
        viewModelScope.launch {
            executeSearch(query)
        }
    }

    private fun parseSearchJson(element: JsonElement): List<HadeethEncSearchDto> {
        if (!element.isJsonArray) return emptyList()
        return element.asJsonArray.mapNotNull { item ->
            runCatching { gson.fromJson(item, HadeethEncSearchDto::class.java) }
                .getOrNull()
                ?.takeIf { it.id.isNotBlank() && it.title.isNotBlank() }
        }
    }

    private fun detectReferenceQuery(query: String): Pair<String, Int>? {
        val match = Regex("""^(sahih\s+|jami\s+|sunan\s+|muwatta\s+)?([a-z\s']+?)\s*#?:?\s*(\d{1,5})$""", RegexOption.IGNORE_CASE)
            .find(query.trim()) ?: return null
        val bookRaw = match.groupValues[2].lowercase().replace("'", "").replace(" ", "")
        val num = match.groupValues[3].toIntOrNull() ?: return null
        val slug = when {
            bookRaw.contains("bukhari") -> "bukhari"
            bookRaw.contains("muslim") -> "muslim"
            bookRaw.contains("tirmidhi") || bookRaw.contains("tirmizi") -> "tirmidhi"
            bookRaw.contains("dawud") || bookRaw.contains("dawood") -> "abudawud"
            bookRaw.contains("nasai") -> "nasai"
            bookRaw.contains("majah") || bookRaw.contains("maja") -> "ibnmajah"
            bookRaw.contains("malik") || bookRaw.contains("muwatta") -> "malik"
            else -> return null
        }
        return slug to num
    }

    fun lookupReference(bookSlug: String, hadithNumber: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val langPrefix = when (_language.value) {
                    "ur" -> "urd"
                    "ar" -> "ara"
                    else -> "eng"
                }
                val primaryRes = refApi.getHadithByNumber("$langPrefix-$bookSlug", hadithNumber)
                val arabicRes = if (langPrefix != "ara") {
                    runCatching { refApi.getHadithByNumber("ara-$bookSlug", hadithNumber) }.getOrNull()
                } else null

                val item = primaryRes.hadiths.firstOrNull()
                if (item != null) {
                    val section = primaryRes.metadata.section.values.firstOrNull().orEmpty()
                    val grades = item.grades.ifEmpty {
                        if (bookSlug == "bukhari" || bookSlug == "muslim") {
                            listOf(HadithRefGradeDto("Consensus (Bukhari/Muslim)", "Sahih"))
                        } else emptyList()
                    }
                    _referenceResult.value = HadithReferenceResult(
                        bookTitle = primaryRes.metadata.name,
                        hadithNumber = item.hadithnumber,
                        sectionName = section,
                        text = item.text,
                        arabicText = arabicRes?.hadiths?.firstOrNull()?.text,
                        grades = grades
                    )
                } else {
                    _error.value = "Hadith #$hadithNumber not found in $bookSlug."
                }
            } catch (e: Exception) {
                _error.value = "Reference #$hadithNumber not found in $bookSlug."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearReferenceResult() {
        _referenceResult.value = null
    }

    private suspend fun executeSearch(rawQuery: String) {
        _isLoading.value = true
        _error.value = null
        _searchHint.value = null
        try {
            val trimmed = rawQuery.trim()

            // 1. Direct Reference Lookup (e.g. "Bukhari 1", "Tirmidhi 2875")
            detectReferenceQuery(trimmed)?.let { (book, num) ->
                lookupReference(book, num)
                return
            }

            val lang = _language.value
            val isLatinQuery = trimmed.any { it in 'a'..'z' || it in 'A'..'Z' }

            var results: List<HadeethEncSearchDto> = emptyList()

            if (lang == "ur" && isLatinQuery) {
                val mappedUr = urduKeywordMap[trimmed.lowercase()]
                    ?: trimmed.lowercase().split(" ").firstNotNullOfOrNull { urduKeywordMap[it] }
                if (mappedUr != null) {
                    results = parseSearchJson(api.searchHadithsRaw(mappedUr, "ur"))
                    if (results.isNotEmpty()) {
                        _searchHint.value = "Urdu results for \"$mappedUr\" (from \"$trimmed\")"
                    }
                }
                if (results.isEmpty()) {
                    // Cross-language fallback via English index -> loads Urdu detail on tap!
                    val enQuery = englishAliasMap[trimmed.lowercase()] ?: trimmed
                    results = parseSearchJson(api.searchHadithsRaw(enQuery, "en"))
                    if (results.isNotEmpty()) {
                        _searchHint.value = "Matched via English index (\"$enQuery\") • Tap any Hadith to read in Urdu"
                    }
                }
            } else {
                val mappedQuery = if (lang == "en") englishAliasMap[trimmed.lowercase()] else null
                val queryToRun = mappedQuery ?: trimmed
                results = parseSearchJson(api.searchHadithsRaw(queryToRun, lang))

                if (results.isEmpty() && lang == "en" && mappedQuery == null) {
                    val mappedWords = trimmed.lowercase().split(" ").map { englishAliasMap[it] ?: it }.joinToString(" ")
                    if (mappedWords != trimmed.lowercase()) {
                        results = parseSearchJson(api.searchHadithsRaw(mappedWords, "en"))
                        if (results.isNotEmpty()) {
                            _searchHint.value = "Showing results for \"$mappedWords\""
                        }
                    }
                } else if (mappedQuery != null && results.isNotEmpty()) {
                    _searchHint.value = "Showing results for \"$mappedQuery\""
                }
            }

            _hadiths.value = results.map { dto ->
                HadeethEncSummaryDto(
                    id = dto.id,
                    title = dto.title,
                    preview = dto.hadith_text
                )
            }
            if (_hadiths.value.isEmpty()) {
                _searchHint.value = "No match in HadeethEnc for \"$trimmed\". Try Reference Lookup (e.g. Bukhari 1) or Verify on Dorar.net below."
            }
        } catch (e: Exception) {
            _error.value = "Search failed: ${e.message}"
        } finally {
            _isLoading.value = false
        }
    }

    fun openHadithDetail(id: String) {
        viewModelScope.launch {
            try {
                _selectedDetail.value = api.getHadithDetail(id, _language.value)
            } catch (_: Exception) {
                // Fallback to English if Urdu translation isn't available for this specific ID
                runCatching {
                    _selectedDetail.value = api.getHadithDetail(id, "en")
                }.onFailure {
                    _error.value = "Failed to load Hadith details."
                }
            }
        }
    }

    fun clearDetail() {
        _selectedDetail.value = null
    }
}
