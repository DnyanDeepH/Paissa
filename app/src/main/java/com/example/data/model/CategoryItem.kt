package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Work
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CatBills
import com.example.ui.theme.CatEducation
import com.example.ui.theme.CatEntertainment
import com.example.ui.theme.CatFood
import com.example.ui.theme.CatGroceries
import com.example.ui.theme.CatHealth
import com.example.ui.theme.CatInvest
import com.example.ui.theme.CatOther
import com.example.ui.theme.CatSalary
import com.example.ui.theme.CatShopping
import com.example.ui.theme.CatTransport
import java.util.Locale

@Immutable
data class CustomCategoryStyle(
    val emoji: String? = null,
    val colorHex: Long? = null
)

@Immutable
data class CategoryItem(
    val name: String,
    val icon: ImageVector,
    val color: Color,
    val type: TransactionType,
    val emoji: String? = null
)

object DefaultCategories {
    val expenseCategories = listOf(
        CategoryItem("Food & Dining", Icons.Default.Restaurant, CatFood, TransactionType.EXPENSE, emoji = "🍜"),
        CategoryItem("Groceries", Icons.Default.ShoppingCart, CatGroceries, TransactionType.EXPENSE, emoji = "🛒"),
        CategoryItem("Transport", Icons.Default.DirectionsBus, CatTransport, TransactionType.EXPENSE, emoji = "🚕"),
        CategoryItem("Shopping", Icons.Default.ShoppingBag, CatShopping, TransactionType.EXPENSE, emoji = "🛍️"),
        CategoryItem("Bills & Utilities", Icons.Default.Lightbulb, CatBills, TransactionType.EXPENSE, emoji = "🧾"),
        CategoryItem("Entertainment", Icons.Default.Movie, CatEntertainment, TransactionType.EXPENSE, emoji = "🎬"),
        CategoryItem("Health & Fitness", Icons.Default.FitnessCenter, CatHealth, TransactionType.EXPENSE, emoji = "🧘"),
        CategoryItem("Education", Icons.Default.School, CatEducation, TransactionType.EXPENSE, emoji = "📚"),
        CategoryItem("Travel", Icons.Default.Flight, CatInvest, TransactionType.EXPENSE, emoji = "✈️"),
        CategoryItem("Other Expense", Icons.Default.MoreHoriz, CatOther, TransactionType.EXPENSE, emoji = "📦"),
    )

    val incomeCategories = listOf(
        CategoryItem("Salary", Icons.Default.Paid, CatSalary, TransactionType.INCOME, emoji = "💰"),
        CategoryItem("Freelance", Icons.Default.Work, CatTransport, TransactionType.INCOME, emoji = "💻"),
        CategoryItem("Investments", Icons.Default.AccountBalance, CatInvest, TransactionType.INCOME, emoji = "📈"),
        CategoryItem("Gifts", Icons.Default.CardGiftcard, CatEntertainment, TransactionType.INCOME, emoji = "🎁"),
        CategoryItem("Other Income", Icons.Default.MonetizationOn, CatOther, TransactionType.INCOME, emoji = "💵"),
    )

    private val lentDefault = CategoryItem("Gave to Person", Icons.Default.Person, CatInvest, TransactionType.LENT)
    private val expenseLookup: Map<String, CategoryItem> =
        expenseCategories.associateBy { it.name.lowercase(Locale.ROOT) }
    private val incomeLookup: Map<String, CategoryItem> =
        incomeCategories.associateBy { it.name.lowercase(Locale.ROOT) }
    private val allLookup: Map<String, CategoryItem> = buildMap {
        putAll(expenseLookup)
        putAll(incomeLookup)
    }

    @Volatile
    private var customExpenseStyles: Map<String, CustomCategoryStyle> = emptyMap()
    @Volatile
    private var customIncomeStyles: Map<String, CustomCategoryStyle> = emptyMap()

    fun updateCustomStyles(
        expenseStyles: Map<String, CustomCategoryStyle>,
        incomeStyles: Map<String, CustomCategoryStyle>
    ) {
        customExpenseStyles = expenseStyles.mapKeys { it.key.trim().lowercase(Locale.ROOT) }
        customIncomeStyles = incomeStyles.mapKeys { it.key.trim().lowercase(Locale.ROOT) }
    }

    fun getCategory(name: String, type: TransactionType = TransactionType.EXPENSE): CategoryItem {
        if (type == TransactionType.LENT) return lentDefault
        val key = name.trim().lowercase(Locale.ROOT)
        val primary = if (type == TransactionType.INCOME) incomeLookup else expenseLookup
        val base = primary[key]
            ?: allLookup[key]
            ?: CategoryItem(name, Icons.Default.MoreHoriz, CatOther, type)
        val customStyle = if (type == TransactionType.INCOME) {
            customIncomeStyles[key] ?: customExpenseStyles[key]
        } else {
            customExpenseStyles[key] ?: customIncomeStyles[key]
        }
        return if (customStyle != null) {
            base.copy(
                name = name,
                emoji = customStyle.emoji?.takeIf { it.isNotBlank() } ?: base.emoji,
                color = customStyle.colorHex?.let { Color(it) } ?: base.color
            )
        } else {
            base
        }
    }
}
