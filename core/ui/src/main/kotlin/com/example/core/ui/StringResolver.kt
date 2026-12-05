package com.example.core.ui

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import com.example.core.model.AppLanguage
import kotlinx.coroutines.flow.StateFlow

/**
 * Resolves strings outside composition (ViewModel messages) in the language currently shown, so
 * they follow the EN toggle like the rest of the interface.
 */
class StringResolver(private val context: Context, private val language: StateFlow<AppLanguage>) {
  fun get(@StringRes id: Int, vararg args: Any): String {
    val config = Configuration(context.resources.configuration).apply { setLocale(language.value.locale) }
    return context.createConfigurationContext(config).resources.getString(id, *args)
  }
}
