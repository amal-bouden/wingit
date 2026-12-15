package com.example.gestionbudget.ui.onboarding

import androidx.compose.ui.res.stringResource
import com.example.gestionbudget.R
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowRight
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import com.example.gestionbudget.data.AgeRange
import com.example.gestionbudget.data.ExpenseCategory
import com.example.gestionbudget.data.Gender
import com.example.gestionbudget.data.IncomeRange
import com.example.gestionbudget.data.Currency
import com.example.gestionbudget.data.label
import com.example.gestionbudget.ui.text
import com.example.gestionbudget.ui.components.LocalCurrency
import com.example.gestionbudget.ui.components.MoneyField
import com.example.gestionbudget.ui.components.appFieldColors
import com.example.gestionbudget.ui.components.toAmountOrNull
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.input.KeyboardType
import com.example.gestionbudget.data.Living
import com.example.gestionbudget.data.Occupation
import com.example.gestionbudget.data.Transport
import com.example.gestionbudget.data.UserSettings
import com.example.gestionbudget.data.suggestedCategories
import com.example.gestionbudget.ui.components.GlassIconButton
import com.example.gestionbudget.ui.components.PrimaryButton
import com.example.gestionbudget.ui.components.SectionLabel
import com.example.gestionbudget.ui.components.SelectChip
import com.example.gestionbudget.ui.components.icon
import com.example.gestionbudget.ui.theme.AppTheme

private const val TOTAL_STEPS = 4

/**
 * First-launch questions, one step at a time. Also reused to edit the profile from Settings
 * (then it starts pre-filled with the current answers).
 */
@Composable
fun OnboardingScreen(
    initial: UserSettings,
    isEditing: Boolean,
    onFinish: (UserSettings) -> Unit,
    onClose: (() -> Unit)? = null,
) {
    // rememberSaveable keeps the answers even if the phone rotates mid-way.
    var step by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var occupation by rememberSaveable { mutableStateOf(initial.occupation) }
    var income by rememberSaveable { mutableStateOf(initial.income) }
    var living by rememberSaveable { mutableStateOf(initial.living) }
    var transport by rememberSaveable { mutableStateOf(initial.transport) }
    var categories by remember { mutableStateOf(initial.categories) }
    // The money step. Typed as text; empty = "not now".
    var currency by rememberSaveable { mutableStateOf(initial.currency) }
    var budgetText by rememberSaveable { mutableStateOf(initial.monthlyBudget?.let { plainNumber(it) } ?: "") }
    var paydayText by rememberSaveable { mutableStateOf(initial.payday?.toString() ?: "") }
    val payday = paydayText.toIntOrNull()
    val paydayOk = paydayText.isEmpty() || (payday != null && payday in 1..31)

    // Gender and age were removed: they don't change how a budget works, and asking felt intrusive.
    // (Old answers are kept in the profile, just not asked anymore.)
    val canContinue = when (step) {
        0 -> name.isNotBlank()
        1 -> occupation != null && living != null && transport != null
        2 -> income != null && paydayOk
        else -> categories.isNotEmpty()
    }
    val isLastStep = step == TOTAL_STEPS - 1

    fun goNext() {
        if (isLastStep) {
            onFinish(
                initial.copy(
                    name = name, occupation = occupation,
                    income = income, living = living, transport = transport, categories = categories,
                    currency = currency, monthlyBudget = budgetText.toAmountOrNull(), payday = payday,
                )
            )
            return
        }
        // Before showing the expenses step, pre-select suggestions based on the answers.
        if (step == 2 && categories.isEmpty()) {
            categories = suggestedCategories(occupation, living, transport)
        }
        step++
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding() // moves the content up when the keyboard opens
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        StepIndicator(current = step, total = TOTAL_STEPS, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(28.dp))

        // AnimatedContent animates between "states": here, each step slides in from the side.
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val forward = targetState > initialState
                (slideInHorizontally(tween(420)) { width -> if (forward) width else -width } + fadeIn(tween(420)))
                    .togetherWith(
                        slideOutHorizontally(tween(420)) { width -> if (forward) -width / 3 else width / 3 } +
                            fadeOut(tween(250))
                    )
            },
            modifier = Modifier.weight(1f),
            label = "onboardingStep"
        ) { currentStep ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                when (currentStep) {
                    0 -> NameStep(name, isEditing) { name = it }
                    1 -> {
                        StepTitle(stringResource(R.string.ob_situation), stringResource(R.string.ob_situation_sub))
                        Question(stringResource(R.string.ob_occupation))
                        Choices(Occupation.entries, occupation, { stringResource(it.label) }) { occupation = it }
                        Question(stringResource(R.string.ob_i_live))
                        Choices(Living.entries, living, { stringResource(it.label) }) { living = it }
                        Question(stringResource(R.string.ob_get_around))
                        Choices(Transport.entries, transport, { stringResource(it.label) }) { transport = it }
                    }
                    2 -> {
                        StepTitle(stringResource(R.string.ob_money), stringResource(R.string.ob_money_sub))
                        Question(stringResource(R.string.currency_setting))
                        Choices(Currency.entries, currency, { it.code }) { currency = it }
                        Question(stringResource(R.string.ob_income_plain))
                        // The ranges are written in the currency just picked: "Under 150 EUR".
                        CompositionLocalProvider(LocalCurrency provides currency) {
                            Choices(IncomeRange.entries, income, { it.text() }) { income = it }
                        }
                        Question(stringResource(R.string.ob_optional))
                        CompositionLocalProvider(LocalCurrency provides currency) {
                            MoneyField(budgetText, { budgetText = it }, stringResource(R.string.monthly_budget), supporting = stringResource(R.string.monthly_budget_help))
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = paydayText,
                            onValueChange = { if (it.length <= 2) paydayText = it.filter(Char::isDigit) },
                            label = { Text(stringResource(R.string.payday_field)) },
                            supportingText = { Text(stringResource(if (paydayOk) R.string.payday_help else R.string.day_range_error)) },
                            isError = !paydayOk,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(16.dp),
                            colors = appFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    else -> {
                        StepTitle(stringResource(R.string.ob_spend_on), stringResource(R.string.ob_spend_on_sub))
                        CategoryPicker(categories) { category ->
                            categories = if (category in categories) categories - category else categories + category
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (step > 0) {
                GlassIconButton(Lucide.ChevronLeft, stringResource(R.string.back), onClick = { step-- })
                Spacer(Modifier.width(12.dp))
            } else if (onClose != null) {
                GlassIconButton(Lucide.ChevronLeft, stringResource(R.string.close), onClick = onClose)
                Spacer(Modifier.width(12.dp))
            }
            PrimaryButton(
                text = when {
                    !isLastStep -> stringResource(R.string.ob_continue)
                    isEditing -> stringResource(R.string.ob_save_changes)
                    else -> stringResource(R.string.ob_start)
                },
                onClick = { goNext() },
                enabled = canContinue,
                trailingIcon = if (isLastStep) Lucide.Check else Lucide.ArrowRight,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** Segmented progress: one bar per step, filled ones are violet. */
@Composable
private fun StepIndicator(current: Int, total: Int, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { index ->
            val color by animateColorAsState(
                if (index <= current) colors.lavender else colors.track, tween(400), label = "stepColor"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun NameStep(name: String, isEditing: Boolean, onNameChange: (String) -> Unit) {
    val colors = AppTheme.colors
    StepTitle(
        stringResource(if (isEditing) R.string.ob_edit_profile else R.string.ob_make_it_yours),
        stringResource(R.string.ob_name_sub)
    )
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
        value = name,
        onValueChange = onNameChange,
        placeholder = { Text(stringResource(R.string.ob_first_name)) },
        singleLine = true,
        textStyle = MaterialTheme.typography.titleMedium,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.lavender,
            unfocusedBorderColor = colors.glassStrokeBottom.copy(alpha = 0.4f),
            focusedContainerColor = colors.glassFillTop,
            unfocusedContainerColor = colors.glassFillBottom,
            cursorColor = colors.lavender,
            focusedTextColor = colors.text,
            unfocusedTextColor = colors.text,
            focusedPlaceholderColor = colors.textMuted,
            unfocusedPlaceholderColor = colors.textMuted,
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun StepTitle(title: String, subtitle: String) {
    Text(title, style = MaterialTheme.typography.headlineMedium, color = AppTheme.colors.text)
    Spacer(Modifier.height(8.dp))
    Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = AppTheme.colors.textMuted)
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun Question(text: String) {
    Spacer(Modifier.height(12.dp))
    SectionLabel(text)
    Spacer(Modifier.height(12.dp))
}

/**
 * A generic single-choice list. <T> means it works with ANY type: Gender, AgeRange, Occupation...
 * We write it once and reuse it for every question.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choices(options: List<T>, selected: T?, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        options.forEach { option ->
            SelectChip(label = label(option), selected = option == selected, onClick = { onSelect(option) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryPicker(selected: Set<ExpenseCategory>, onToggle: (ExpenseCategory) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ExpenseCategory.entries.forEach { category ->
            SelectChip(
                label = stringResource(category.label),
                selected = category in selected,
                onClick = { onToggle(category) },
                icon = category.icon
            )
        }
    }
}

/** "Under 500 TND", "500 – 1,500 TND", "3,000 TND+": bounds converted to the chosen currency. */
@Composable
fun IncomeRange.text(): String {
    val currency = LocalCurrency.current
    val unit = currency.label().text() // read once here: a plain function can't call composables
    fun bound(tnd: Int) = String.format(java.util.Locale.US, "%,.0f", currency.fromTnd(tnd.toDouble())) + " " + unit
    return when {
        this == IncomeRange.NONE -> stringResource(R.string.income_none)
        minTnd == null && maxTnd != null -> stringResource(R.string.income_under, bound(maxTnd))
        maxTnd == null && minTnd != null -> stringResource(R.string.income_over, bound(minTnd))
        minTnd != null && maxTnd != null -> stringResource(
            R.string.income_between,
            String.format(java.util.Locale.US, "%,.0f", currency.fromTnd(minTnd.toDouble())),
            bound(maxTnd)
        )
        else -> ""
    }
}

private fun plainNumber(value: Double): String =
    java.math.BigDecimal(value).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
