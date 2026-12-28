package com.vocabloop.app.domain.model

enum class StudyDirection(val labelFa: String, val isActiveRecall: Boolean) {
    EN_TO_FA("انگلیسی به فارسی", isActiveRecall = false),
    FA_TO_EN("فارسی به انگلیسی", isActiveRecall = true),
    CLOZE("تکمیل جمله", isActiveRecall = true),
    LISTENING("شنیداری", isActiveRecall = true);

    companion object {
        fun fromName(name: String): StudyDirection =
            entries.firstOrNull { it.name == name } ?: EN_TO_FA
    }
}

enum class FsrsState {
    NEW,
    LEARNING,
    REVIEW,
    RELEARNING;

    companion object {
        fun fromName(name: String): FsrsState =
            entries.firstOrNull { it.name == name } ?: NEW
    }
}

enum class ReviewRating(val value: Int, val labelFa: String, val subtitleFa: String) {
    AGAIN(1, "فراموش کردم", "مرور مجدد به‌زودی"),
    HARD(2, "سخت بود", "با زحمت به یاد آوردم"),
    GOOD(3, "خوب بود", "درست به یاد آوردم"),
    EASY(4, "آسان بود", "بلافاصله به یاد آوردم")
}

enum class Dialect(val code: String, val labelFa: String) {
    EN_US("en-US", "انگلیسی آمریکایی (US)"),
    EN_GB("en-GB", "انگلیسی بریتانیایی (UK)");

    companion object {
        fun fromCode(code: String): Dialect =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN_US
    }
}

enum class ThemeMode(val labelFa: String) {
    SYSTEM("هماهنگ با سیستم"),
    LIGHT("روشن"),
    DARK("تیره");

    companion object {
        fun fromName(name: String): ThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}
