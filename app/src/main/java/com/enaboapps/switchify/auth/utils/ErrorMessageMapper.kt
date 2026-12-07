package com.enaboapps.switchify.auth.utils

import android.util.Log
import androidx.annotation.StringRes
import com.enaboapps.switchify.R

/**
 * Utility class for mapping raw API error messages to user-friendly messages.
 * Uses regex patterns to identify common error scenarios and provide clear,
 * actionable error messages to users while preserving original errors for debugging.
 */
object ErrorMessageMapper {

    private const val TAG = "ErrorMessageMapper"

    /**
     * Regex patterns paired with user-friendly error messages.
     * Patterns are case-insensitive for better matching.
     * Order matters: more specific patterns should come first.
     */
    private val errorPatterns: List<Pair<Regex, Int>> = listOf(
        // Account linking conflicts (must come before "already registered", which also matches them)
        "user.*already.*registered.*with.*different.*provider|email.*already.*exists.*with.*different.*provider|account.*linking.*required".toRegex(
            RegexOption.IGNORE_CASE
        ) to R.string.auth_error_account_linking,

        // Email format issues (must come before general email errors)
        "invalid.*email.*format|malformed.*email|email.*format.*invalid".toRegex(RegexOption.IGNORE_CASE) to
                R.string.auth_error_invalid_email,

        // OTP/Token specific errors (must come before general invalid errors)
        "incorrect.*code|invalid.*code|wrong.*code|code.*expired|token.*expired|otp.*expired|invalid.*token|token.*invalid".toRegex(
            RegexOption.IGNORE_CASE
        ) to R.string.auth_error_incorrect_code,

        // Sign up specific - user already exists (less relevant in unified flow)
        "user.*already.*registered|email.*already.*exists|already.*signed.*up".toRegex(RegexOption.IGNORE_CASE) to
                R.string.auth_error_already_registered,

        // Email-related errors (more general, comes after specific email format errors)
        "email.*not.*found|user.*not.*found|invalid.*email|email.*does.*not.*exist".toRegex(
            RegexOption.IGNORE_CASE
        ) to R.string.auth_error_email_not_found,

        // Rate limiting
        "rate.*limit|too.*many.*attempts|try.*again.*later|email.*rate.*limit".toRegex(RegexOption.IGNORE_CASE) to
                R.string.auth_error_rate_limited,

        // Network/Connection issues
        "network.*error|connection.*failed|timeout|unable.*to.*connect|no.*internet".toRegex(
            RegexOption.IGNORE_CASE
        ) to R.string.auth_error_connection,

        // Server errors
        "internal.*server.*error|server.*error|5\\d\\d.*error".toRegex(RegexOption.IGNORE_CASE) to
                R.string.auth_error_server,

        // Google OAuth specific errors
        "google.*sign.*in.*failed|google.*auth.*error|play.*services.*error".toRegex(RegexOption.IGNORE_CASE) to
                R.string.auth_error_google_sign_in_failed,

        "id.*token.*null|invalid.*id.*token|token.*verification.*failed".toRegex(RegexOption.IGNORE_CASE) to
                R.string.auth_error_google_authentication_failed,

        // Authentication service errors
        "auth.*error|authentication.*failed|unauthorized".toRegex(RegexOption.IGNORE_CASE) to
                R.string.auth_error_authentication_failed
    )

    /**
     * Maps a raw API error message to a user-friendly message.
     *
     * @param apiError The raw error message from the API
     * @param context Optional context for logging (e.g., "sendOtp", "verifyOtp")
     * @return String resource for the user-friendly error message
     */
    @StringRes
    fun mapErrorToUserFriendlyMessage(apiError: String, context: String = ""): Int {
        // Log the original error for debugging (safe for unit tests)
        try {
            Log.w(TAG, "API Error${if (context.isNotEmpty()) " ($context)" else ""}: $apiError")
        } catch (e: RuntimeException) {
            // Android Log not available in unit tests, ignore
        }

        return findMatchingPattern(apiError) ?: R.string.auth_error_generic
    }

    /**
     * Convenience method for mapping exception messages.
     */
    @StringRes
    fun mapExceptionToUserFriendlyMessage(exception: Throwable, context: String = ""): Int =
        mapErrorToUserFriendlyMessage(exception.message.orEmpty(), context)

    /**
     * For testing purposes - allows checking if a pattern would match without logging
     */
    @StringRes
    internal fun findMatchingPattern(apiError: String): Int? =
        errorPatterns.firstOrNull { (pattern, _) -> pattern.containsMatchIn(apiError) }?.second
}
