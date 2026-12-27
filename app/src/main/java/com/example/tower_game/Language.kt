package com.example.tower_game

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.annotation.StringRes
import androidx.core.content.edit
import java.util.Locale

internal object Languages {
    // Autonyms stay readable even if the player selected the wrong language.
    val names = linkedMapOf(
        "en" to "English", "ru" to "Русский", "es" to "Español",
        "de" to "Deutsch", "fr" to "Français", "zh" to "简体中文", "ja" to "日本語"
    )

    fun resolve(preference: String, system: Locale): String =
        preference.ifEmpty { system.language }.takeIf { it in names } ?: "en"

    fun preference(context: Context): String {
        val code = if (Build.VERSION.SDK_INT >= 33) {
            val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
            if (locales.isEmpty) "" else locales[0].language
        } else {
            context.getSharedPreferences("guardians", Context.MODE_PRIVATE).getString("language", "")
        }
        return code?.takeIf { it in names }.orEmpty()
    }

    private fun locale(code: String): Locale =
        Locale.forLanguageTag(if (code == "zh") "zh-Hans" else code)

    fun select(context: Context, code: String) {
        require(code.isEmpty() || code in names)
        if (Build.VERSION.SDK_INT >= 33) {
            val locales = if (code.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList(locale(code))
            context.getSystemService(LocaleManager::class.java).applicationLocales = locales
        } else {
            context.getSharedPreferences("guardians", Context.MODE_PRIVATE).edit { putString("language", code) }
        }
    }

    fun resources(context: Context, preference: String = preference(context)): Resources {
        val system = if (Build.VERSION.SDK_INT >= 33)
            context.getSystemService(LocaleManager::class.java).systemLocales[0]
        else context.resources.configuration.locales[0]
        // Force one supported locale. An unsupported primary language must not
        // silently select a secondary system language or a dependency's strings.
        val language = locale(resolve(preference, system))
        val config = Configuration(context.resources.configuration)
        config.setLocales(LocaleList(language))
        return context.createConfigurationContext(config).resources
    }
}

// Read names through the current view, never cache a translated value in an enum.
interface GameLabels {
    val strings: Resources

    fun tr(@StringRes id: Int) = strings.getString(id)
    fun tr(@StringRes id: Int, vararg args: Any) = strings.getString(id, *args)
    fun coinsLabel(amount: Int) = strings.getQuantityString(R.plurals.coins, amount, amount)
    fun eraName(index: Int) = tr(eraIds[index])

    val Branch.title get() = tr(titleId)
    val Tower.title get() = tr(titleId)
    val Tower.effect get() = tr(effectId)
    val Mob.title get() = tr(titleId)
    val Mob.effect get() = tr(effectId)
    val Mob.tip get() = tr(tipId)
    val Discovery.title get() = tr(titleId)
    val Condition.title get() = tr(titleId)
    val Condition.effect get() = tr(effectId)
    val Condition.tip get() = tr(tipId)
    val Difficulty.title get() = tr(titleId)
    val Objective.title get() = tr(titleId)
    val Objective.requirement get() = tr(requirementId)
    val Objective.reward get() = if (repair > 0) tr(R.string.castle_gain, repair) else "+" + coinsLabel(coins)
    val Field.title get() = tr(titleId)
    val Terrain.label get() = if (labelId == 0) "" else tr(labelId)
    val Priority.title get() = tr(titleId)
    val Order.title get() = tr(titleId)
    val Order.effect get() = tr(effectId)
}

private val eraIds = intArrayOf(R.string.age_ancient, R.string.age_middle, R.string.age_electric, R.string.age_future)

internal fun GameView.drawLanguageButton() = with(art) {
    val code = strings.configuration.locales[0].language.uppercase(Locale.ROOT)
    button(325f,9f,65f,38f,"")
    oval(342f,28f,9f,9f,GOLD,1.3f)
    oval(342f,28f,4f,9f,GOLD,1.1f)
    line(333f,28f,351f,28f,GOLD,1.1f)
    text(code,369f,28f,14f,CREAM)
    hit(320f,3f,80f,49f) { menu = Menu.LANGUAGE }
}

internal fun GameView.drawLanguages() = with(art) {
    val y = (h-578f)/2
    box(23f,y+5,354f,578f,22f,INK)
    box(23f,y,354f,578f,22f,0xff264755.toInt(),INK,BRONZE,3f)
    box(27f,y+4,346f,570f,19f,0,edge=GOLD)
    text(tr(R.string.language),200f,y+39,25f,GOLD,title=true,maxW=310f)
    val current = Languages.preference(context)
    fun row(index: Int, code: String, name: String) {
        val top = y+72+index*54
        button(48f,top,304f,45f,name,code == current,17f)
        hit(44f,top-3,312f,52f) {
            Languages.select(context,code)
            refreshLanguage()
            back()
        }
    }
    row(0,"",tr(R.string.system_language))
    Languages.names.entries.forEachIndexed { index, (code,name) -> row(index+1,code,name) }
    button(48f,y+511,304f,45f,tr(R.string.back))
    hit(44f,y+507,312f,53f) { back() }
}
