package com.enaboapps.switchify.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import com.enaboapps.switchify.R

object ExternalLinks {
    const val WEBSITE_URL = "https://www.theswitchify.app"
    const val USER_GUIDE_URL = "https://android.theswitchify.app"
    const val PRIVACY_POLICY_URL = "https://www.theswitchify.app/privacy"
}

/** Opens [url] in the user's browser, or tells them no app can open it. */
fun Context.openUrl(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.error_no_app_to_open_link, Toast.LENGTH_LONG).show()
    }
}
