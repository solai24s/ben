package com.example.ben.browser

/**
 * A password question from the page, waiting for the user (owner, v1.86). Shown by
 * ui/browser/LoginPromptCard; answered through [BrowserTab.answerLoginPrompt].
 */
sealed interface LoginPrompt {
    val host: String

    /** After a login: save it (or update the saved password)? */
    data class Save(
        override val host: String,
        val username: String,
        val isUpdate: Boolean,
    ) : LoginPrompt

    /** The page's login form has more than one saved account: which one? */
    data class Select(
        override val host: String,
        val usernames: List<String>,
    ) : LoginPrompt
}

/** The user's answer to a [LoginPrompt]. */
sealed interface LoginAnswer {
    data object Save : LoginAnswer
    data object NotNow : LoginAnswer
    data object Never : LoginAnswer
    data class Pick(val index: Int) : LoginAnswer
}
