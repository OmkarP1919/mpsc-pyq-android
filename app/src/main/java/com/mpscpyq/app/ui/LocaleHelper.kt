package com.mpscpyq.app.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.mpscpyq.app.data.model.LanguagePref

object LocaleHelper {
    fun applyLanguage(pref: LanguagePref) {
        val targetTag = pref.code
        val current = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        if (current != targetTag) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(targetTag))
        }
    }
}
