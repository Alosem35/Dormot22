package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject

private val Context.studyDataStore: DataStore<Preferences> by preferencesDataStore(name = "derm_notes_prefs")

class StudyPreferencesRepository(
    private val context: Context,
    private val dataStore: DataStore<Preferences> = context.studyDataStore
) {

    private object Keys {
        val THEME = stringPreferencesKey("reading_theme")
        val TEXT_SIZE = stringPreferencesKey("text_size")
        val DENSITY = stringPreferencesKey("card_density")
        val IMAGE_MODE = stringPreferencesKey("image_mode")

        val QUIZ_TIMED_DEFAULT = booleanPreferencesKey("quiz_timed_default")
        val QUIZ_INSTANT_FEEDBACK = booleanPreferencesKey("quiz_instant_feedback_default")

        val ACTIVE_TOPIC = stringPreferencesKey("active_topic")
        val BOOKMARKS = stringSetPreferencesKey("bookmarked_sections")
        val QUIZ_SCORES = stringPreferencesKey("quiz_scores_json")
        val LAST_SECTION = stringPreferencesKey("last_section_id")
        val MASTERED_SECTIONS = stringSetPreferencesKey("mastered_sections")
        val SECTION_NOTES = stringPreferencesKey("section_notes_json")
        val MISSED_MCQS = stringSetPreferencesKey("missed_mcq_ids")
        val MASTERED_PHOTOS = stringSetPreferencesKey("mastered_photo_ids")
    }

    val preferencesFlow: Flow<StudyPreferences> = dataStore.data.map { prefs ->
        StudyPreferences(
            theme = ReadingTheme.fromKey(prefs[Keys.THEME]),
            textSize = TextSizeOption.fromKey(prefs[Keys.TEXT_SIZE]),
            density = CardDensityOption.fromKey(prefs[Keys.DENSITY]),
            imageMode = ImageDisplayMode.fromKey(prefs[Keys.IMAGE_MODE]),
            quizTimedDefault = prefs[Keys.QUIZ_TIMED_DEFAULT] ?: false,
            quizInstantFeedbackDefault = prefs[Keys.QUIZ_INSTANT_FEEDBACK] ?: true,
            activeTopic = prefs[Keys.ACTIVE_TOPIC] ?: "all",
            bookmarks = prefs[Keys.BOOKMARKS] ?: emptySet(),
            quizScores = parseQuizScores(prefs[Keys.QUIZ_SCORES]),
            lastSectionId = prefs[Keys.LAST_SECTION] ?: "t1-intro",
            masteredSections = prefs[Keys.MASTERED_SECTIONS] ?: emptySet(),
            sectionNotes = parseStringMap(prefs[Keys.SECTION_NOTES]),
            missedMcqIds = prefs[Keys.MISSED_MCQS] ?: emptySet(),
            masteredPhotoIds = prefs[Keys.MASTERED_PHOTOS] ?: emptySet()
        )
    }

    suspend fun loadTableOfContents(): List<TocTopic> = withContext(Dispatchers.IO) {
        val raw = context.assets.open("toc.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val topicsArr = root.getJSONArray("topics")
        buildList(topicsArr.length()) {
            for (i in 0 until topicsArr.length()) {
                val obj = topicsArr.getJSONObject(i)
                val secArr = obj.getJSONArray("sections")
                val sections = buildList(secArr.length()) {
                    for (j in 0 until secArr.length()) {
                        val s = secArr.getJSONObject(j)
                        add(
                            TocSection(
                                id = s.getString("id"),
                                title = s.getString("title"),
                                topicId = s.getString("topicId"),
                                isQuiz = s.optBoolean("isQuiz", false)
                            )
                        )
                    }
                }
                add(
                    TocTopic(
                        id = obj.getString("id"),
                        shortTitle = obj.getString("shortTitle"),
                        fullTitle = obj.getString("fullTitle"),
                        quizSectionId = obj.getString("quizSectionId"),
                        mcqCount = obj.optInt("mcqCount", 0),
                        sections = sections
                    )
                )
            }
        }
    }

    suspend fun loadClinicalAtlas(): List<ClinicalImageItem> = withContext(Dispatchers.IO) {
        val raw = context.assets.open("atlas.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val arr = root.getJSONArray("images")
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    ClinicalImageItem(
                        id = obj.getString("id"),
                        assetPath = obj.getString("assetPath"),
                        title = obj.getString("title"),
                        detail = obj.optString("detail", ""),
                        caption = obj.optString("caption", ""),
                        topicId = obj.getString("topicId"),
                        sectionId = obj.getString("sectionId"),
                        sectionTitle = obj.optString("sectionTitle", "")
                    )
                )
            }
        }
    }

    suspend fun loadMcqBank(): List<McqQuestion> = withContext(Dispatchers.IO) {
        val raw = context.assets.open("mcq_bank.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val arr = root.getJSONArray("questions")
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val optArr = obj.getJSONArray("options")
                val options = buildList(optArr.length()) {
                    for (j in 0 until optArr.length()) {
                        add(optArr.getString(j))
                    }
                }
                add(
                    McqQuestion(
                        id = obj.getString("id"),
                        topicId = obj.getString("topicId"),
                        sectionId = obj.getString("sectionId"),
                        question = obj.getString("question"),
                        options = options,
                        correctAnswer = obj.getString("correctAnswer")
                    )
                )
            }
        }
    }

    suspend fun setTheme(theme: ReadingTheme) {
        dataStore.edit { it[Keys.THEME] = theme.jsKey }
    }

    suspend fun setTextSize(size: TextSizeOption) {
        dataStore.edit { it[Keys.TEXT_SIZE] = size.jsKey }
    }

    suspend fun setDensity(density: CardDensityOption) {
        dataStore.edit { it[Keys.DENSITY] = density.jsKey }
    }

    suspend fun setImageMode(mode: ImageDisplayMode) {
        dataStore.edit { it[Keys.IMAGE_MODE] = mode.jsKey }
    }

    suspend fun setQuizTimedDefault(enabled: Boolean) {
        dataStore.edit { it[Keys.QUIZ_TIMED_DEFAULT] = enabled }
    }

    suspend fun setQuizInstantFeedbackDefault(enabled: Boolean) {
        dataStore.edit { it[Keys.QUIZ_INSTANT_FEEDBACK] = enabled }
    }

    suspend fun setActiveTopic(topicId: String) {
        dataStore.edit { it[Keys.ACTIVE_TOPIC] = topicId }
    }

    suspend fun setLastSection(sectionId: String) {
        dataStore.edit { it[Keys.LAST_SECTION] = sectionId }
    }

    suspend fun toggleBookmark(sectionId: String) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.BOOKMARKS] ?: emptySet()
            prefs[Keys.BOOKMARKS] = if (sectionId in current) current - sectionId else current + sectionId
        }
    }

    suspend fun toggleSectionMastered(sectionId: String) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.MASTERED_SECTIONS] ?: emptySet()
            prefs[Keys.MASTERED_SECTIONS] = if (sectionId in current) current - sectionId else current + sectionId
        }
    }

    suspend fun saveSectionNote(sectionId: String, noteText: String) {
        dataStore.edit { prefs ->
            val current = parseStringMap(prefs[Keys.SECTION_NOTES]).toMutableMap()
            val trimmed = noteText.trim()
            if (trimmed.isEmpty()) {
                current.remove(sectionId)
            } else {
                current[sectionId] = trimmed
            }
            prefs[Keys.SECTION_NOTES] = serializeStringMap(current)
        }
    }

    suspend fun updateMissedMcqs(newlyMissed: Set<String>, newlyCorrect: Set<String>) {
        dataStore.edit { prefs ->
            val current = (prefs[Keys.MISSED_MCQS] ?: emptySet()).toMutableSet()
            current.removeAll(newlyCorrect)
            current.addAll(newlyMissed)
            prefs[Keys.MISSED_MCQS] = current
        }
    }

    suspend fun setPhotoMastered(photoId: String, mastered: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.MASTERED_PHOTOS] ?: emptySet()
            prefs[Keys.MASTERED_PHOTOS] = if (mastered) current + photoId else current - photoId
        }
    }

    suspend fun recordQuizScore(topicId: String, correct: Int, total: Int) {
        val safeTotal = total.coerceAtLeast(0)
        val safeCorrect = correct.coerceIn(0, safeTotal)
        dataStore.edit { prefs ->
            val current = parseQuizScores(prefs[Keys.QUIZ_SCORES]).toMutableMap()
            val prev = current[topicId]
            val shouldUpdate = when {
                prev == null -> true
                safeTotal == 0 -> false
                prev.total <= 0 -> true
                else -> {
                    val newScaled = safeCorrect.toLong() * prev.total.toLong()
                    val prevScaled = prev.correct.toLong() * safeTotal.toLong()
                    newScaled > prevScaled || (newScaled == prevScaled && safeCorrect >= prev.correct)
                }
            }
            if (shouldUpdate) {
                current[topicId] = QuizScore(correct = safeCorrect, total = safeTotal)
                prefs[Keys.QUIZ_SCORES] = serializeQuizScores(current)
            }
        }
    }

    private fun parseQuizScores(raw: String?): Map<String, QuizScore> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val json = JSONObject(raw)
            val result = mutableMapOf<String, QuizScore>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = json.optJSONObject(key) ?: continue
                result[key] = QuizScore(
                    correct = item.optInt("c", 0),
                    total = item.optInt("t", 0)
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeQuizScores(scores: Map<String, QuizScore>): String {
        val root = JSONObject()
        scores.forEach { (topicId, score) ->
            val item = JSONObject().apply {
                put("c", score.correct)
                put("t", score.total)
            }
            root.put(topicId, item)
        }
        return root.toString()
    }

    private fun parseStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val json = JSONObject(raw)
            val result = mutableMapOf<String, String>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                result[key] = json.optString(key, "")
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeStringMap(map: Map<String, String>): String {
        val root = JSONObject()
        map.forEach { (k, v) -> root.put(k, v) }
        return root.toString()
    }
}
