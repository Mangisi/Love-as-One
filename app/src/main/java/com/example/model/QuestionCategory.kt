package com.example.model

enum class QuestionCategory(
    val title: String,
    val subtitle: String,
    val emoji: String,
    val isAdultOnly: Boolean = false
) {
    KNOW_ME(
        title = "How Well Do You Know Me?",
        subtitle = "Favourites, daily habits, and personal tastes",
        emoji = "💖"
    ),
    OUR_RELATIONSHIP(
        title = "Our Relationship",
        subtitle = "Firsts, milestones, and shared memories",
        emoji = "💑"
    ),
    DEEP_CONNECTION(
        title = "Deep Connection",
        subtitle = "Fears, values, emotional needs, and truths",
        emoji = "✨"
    ),
    FUN_AND_FUNNY(
        title = "Fun & Funny",
        subtitle = "Quirks, silly habits, and laughs",
        emoji = "😂"
    ),
    ROMANCE(
        title = "Romance",
        subtitle = "Love languages, affection, and ideal dates",
        emoji = "🌹"
    ),
    DREAMS_AND_FUTURE(
        title = "Dreams & Future",
        subtitle = "Homes, travels, and life in 5–10 years",
        emoji = "🏡"
    ),
    INTIMATE(
        title = "Intimate Couples (18+)",
        subtitle = "Romantic & intimate questions (mutual opt-in)",
        emoji = "🔥",
        isAdultOnly = true
    );

    companion object {
        val standardCategories: List<QuestionCategory> = entries.filter { !it.isAdultOnly }

        fun fromWire(raw: String): QuestionCategory? =
            entries.firstOrNull { it.name == raw }
    }
}

enum class AnswerType {
    MULTIPLE_CHOICE,
    SHORT_TEXT,
    NUMBER,
    DATE,
    CUSTOM;

    companion object {
        fun fromWire(raw: String): AnswerType =
            entries.firstOrNull { it.name == raw } ?: SHORT_TEXT
    }
}

enum class QuestionDifficulty(val label: String) {
    ALL("Balanced Mix"),
    LIGHT("Light & Playful"),
    DEEP("Deep & Thoughtful");

    companion object {
        fun fromWire(raw: String): QuestionDifficulty =
            entries.firstOrNull { it.name == raw } ?: ALL
    }
}
