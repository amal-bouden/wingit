package com.example.gestionbudget.ui.components

import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.icons.lucide.Baby
import com.composables.icons.lucide.Coffee
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.Film
import com.composables.icons.lucide.Fuel
import com.composables.icons.lucide.Gift
import com.composables.icons.lucide.GraduationCap
import com.composables.icons.lucide.HeartPulse
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Gamepad2
import com.composables.icons.lucide.Laptop
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.PawPrint
import com.composables.icons.lucide.Plane
import com.composables.icons.lucide.Repeat
import com.composables.icons.lucide.ShoppingBag
import com.composables.icons.lucide.ShoppingCart
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.TrainFront
import com.composables.icons.lucide.UtensilsCrossed
import com.composables.icons.lucide.Wifi
import com.composables.icons.lucide.Zap
import com.example.gestionbudget.data.ExpenseCategory

/**
 * The data layer doesn't know about icons (that's a UI concern), so the mapping lives here.
 * An "extension property": every ExpenseCategory now has a .icon, defined outside the enum.
 */
val ExpenseCategory.icon: ImageVector
    get() = when (this) {
        ExpenseCategory.HOUSING -> Lucide.House
        ExpenseCategory.GROCERIES -> Lucide.ShoppingCart
        ExpenseCategory.DINING -> Lucide.UtensilsCrossed
        ExpenseCategory.COFFEE -> Lucide.Coffee
        ExpenseCategory.TRANSPORT -> Lucide.TrainFront
        ExpenseCategory.FUEL -> Lucide.Fuel
        ExpenseCategory.PHONE_INTERNET -> Lucide.Wifi
        ExpenseCategory.UTILITIES -> Lucide.Zap
        ExpenseCategory.EDUCATION -> Lucide.GraduationCap
        ExpenseCategory.HEALTH -> Lucide.HeartPulse
        ExpenseCategory.FITNESS -> Lucide.Dumbbell
        ExpenseCategory.SHOPPING -> Lucide.ShoppingBag
        ExpenseCategory.BEAUTY -> Lucide.Sparkles
        ExpenseCategory.ENTERTAINMENT -> Lucide.Film
        ExpenseCategory.SUBSCRIPTIONS -> Lucide.Repeat
        ExpenseCategory.TRAVEL -> Lucide.Plane
        ExpenseCategory.KIDS -> Lucide.Baby
        ExpenseCategory.PETS -> Lucide.PawPrint
        ExpenseCategory.GIFTS -> Lucide.Gift
        ExpenseCategory.TECH -> Lucide.Laptop
        ExpenseCategory.HOBBIES -> Lucide.Gamepad2
    }
