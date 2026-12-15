package com.example.gestionbudget.data

import com.example.gestionbudget.R
import java.util.Calendar
import java.util.UUID
import kotlin.random.Random

/**
 * Two ready-made demo people, so the app can be shown (and tested) with realistic data:
 *  - Amal: a nerdy student. Headsets, gadgets, figures, LEGO, games.
 *  - Wiem: a balanced worker. Rent and bills first, then skincare, perfume and clothes.
 *
 * Transaction notes ("Gaming headset"...) stay in English on purpose: they are the person's own
 * data, like a note you typed yourself, so they are not translated.
 *
 * Pure Kotlin: it only builds data. The ViewModel decides where to save it.
 */
enum class DemoPersona(
    val displayName: String,
    val role: Int,    // R.string id: "The nerd"
    val tagline: Int, // R.string id: "The nerd: headsets, figures, games"
    val email: String,
    val password: String, // demo-only password; real users choose their own
    val profile: UserSettings,
    val bills: List<Bill>,
    val goals: List<Goal>,
) {
    AMAL(
        displayName = "Amal",
        role = R.string.persona_amal_role,
        tagline = R.string.persona_amal_tagline,
        email = "amal.demo@example.com",
        password = "GestionBudget-demo-1",
        profile = UserSettings(
            name = "Amal",
            ageRange = AgeRange.FROM_18_TO_24,
            occupation = Occupation.STUDENT,
            income = IncomeRange.FROM_500_TO_1500,
            living = Living.WITH_PARENTS,
            transport = Transport.PUBLIC,
            categories = setOf(
                ExpenseCategory.TECH, ExpenseCategory.HOBBIES, ExpenseCategory.ENTERTAINMENT,
                ExpenseCategory.SUBSCRIPTIONS, ExpenseCategory.COFFEE, ExpenseCategory.DINING,
                ExpenseCategory.GROCERIES, ExpenseCategory.TRANSPORT,
            ),
            monthlyBudget = 800.0,
            categoryLimits = mapOf(ExpenseCategory.TECH to 250.0, ExpenseCategory.HOBBIES to 150.0, ExpenseCategory.DINING to 120.0),
            payday = 1,
            expectedIncome = 900.0,
        ),
        bills = listOf(
            Bill(AMAL_GAMEPASS, "Game Pass", 30.0, 3, ExpenseCategory.SUBSCRIPTIONS),
            Bill(AMAL_ANIME, "Crunchyroll", 15.0, 3, ExpenseCategory.SUBSCRIPTIONS),
            Bill(AMAL_PHONE, "Phone plan", 25.0, 12, ExpenseCategory.PHONE_INTERNET),
        ),
        goals = listOf(
            Goal(AMAL_DECK, "Steam Deck", 1600.0, deadline = null, monthlyAuto = 100.0, createdAt = 0L),
        ),
    ),
    WIEM(
        displayName = "Wiem",
        role = R.string.persona_wiem_role,
        tagline = R.string.persona_wiem_tagline,
        email = "wiem.demo@example.com",
        password = "GestionBudget-demo-2",
        profile = UserSettings(
            name = "Wiem",
            ageRange = AgeRange.FROM_25_TO_34,
            occupation = Occupation.EMPLOYEE,
            income = IncomeRange.FROM_1500_TO_3000,
            living = Living.ALONE,
            transport = Transport.PUBLIC,
            categories = setOf(
                ExpenseCategory.HOUSING, ExpenseCategory.GROCERIES, ExpenseCategory.UTILITIES,
                ExpenseCategory.TRANSPORT, ExpenseCategory.BEAUTY, ExpenseCategory.SHOPPING,
                ExpenseCategory.DINING, ExpenseCategory.COFFEE, ExpenseCategory.FITNESS,
                ExpenseCategory.HEALTH, ExpenseCategory.PHONE_INTERNET,
            ),
            monthlyBudget = 2600.0, // her whole salary: bills, savings and life all come out of it
            categoryLimits = mapOf(ExpenseCategory.BEAUTY to 250.0, ExpenseCategory.SHOPPING to 300.0, ExpenseCategory.DINING to 150.0),
            payday = 1,
            expectedIncome = 2600.0,
        ),
        bills = listOf(
            Bill(WIEM_RENT, "Rent", 750.0, 2, ExpenseCategory.HOUSING),
            Bill(WIEM_GYM, "Gym membership", 80.0, 5, ExpenseCategory.FITNESS),
            Bill(WIEM_INTERNET, "Home internet", 60.0, 10, ExpenseCategory.PHONE_INTERNET),
        ),
        goals = listOf(
            Goal(WIEM_CUSHION, "Emergency fund", 6000.0, deadline = null, monthlyAuto = 300.0, createdAt = 0L),
            Goal(WIEM_TRIP, "Summer in Djerba", 1800.0, deadline = null, monthlyAuto = 0.0, createdAt = 0L),
        ),
    );

    /** The goals with real dates: created when the story starts; the trip is due in about 5 months. */
    fun goalsAt(now: Long): List<Goal> = goals.map { g ->
        g.copy(
            createdAt = now - 74 * DAY,
            deadline = if (g.id == WIEM_TRIP) now + 160 * DAY else g.deadline,
        )
    }

    /** About 75 days of history, ending today. Same seed = same data every time. */
    fun generateTransactions(now: Long = System.currentTimeMillis()): List<Transaction> =
        when (this) {
            AMAL -> amal(now)
            WIEM -> wiem(now)
        }
}

private class Builder(now: Long, seed: Int) {
    val random = Random(seed)
    val out = mutableListOf<Transaction>()
    private val base = Calendar.getInstance().apply { timeInMillis = now }

    /** Calls [block] once per day, from 74 days ago up to today. */
    fun eachDay(block: Builder.(day: Calendar) -> Unit) {
        for (daysAgo in 74 downTo 0) {
            val day = (base.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            block(day)
        }
    }

    fun chance(p: Double) = random.nextDouble() < p
    fun between(min: Double, max: Double) = Math.round((min + random.nextDouble() * (max - min)) * 2) / 2.0

    fun add(
        day: Calendar, amount: Double, category: ExpenseCategory?, note: String, hour: Int,
        income: Boolean = false, source: IncomeSource? = null,
    ) {
        val time = at(day, hour) ?: return
        out += Transaction(UUID.randomUUID().toString(), amount, income, category, note, time, source = source)
    }

    /** A bill payment, with the same id the "Mark as paid" button would give it. */
    fun payBill(day: Calendar, bill: String, amount: Double, category: ExpenseCategory, note: String, hour: Int) {
        val time = at(day, hour) ?: return
        out += Transaction(billPaymentId(bill, time), amount, false, category, note, time, billId = bill)
    }

    /** Money put into a goal (or taken back out with [withdraw]). */
    fun save(day: Calendar, goal: String, amount: Double, note: String, hour: Int, auto: Boolean = false, withdraw: Boolean = false) {
        val time = at(day, hour) ?: return
        val id = if (auto) autoDepositId(goal, time) else UUID.randomUUID().toString()
        out += Transaction(id, amount, withdraw, null, note, time, goalId = goal)
    }

    private fun at(day: Calendar, hour: Int): Long? {
        val c = (day.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, random.nextInt(60))
        }
        return c.timeInMillis.takeIf { it <= base.timeInMillis } // nothing in the future
    }

    fun <T> pick(list: List<T>) = list[random.nextInt(list.size)]
}

private const val DAY = 24L * 60 * 60 * 1000

// Fixed ids, so the demo bills and goals are the same rows on every phone.
private const val AMAL_GAMEPASS = "demo-amal-gamepass"
private const val AMAL_ANIME = "demo-amal-anime"
private const val AMAL_PHONE = "demo-amal-phone"
private const val AMAL_DECK = "demo-amal-deck"
private const val WIEM_RENT = "demo-wiem-rent"
private const val WIEM_GYM = "demo-wiem-gym"
private const val WIEM_INTERNET = "demo-wiem-internet"
private const val WIEM_CUSHION = "demo-wiem-cushion"
private const val WIEM_TRIP = "demo-wiem-trip"

private fun Calendar.isWeekend() = get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY || get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
private val Calendar.dom get() = get(Calendar.DAY_OF_MONTH)

private fun amal(now: Long): List<Transaction> = Builder(now, seed = 7).apply {
    val tech = listOf(
        "Wireless headset" to (240.0 to 320.0), "Gaming headset" to (380.0 to 460.0),
        "Mechanical keyboard" to (190.0 to 260.0), "Gaming mouse" to (90.0 to 140.0),
        "USB-C hub" to (55.0 to 80.0), "Controller" to (160.0 to 200.0),
        "Earbuds" to (120.0 to 180.0), "RGB light strip" to (35.0 to 60.0),
    )
    val hobbies = listOf(
        "Anime figure" to (80.0 to 140.0), "LEGO set" to (120.0 to 220.0), "Manga volume" to (18.0 to 26.0),
        "Trading cards" to (20.0 to 45.0), "Plushie" to (35.0 to 60.0), "Model kit" to (60.0 to 95.0),
        "Board game" to (90.0 to 130.0), "Claw machine" to (5.0 to 15.0), "Keychain collectible" to (12.0 to 20.0),
    )
    eachDay { day ->
        if (day.dom == 1) {
            add(day, 900.0, null, "Part-time job", 10, income = true, source = IncomeSource.SALARY)
            save(day, AMAL_DECK, 100.0, "Steam Deck", 10, auto = true)
        }
        if (day.dom == 3) {
            payBill(day, AMAL_GAMEPASS, 30.0, ExpenseCategory.SUBSCRIPTIONS, "Game Pass", 9)
            payBill(day, AMAL_ANIME, 15.0, ExpenseCategory.SUBSCRIPTIONS, "Crunchyroll", 9)
        }
        if (day.dom == 12) payBill(day, AMAL_PHONE, 25.0, ExpenseCategory.PHONE_INTERNET, "Phone plan", 11)
        if (day.dom == 20 && chance(0.6)) add(day, 50.0, null, "From grandma", 16, income = true, source = IncomeSource.GIFT)
        if (day.dom == 21) save(day, AMAL_DECK, 60.0, "Steam Deck", 21)
        if (!day.isWeekend() && chance(0.65)) add(day, between(3.5, 7.0), ExpenseCategory.COFFEE, "Iced latte", 9 + random.nextInt(4))
        if (!day.isWeekend() && chance(0.7)) add(day, between(1.0, 3.0), ExpenseCategory.TRANSPORT, "Metro", 8)
        if (chance(if (day.isWeekend()) 0.6 else 0.25)) add(day, between(14.0, 38.0), ExpenseCategory.DINING, pick(listOf("Burger", "Sushi", "Ramen", "Pizza night")), 13 + random.nextInt(8))
        if (chance(0.12)) {
            val (name, range) = pick(tech)
            // Nerd fact: big tech buys happen online, late at night.
            add(day, between(range.first, range.second), ExpenseCategory.TECH, name, 22 + random.nextInt(2))
        }
        if (chance(if (day.isWeekend()) 0.45 else 0.2)) {
            val (name, range) = pick(hobbies)
            add(day, between(range.first, range.second), ExpenseCategory.HOBBIES, name, 15 + random.nextInt(8))
        }
        if (day.isWeekend() && chance(0.35)) add(day, between(15.0, 30.0), ExpenseCategory.ENTERTAINMENT, pick(listOf("Cinema", "Arcade", "Escape room")), 18)
        if (chance(0.1)) add(day, between(15.0, 45.0), ExpenseCategory.GROCERIES, "Snacks run", 19)
        // Signature move of the week: a new headset, bought at 23:00 two days ago.
        if (day.timeInMillis in (now - 2 * DAY) until (now - DAY)) add(day, 429.0, ExpenseCategory.TECH, "Gaming headset (limited edition)", 23)
    }
}.out

private fun wiem(now: Long): List<Transaction> = Builder(now, seed = 11).apply {
    val skincare = listOf(
        "Vitamin C serum" to (70.0 to 95.0), "Moisturizer" to (45.0 to 70.0), "Sunscreen SPF50" to (45.0 to 60.0),
        "Cleanser" to (30.0 to 45.0), "Hair mask" to (35.0 to 55.0), "Lip balm set" to (15.0 to 25.0),
    )
    val clothes = listOf(
        "Linen shirt" to (75.0 to 110.0), "Jeans" to (110.0 to 160.0), "Midi dress" to (140.0 to 200.0),
        "Sneakers" to (190.0 to 260.0), "Silk scarf" to (40.0 to 65.0), "Blazer" to (180.0 to 240.0),
    )
    eachDay { day ->
        // Balanced means this week is calm: the big style buys happened earlier in the month.
        val thisWeek = day.timeInMillis >= now - 7 * DAY
        if (day.dom == 1) {
            add(day, 2600.0, null, "Salary", 9, income = true, source = IncomeSource.SALARY)
            save(day, WIEM_CUSHION, 300.0, "Emergency fund", 9, auto = true)
        }
        if (day.dom == 2) payBill(day, WIEM_RENT, 750.0, ExpenseCategory.HOUSING, "Rent", 10)
        if (day.dom == 5) payBill(day, WIEM_GYM, 80.0, ExpenseCategory.FITNESS, "Gym membership", 18)
        if (day.dom == 10) payBill(day, WIEM_INTERNET, 60.0, ExpenseCategory.PHONE_INTERNET, "Home internet", 12)
        if (day.dom == 16) save(day, WIEM_TRIP, 150.0, "Summer in Djerba", 20)
        if (day.dom == 15) add(day, between(70.0, 110.0), ExpenseCategory.UTILITIES, "Electricity & water", 12)
        if (!day.isWeekend() && chance(0.85)) add(day, between(2.0, 6.0), ExpenseCategory.TRANSPORT, "Bus / metro", 8)
        if (day.get(Calendar.DAY_OF_WEEK) in listOf(Calendar.TUESDAY, Calendar.SATURDAY)) add(day, between(30.0, 70.0), ExpenseCategory.GROCERIES, "Groceries", 18)
        if (chance(0.28)) add(day, between(3.0, 6.0), ExpenseCategory.COFFEE, "Cappuccino", 10)
        if (day.isWeekend() && chance(0.3)) add(day, between(25.0, 50.0), ExpenseCategory.DINING, pick(listOf("Brunch", "Dinner with friends", "Lunch out")), 13 + random.nextInt(7))
        if (!thisWeek && chance(0.12)) {
            val (name, range) = pick(skincare)
            add(day, between(range.first, range.second), ExpenseCategory.BEAUTY, name, 17 + random.nextInt(3))
        }
        if (!thisWeek && chance(0.03)) add(day, between(220.0, 320.0), ExpenseCategory.BEAUTY, pick(listOf("Perfume 50ml", "Eau de parfum")), 17)
        if (!thisWeek && chance(if (day.isWeekend()) 0.22 else 0.06)) {
            val (name, range) = pick(clothes)
            add(day, between(range.first, range.second), ExpenseCategory.SHOPPING, name, 16 + random.nextInt(4))
        }
        if (chance(0.04)) add(day, between(15.0, 40.0), ExpenseCategory.HEALTH, "Pharmacy", 19)
        if (day.timeInMillis in (now - 3 * DAY) until (now - 2 * DAY)) add(day, 62.0, ExpenseCategory.BEAUTY, "Sunscreen SPF50", 18)
    }
}.out
