package com.yiyoubi.app.ui.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Record : Screen("record")
    data object Reports : Screen("reports")
    data object AI : Screen("ai")
    data object Profile : Screen("profile")
    data object SmartRules : Screen("smart_rules")
    data object Budget : Screen("budget")
    data object Savings : Screen("savings")
    data object TransactionList : Screen("transactions")
    data object TransactionDetail : Screen("transactions/{id}") {
        fun create(id: Int) = "transactions/$id"
    }
    data object Import : Screen("import")
}
