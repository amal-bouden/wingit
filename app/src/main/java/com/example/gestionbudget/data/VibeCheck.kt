package com.example.gestionbudget.data

import com.example.gestionbudget.R
import java.util.Calendar
import kotlin.math.roundToInt

/**
 * The "vibe check": a weekly verdict on your MONEY PERSONALITY.
 * Only the idea of a scale is borrowed from music apps; everything here is about spending:
 * a gauge from RESPONSIBLE to IMPULSIVE, plus a spender type (nerdy, foodie, glow-up...)
 * based on WHAT you spend on.
 */
data class VibeCheck(
    val impulseScore: Float,         // 0 = totally responsible, 1 = totally impulsive
    // Every text is a Txt (see Txt.kt): the screen translates it into the current language.
    val verdict: Txt,                // "Certified responsible", "Fully impulsive"...
    val verdictLine: Txt,            // the roast
    val persona: Txt,                // "The Nerd", "The Foodie"...
    val personaLine: Txt,
    val traits: List<Trait>,         // what pushed the needle, shown as bars
    val signature: Signature?,       // the category where you differ the most from people like you
    val extraRoasts: List<Txt>,    // weekend / late-night / tiny-purchases observations
    val comparedTo: Txt,             // "other students"
    val transactionCount: Int,
)

/** One habit that feeds the impulse score. value is 0..1 (1 = very impulsive on this point). */
data class Trait(val label: Txt, val detail: Txt, val value: Float)

/** "You spend 3.2x more on Coffee than other students." */
data class Signature(val category: ExpenseCategory, val yourShare: Float, val typicalShare: Float) {
    val ratio: Float get() = if (typicalShare > 0f) yourShare / typicalShare else 0f
}

/** Needs: things you can't really skip. Everything else counts as a want. */
val NEEDS = setOf(
    ExpenseCategory.HOUSING, ExpenseCategory.GROCERIES, ExpenseCategory.UTILITIES, ExpenseCategory.TRANSPORT,
    ExpenseCategory.FUEL, ExpenseCategory.PHONE_INTERNET, ExpenseCategory.HEALTH, ExpenseCategory.EDUCATION,
    ExpenseCategory.KIDS, ExpenseCategory.PETS,
)

/** Spender types: groups of categories that say something about who you are. */
private enum class SpenderType(val title: Int, val line: Int, val categories: Set<ExpenseCategory>) {
    NERD(R.string.type_nerd, R.string.type_nerd_line,
        setOf(ExpenseCategory.TECH, ExpenseCategory.HOBBIES, ExpenseCategory.EDUCATION, ExpenseCategory.SUBSCRIPTIONS)),
    FOODIE(R.string.type_foodie, R.string.type_foodie_line,
        setOf(ExpenseCategory.DINING, ExpenseCategory.COFFEE)),
    GLOW_UP(R.string.type_glow_up, R.string.type_glow_up_line,
        setOf(ExpenseCategory.SHOPPING, ExpenseCategory.BEAUTY, ExpenseCategory.FITNESS)),
    SOCIAL(R.string.type_social, R.string.type_social_line,
        setOf(ExpenseCategory.ENTERTAINMENT, ExpenseCategory.TRAVEL, ExpenseCategory.GIFTS)),
    CARETAKER(R.string.type_caretaker, R.string.type_caretaker_line,
        setOf(ExpenseCategory.KIDS, ExpenseCategory.PETS, ExpenseCategory.HEALTH)),
    ADULT(R.string.type_adult, R.string.type_adult_line,
        setOf(ExpenseCategory.HOUSING, ExpenseCategory.GROCERIES, ExpenseCategory.UTILITIES,
            ExpenseCategory.TRANSPORT, ExpenseCategory.FUEL, ExpenseCategory.PHONE_INTERNET)),
}

/**
 * What a "typical" person spends, as shares of their total (they add up to about 1).
 * These are hand-made estimates to start with. Later they could come from real, anonymous
 * data from all users of the app.
 */
private fun typicalMix(occupation: Occupation?, living: Living?): Map<ExpenseCategory, Float> {
    val base = mutableMapOf(
        ExpenseCategory.GROCERIES to 0.22f,
        ExpenseCategory.DINING to 0.10f,
        ExpenseCategory.TRANSPORT to 0.08f,
        ExpenseCategory.PHONE_INTERNET to 0.05f,
        ExpenseCategory.SHOPPING to 0.09f,
        ExpenseCategory.ENTERTAINMENT to 0.06f,
        ExpenseCategory.COFFEE to 0.04f,
        ExpenseCategory.HEALTH to 0.04f,
        ExpenseCategory.SUBSCRIPTIONS to 0.03f,
        ExpenseCategory.UTILITIES to 0.06f,
        ExpenseCategory.HOUSING to 0.16f,
        ExpenseCategory.GIFTS to 0.02f,
        ExpenseCategory.BEAUTY to 0.03f,
        ExpenseCategory.FITNESS to 0.02f,
    )
    if (living == Living.WITH_PARENTS) {
        base[ExpenseCategory.HOUSING] = 0.0f
        base[ExpenseCategory.UTILITIES] = 0.0f
        base[ExpenseCategory.GROCERIES] = 0.10f
    }
    when (occupation) {
        Occupation.STUDENT -> {
            base[ExpenseCategory.EDUCATION] = 0.08f
            base[ExpenseCategory.COFFEE] = 0.07f
            base[ExpenseCategory.DINING] = 0.14f
            base[ExpenseCategory.ENTERTAINMENT] = 0.09f
        }
        Occupation.FREELANCER -> base[ExpenseCategory.TECH] = 0.06f
        Occupation.RETIRED -> base[ExpenseCategory.HEALTH] = 0.12f
        else -> {}
    }
    if (living == Living.FAMILY) base[ExpenseCategory.KIDS] = 0.12f
    val total = base.values.sum()
    return base.mapValues { it.value / total } // normalize so shares add up to exactly 1
}

/**
 * Builds the vibe check from the last 30 days of spending.
 * Returns null if there isn't enough data to judge fairly.
 */
fun computeVibeCheck(all: List<Transaction>, settings: UserSettings, now: Long = System.currentTimeMillis()): VibeCheck? {
    val from = now - 30L * 24 * 60 * 60 * 1000
    val expenses = all.filter { it.isExpense && it.category != null && it.timestamp in from..now }
    // "Small" depends on the currency: 20 TND is about 6 EUR or 860 DZD.
    val currency = settings.currency
    val smallTreat = currency.fromTnd(20.0)
    val tiny = currency.fromTnd(5.0)
    if (expenses.size < 5) return null

    val total = expenses.sumOf { it.amount }
    val yours: Map<ExpenseCategory, Float> = expenses.groupBy { it.category!! }
        .mapValues { (_, txs) -> (txs.sumOf { it.amount } / total).toFloat() }
    val typical = typicalMix(settings.occupation, settings.living)

    val cal = Calendar.getInstance()
    fun hour(t: Transaction) = cal.run { timeInMillis = t.timestamp; get(Calendar.HOUR_OF_DAY) }
    fun isWeekend(t: Transaction) = cal.run {
        timeInMillis = t.timestamp
        get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY || get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
    }

    // ---- The scale: four habits, each turned into a 0..1 number, then averaged with weights ----
    // 1. Wants vs needs: how much goes to things you could skip.
    val wantsShare = expenses.filter { it.category !in NEEDS }.sumOf { it.amount } / total
    // 2. Impulse buys: small purchases on wants, per week. 6+ a week counts as fully impulsive.
    val impulseBuys = expenses.count { it.category !in NEEDS && it.amount < smallTreat }
    val impulsePerWeek = impulseBuys / (30.0 / 7)
    // 3. Late nights: share of purchases made after 10 PM.
    val lateShare = expenses.count { hour(it) >= 22 || hour(it) < 4 }.toDouble() / expenses.size
    // 4. Weekend splurges: 2 days out of 7 is 29%, so anything well above that is a pattern.
    val weekendShare = expenses.filter { isWeekend(it) }.sumOf { it.amount } / total

    val traits = listOf(
        Trait(txt(R.string.trait_wants), txt(R.string.trait_wants_detail, (wantsShare * 100).toInt()),
            ((wantsShare - 0.2) / 0.5).toFloat().coerceIn(0f, 1f)),
        Trait(txt(R.string.trait_impulse), txt(R.string.trait_impulse_detail, impulseBuys, impulsePerWeek.roundToInt(), currency.moneyRound(smallTreat)),
            (impulsePerWeek / 6).toFloat().coerceIn(0f, 1f)),
        Trait(txt(R.string.trait_late), txt(R.string.trait_late_detail, (lateShare * 100).toInt()),
            (lateShare / 0.3).toFloat().coerceIn(0f, 1f)),
        Trait(txt(R.string.trait_weekend), txt(R.string.trait_weekend_detail, (weekendShare * 100).toInt()),
            ((weekendShare - 0.29) / 0.35).toFloat().coerceIn(0f, 1f)),
    )
    val weights = listOf(0.4f, 0.3f, 0.15f, 0.15f)
    val score = traits.zip(weights).sumOf { (t, w) -> (t.value * w).toDouble() }.toFloat().coerceIn(0f, 1f)

    val (verdict, verdictLine) = when {
        score < 0.25f -> txt(R.string.verdict_responsible) to txt(R.string.verdict_responsible_line)
        score < 0.45f -> txt(R.string.verdict_control) to txt(R.string.verdict_control_line)
        score < 0.65f -> txt(R.string.verdict_treat) to txt(R.string.verdict_treat_line)
        else -> txt(R.string.verdict_impulsive) to txt(R.string.verdict_impulsive_line)
    }

    // Signature: the category you over-spend on the most compared to typical (minimum 3% of your total).
    val signature = yours.filter { it.value >= 0.03f }
        .map { (category, share) -> Signature(category, share, typical[category] ?: 0.01f) }
        .maxByOrNull { it.ratio }

    // Spender type: the group where you spend the most compared to what's typical for people like you.
    // Must be at least 12% of your money, so one gadget doesn't make you "The Nerd".
    val type = SpenderType.entries
        .map { type ->
            val yourShare = type.categories.sumOf { (yours[it] ?: 0f).toDouble() }
            val typicalShare = type.categories.sumOf { (typical[it] ?: 0f).toDouble() }.coerceAtLeast(0.02)
            Triple(type, yourShare, yourShare / typicalShare)
        }
        .filter { it.second >= 0.12 }
        .maxByOrNull { it.third }?.first ?: SpenderType.ADULT
    val persona = txt(type.title)
    val personaLine = txt(type.line)

    val roasts = mutableListOf<Txt>()
    if (weekendShare > 0.45) roasts += txt(R.string.roast_weekend, (weekendShare * 100).toInt())
    val lateNight = expenses.count { hour(it) >= 22 }
    if (lateNight >= 3) roasts += txt(R.string.roast_night_owl, lateNight)
    val small = expenses.count { it.amount < tiny }
    if (small >= 8) roasts += txt(R.string.roast_tiny, small, currency.moneyRound(tiny), currency.moneyRound(expenses.filter { it.amount < tiny }.sumOf { it.amount }))
    if (roasts.isEmpty()) roasts += txt(R.string.roast_none)

    return VibeCheck(
        impulseScore = score,
        verdict = verdict,
        verdictLine = verdictLine,
        persona = persona,
        personaLine = personaLine,
        traits = traits,
        signature = signature,
        extraRoasts = roasts,
        comparedTo = txt(when (settings.occupation) {
            Occupation.STUDENT -> R.string.compared_students
            Occupation.EMPLOYEE -> R.string.compared_employees
            Occupation.FREELANCER -> R.string.compared_freelancers
            Occupation.BUSINESS_OWNER -> R.string.compared_business
            Occupation.JOB_SEEKER -> R.string.compared_job_seekers
            Occupation.RETIRED -> R.string.compared_retirees
            null -> R.string.compared_people
        }),
        transactionCount = expenses.size,
    )
}
