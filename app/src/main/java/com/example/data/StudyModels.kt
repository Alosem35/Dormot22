package com.example.data

enum class AppTab {
    NOTES,
    ATLAS,
    QUIZZES,
    PROGRESS
}

enum class ReadingTheme(val jsKey: String) {
    LIGHT("light"),
    WARM("warm"),
    DARK("dark");

    fun next(): ReadingTheme = when (this) {
        LIGHT -> WARM
        WARM -> DARK
        DARK -> LIGHT
    }

    companion object {
        fun fromKey(key: String?): ReadingTheme =
            entries.firstOrNull { it.jsKey == key } ?: LIGHT
    }
}

enum class TextSizeOption(val jsKey: String) {
    SMALL("sm"),
    NORMAL("md"),
    LARGE("lg");

    companion object {
        fun fromKey(key: String?): TextSizeOption =
            entries.firstOrNull { it.jsKey == key } ?: NORMAL
    }
}

enum class CardDensityOption(val jsKey: String) {
    COMPACT("compact"),
    COMFORTABLE("comfortable");

    companion object {
        fun fromKey(key: String?): CardDensityOption =
            entries.firstOrNull { it.jsKey == key } ?: COMPACT
    }
}

enum class ImageDisplayMode(val jsKey: String) {
    FULL("full"),
    COMPACT("compact"),
    HIDDEN("hidden");

    companion object {
        fun fromKey(key: String?): ImageDisplayMode =
            entries.firstOrNull { it.jsKey == key } ?: FULL
    }
}

data class TocSection(
    val id: String,
    val title: String,
    val topicId: String,
    val isQuiz: Boolean
)

data class TocTopic(
    val id: String,
    val shortTitle: String,
    val fullTitle: String,
    val quizSectionId: String,
    val mcqCount: Int,
    val sections: List<TocSection>
)

data class ClinicalImageItem(
    val id: String,
    val assetPath: String,
    val title: String,
    val detail: String,
    val caption: String,
    val topicId: String,
    val sectionId: String,
    val sectionTitle: String
)

data class McqQuestion(
    val id: String,
    val topicId: String,
    val sectionId: String,
    val question: String,
    val options: List<String>,
    val correctAnswer: String
)

data class QuizScore(
    val correct: Int,
    val total: Int
) {
    val percentage: Int
        get() = if (total > 0) ((correct * 100f) / total).toInt() else 0
}

enum class QuizSessionMode {
    QUICK_DRILL,
    FULL_MOCK,
    MISTAKE_BANK,
    TOPIC
}

data class QuizSessionState(
    val mode: QuizSessionMode,
    val title: String,
    val topicId: String? = null,
    val questions: List<McqQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswers: Map<String, String> = emptyMap(),
    val instantFeedback: Boolean = true,
    val isTimed: Boolean = false,
    val remainingSeconds: Int = 0,
    val isSubmitted: Boolean = false
) {
    val currentQuestion: McqQuestion?
        get() = questions.getOrNull(currentIndex)

    val answeredCount: Int
        get() = selectedAnswers.size

    val correctCount: Int
        get() = questions.count { selectedAnswers[it.id] == it.correctAnswer }

    val missedInSession: List<McqQuestion>
        get() = questions.filter { selectedAnswers[it.id] != it.correctAnswer }
}

data class SpotterSessionState(
    val title: String,
    val queue: List<ClinicalImageItem> = emptyList(),
    val currentIndex: Int = 0,
    val isRevealed: Boolean = false,
    val gotItCount: Int = 0,
    val reviewAgainCount: Int = 0,
    val isFinished: Boolean = false
) {
    val currentPhoto: ClinicalImageItem?
        get() = queue.getOrNull(currentIndex)
}

data class StudyPreferences(
    // Reading Comfort
    val theme: ReadingTheme = ReadingTheme.LIGHT,
    val textSize: TextSizeOption = TextSizeOption.NORMAL,
    val density: CardDensityOption = CardDensityOption.COMPACT,
    val imageMode: ImageDisplayMode = ImageDisplayMode.FULL,
    // Quiz Simulator Toggles
    val quizTimedDefault: Boolean = false,
    val quizInstantFeedbackDefault: Boolean = true,
    // Study Progress & Navigation State
    val activeTopic: String = "all",
    val bookmarks: Set<String> = emptySet(),
    val quizScores: Map<String, QuizScore> = emptyMap(),
    val lastSectionId: String = "t1-intro",
    val masteredSections: Set<String> = emptySet(),
    val sectionNotes: Map<String, String> = emptyMap(),
    val missedMcqIds: Set<String> = emptySet(),
    val masteredPhotoIds: Set<String> = emptySet()
)
