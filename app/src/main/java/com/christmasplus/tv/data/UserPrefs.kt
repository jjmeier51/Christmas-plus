package com.christmasplus.tv.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.christmasplus.tv.launch.Services

/** User settings kept on the device: which services they have, My List, and display options. */
class UserPrefs(context: Context) {
    private val sp = context.getSharedPreferences("christmas_plus", Context.MODE_PRIVATE)

    /** Services the user subscribes to. Empty set means "not set up yet" (show everything). */
    var myServices by mutableStateOf(sp.getStringSet(KEY_SERVICES, null)?.toSet() ?: emptySet())
        private set

    var onlyMyServices by mutableStateOf(sp.getBoolean(KEY_ONLY_MINE, false))
        private set

    var snowEnabled by mutableStateOf(sp.getBoolean(KEY_SNOW, true))
        private set

    var myList by mutableStateOf(sp.getStringSet(KEY_LIST, null)?.toSet() ?: emptySet())
        private set

    val hasChosenServices: Boolean get() = myServices.isNotEmpty()

    fun hasService(key: String): Boolean = myServices.isEmpty() || key in myServices

    fun toggleService(key: String) {
        // First edit starts from "all services on", so turning one off behaves as expected.
        val base = myServices.ifEmpty { Services.all.map { it.key }.toSet() }
        myServices = if (key in base) base - key else base + key
        sp.edit().putStringSet(KEY_SERVICES, myServices).apply()
    }

    fun setOnlyMine(value: Boolean) {
        onlyMyServices = value
        sp.edit().putBoolean(KEY_ONLY_MINE, value).apply()
    }

    fun setSnow(value: Boolean) {
        snowEnabled = value
        sp.edit().putBoolean(KEY_SNOW, value).apply()
    }

    fun isInList(id: String) = id in myList

    fun toggleList(id: String) {
        myList = if (id in myList) myList - id else myList + id
        sp.edit().putStringSet(KEY_LIST, myList).apply()
    }

    /** Whether a title should be shown given the "only my services" filter. */
    fun isVisible(title: Title): Boolean =
        !onlyMyServices || !hasChosenServices || title.sources.any { it.service in myServices }

    companion object {
        private const val KEY_SERVICES = "services"
        private const val KEY_ONLY_MINE = "only_mine"
        private const val KEY_SNOW = "snow"
        private const val KEY_LIST = "my_list"
    }
}
