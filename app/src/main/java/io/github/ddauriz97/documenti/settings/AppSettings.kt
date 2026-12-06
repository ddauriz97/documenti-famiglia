package io.github.ddauriz97.documenti.settings

import android.content.Context
import io.github.ddauriz97.documenti.ids.Countries
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Preferenze dell'app: tema e Paese di residenza (per i documenti e i numeri proposti). */
object AppSettings {
    private const val PREFS = "impostazioni"
    private const val KEY_THEME = "tema"
    private const val KEY_COUNTRY = "paese"

    private val _theme = MutableStateFlow(ThemeMode.SYSTEM)
    val theme: StateFlow<ThemeMode> = _theme.asStateFlow()

    private val _country = MutableStateFlow(Countries.deviceDefault())
    val country: StateFlow<String> = _country.asStateFlow()

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _theme.value = runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME, null) ?: "SYSTEM") }
            .getOrDefault(ThemeMode.SYSTEM)
        _country.value = prefs.getString(KEY_COUNTRY, null) ?: Countries.deviceDefault()
    }

    fun setTheme(context: Context, mode: ThemeMode) {
        _theme.value = mode
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_THEME, mode.name).apply()
    }

    fun setCountry(context: Context, code: String) {
        _country.value = code
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_COUNTRY, code).apply()
    }
}
