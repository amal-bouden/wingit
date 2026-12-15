package com.example.gestionbudget.data

import android.content.res.Resources
import android.text.format.DateFormat
import androidx.annotation.StringRes
import java.text.SimpleDateFormat

/**
 * Text that gets translated LATER.
 *
 * The data layer (Stats, VibeCheck, AntRatio...) doesn't know which language the screen is
 * showing. So instead of building a finished English sentence, it returns a recipe:
 * "sentence R.string.ant_headline_pace, with the value 84". The screen then calls
 * text() (see ui/Localization.kt) and gets real words in the current language.
 */
sealed interface Txt {
    /** A sentence from strings.xml plus the values for its %1$s, %2$d... A value can itself be a Txt. */
    class Res(@StringRes val id: Int, vararg val args: Any) : Txt

    /**
     * A date, written the way the current language writes dates.
     * skeleton = which parts we want ("MMMd" = month + day); Android picks the order and words:
     * "Dec 14" in English, "14 déc." in French, "14 ديسمبر" in Arabic.
     */
    class Date(val millis: Long, val skeleton: String) : Txt

    /** Text that needs no translation (a number, a time like 9:00). */
    class Plain(val text: String) : Txt
}

/** Shortcut: txt(R.string.today) instead of Txt.Res(R.string.today). */
fun txt(@StringRes id: Int, vararg args: Any): Txt = Txt.Res(id, *args)

/** Turns the recipe into words, using these resources (they carry the language). */
fun Txt.resolve(resources: Resources): String = when (this) {
    is Txt.Res ->
        if (args.isEmpty()) resources.getString(id)
        else resources.getString(id, *args.map { if (it is Txt) it.resolve(resources) else it }.toTypedArray())
    is Txt.Date -> {
        val locale = resources.configuration.locales[0]
        SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, skeleton), locale).format(java.util.Date(millis))
    }
    is Txt.Plain -> text
}
