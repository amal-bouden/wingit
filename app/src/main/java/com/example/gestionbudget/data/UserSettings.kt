package com.example.gestionbudget.data

import androidx.annotation.StringRes
import com.example.gestionbudget.R

// Each "enum class" is a fixed list of choices.
// label is NOT the text itself but the id of a text in res/values/strings.xml (R.string.xxx).
// Android picks the French or Arabic version of that text automatically, depending on the language.
// @StringRes tells Android Studio "this Int must be a string id", so it warns if you pass anything else.

enum class Gender(@StringRes val label: Int) {
    FEMALE(R.string.gender_female), MALE(R.string.gender_male), UNSPECIFIED(R.string.gender_unspecified)
}

enum class AgeRange(@StringRes val label: Int) {
    UNDER_18(R.string.age_under_18), FROM_18_TO_24(R.string.age_18_24), FROM_25_TO_34(R.string.age_25_34),
    FROM_35_TO_44(R.string.age_35_44), OVER_45(R.string.age_45_plus)
}

enum class Occupation(@StringRes val label: Int) {
    STUDENT(R.string.occupation_student), EMPLOYEE(R.string.occupation_employee),
    FREELANCER(R.string.occupation_freelancer), BUSINESS_OWNER(R.string.occupation_business_owner),
    JOB_SEEKER(R.string.occupation_job_seeker), RETIRED(R.string.occupation_retired)
}

/**
 * Monthly income ranges. Bounds are in TND and converted to the chosen currency when shown
 * (see Currency.fromTnd), so "Under 500 TND" becomes "Under 150 EUR" for someone using euros.
 */
enum class IncomeRange(val minTnd: Int?, val maxTnd: Int?) {
    NONE(null, null), UNDER_500(null, 500), FROM_500_TO_1500(500, 1500),
    FROM_1500_TO_3000(1500, 3000), OVER_3000(3000, null)
}

/**
 * Currencies the app can show. perTnd = roughly how many units of this currency make 1 TND.
 * It's only used to scale the app's own thresholds ("small purchase under 20 TND"),
 * never to convert your real amounts: those stay exactly as you typed them.
 */
enum class Currency(val code: String, val perTnd: Double) {
    TND("TND", 1.0), EUR("EUR", 0.29), USD("USD", 0.32), GBP("GBP", 0.25), CAD("CAD", 0.45),
    MAD("MAD", 3.2), DZD("DZD", 43.0), EGP("EGP", 16.0), SAR("SAR", 1.2), AED("AED", 1.2),
    QAR("QAR", 1.17), TRY("TRY", 13.0);

    /** A TND amount turned into a round number in this currency: 20 TND -> 6 EUR, 860 DZD... */
    fun fromTnd(tnd: Double): Double {
        val raw = tnd * perTnd
        val step = when {
            raw >= 1000 -> 100.0
            raw >= 100 -> 10.0
            raw >= 10 -> 5.0
            else -> 1.0
        }
        return (Math.round(raw / step) * step).coerceAtLeast(1.0)
    }
}

/** Where income comes from. Only used for income entries. */
enum class IncomeSource(@StringRes val label: Int) {
    SALARY(R.string.source_salary), ALLOWANCE(R.string.source_allowance), FREELANCE(R.string.source_freelance),
    SCHOLARSHIP(R.string.source_scholarship), GIFT(R.string.source_gift), SALE(R.string.source_sale),
    REFUND(R.string.source_refund), OTHER(R.string.source_other)
}

enum class Living(@StringRes val label: Int) {
    WITH_PARENTS(R.string.living_parents), ALONE(R.string.living_alone), ROOMMATES(R.string.living_roommates),
    PARTNER(R.string.living_partner), FAMILY(R.string.living_family)
}

enum class Transport(@StringRes val label: Int) {
    PUBLIC(R.string.transport_public), CAR(R.string.transport_car),
    RIDE_APPS(R.string.transport_ride_apps), ACTIVE(R.string.transport_active)
}

enum class ThemeMode(@StringRes val label: Int) {
    SYSTEM(R.string.theme_system), LIGHT(R.string.theme_light), DARK(R.string.theme_dark)
}

/**
 * The language names are NOT translated on purpose: someone who reads only Arabic must still
 * find "العربية" in the list, even if the app is in French right now.
 * tag = the language code Android understands ("fr-TN" = French as used in Tunisia).
 */
enum class AppLanguage(val label: String, val tag: String) {
    ENGLISH("English", "en"), FRENCH("Français", "fr-TN"), ARABIC("العربية", "ar-TN")
}

enum class ExpenseCategory(@StringRes val label: Int) {
    HOUSING(R.string.cat_housing), GROCERIES(R.string.cat_groceries), DINING(R.string.cat_dining),
    COFFEE(R.string.cat_coffee), TRANSPORT(R.string.cat_transport), FUEL(R.string.cat_fuel),
    PHONE_INTERNET(R.string.cat_phone_internet), UTILITIES(R.string.cat_utilities),
    EDUCATION(R.string.cat_education), HEALTH(R.string.cat_health), FITNESS(R.string.cat_fitness),
    SHOPPING(R.string.cat_shopping), BEAUTY(R.string.cat_beauty), ENTERTAINMENT(R.string.cat_entertainment),
    SUBSCRIPTIONS(R.string.cat_subscriptions), TRAVEL(R.string.cat_travel), KIDS(R.string.cat_kids),
    PETS(R.string.cat_pets), GIFTS(R.string.cat_gifts), TECH(R.string.cat_tech), HOBBIES(R.string.cat_hobbies)
}

/** A recurring bill, e.g. internet, rent, a streaming subscription. */
data class Bill(
    val id: String,
    val name: String,
    val amount: Double,
    val dueDay: Int, // day of the month, 1..31
    val category: ExpenseCategory? = null, // what paying it counts as in your stats (Housing, Phone...)
)

/** Everything we remember about the user. Default values = a brand-new user. */
data class UserSettings(
    val onboarded: Boolean = false,
    val name: String = "",
    val gender: Gender? = null,
    val ageRange: AgeRange? = null,
    val occupation: Occupation? = null,
    val income: IncomeRange? = null,
    val living: Living? = null,
    val transport: Transport? = null,
    val categories: Set<ExpenseCategory> = emptySet(),
    val bills: List<Bill> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val notifications: Boolean = false,
    val lastVibeSeen: Long = 0L, // when the user last opened the vibe check
    val photoVersion: Long = 0L, // 0 = no profile photo; changes each time a new photo is saved

    // ---- The money plan (synced with the profile) ----
    val currency: Currency = Currency.TND,
    val monthlyBudget: Double? = null,                            // null = not set yet
    val categoryLimits: Map<ExpenseCategory, Double> = emptyMap(), // optional caps per category
    val payday: Int? = null,                                      // day of the month the money arrives
    val expectedIncome: Double? = null,                           // usual amount on payday

    // ---- Phone-only preferences (not synced) ----
    val reminderDays: Int = 1,        // bill reminders: how many days before the due date
    val reduceMotion: Boolean = false, // calmer app: no drifting background, no staggered entrances
    val devMode: Boolean = false,      // shows demo data tools; unlocked by tapping the version 7 times
)

/**
 * Personalization: guesses which expenses matter to this person from their profile.
 * A student living with parents and a parent with a car have very different budgets.
 */
fun suggestedCategories(
    occupation: Occupation?,
    living: Living?,
    transport: Transport?
): Set<ExpenseCategory> {
    val result = mutableSetOf(
        ExpenseCategory.GROCERIES, ExpenseCategory.PHONE_INTERNET,
        ExpenseCategory.DINING, ExpenseCategory.SHOPPING, ExpenseCategory.ENTERTAINMENT
    )
    when (occupation) {
        Occupation.STUDENT -> result += listOf(ExpenseCategory.EDUCATION, ExpenseCategory.COFFEE, ExpenseCategory.SUBSCRIPTIONS)
        Occupation.EMPLOYEE, Occupation.BUSINESS_OWNER -> result += listOf(ExpenseCategory.COFFEE, ExpenseCategory.FITNESS)
        Occupation.FREELANCER -> result += listOf(ExpenseCategory.TECH, ExpenseCategory.COFFEE, ExpenseCategory.SUBSCRIPTIONS)
        Occupation.RETIRED -> result += ExpenseCategory.HEALTH
        Occupation.JOB_SEEKER, null -> {}
    }
    if (living != null && living != Living.WITH_PARENTS) {
        result += listOf(ExpenseCategory.HOUSING, ExpenseCategory.UTILITIES)
    }
    if (living == Living.FAMILY) result += listOf(ExpenseCategory.KIDS, ExpenseCategory.HEALTH)
    when (transport) {
        Transport.CAR -> result += listOf(ExpenseCategory.FUEL, ExpenseCategory.TRANSPORT)
        Transport.PUBLIC, Transport.RIDE_APPS -> result += ExpenseCategory.TRANSPORT
        Transport.ACTIVE, null -> {}
    }
    return result
}
