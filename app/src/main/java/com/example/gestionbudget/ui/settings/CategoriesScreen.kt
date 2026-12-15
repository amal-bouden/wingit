package com.example.gestionbudget.ui.settings

import androidx.compose.ui.res.stringResource
import com.example.gestionbudget.R
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gestionbudget.data.ExpenseCategory
import com.example.gestionbudget.ui.components.ScreenHeader
import com.example.gestionbudget.ui.onboarding.CategoryPicker
import com.example.gestionbudget.ui.theme.AppTheme

@Composable
fun CategoriesScreen(
    selected: Set<ExpenseCategory>,
    onToggle: (ExpenseCategory) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 40.dp)
    ) {
        ScreenHeader(kicker = stringResource(R.string.section_spending), title = stringResource(R.string.your_expenses), onBack = onBack)
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.categories_intro),
            style = MaterialTheme.typography.bodyLarge,
            color = AppTheme.colors.textMuted
        )
        Spacer(Modifier.height(20.dp))
        // Reusing the exact same picker as onboarding: write once, use everywhere.
        CategoryPicker(selected = selected, onToggle = onToggle)
    }
}
