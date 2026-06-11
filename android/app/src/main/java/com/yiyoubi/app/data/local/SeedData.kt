package com.yiyoubi.app.data.local

import com.yiyoubi.app.data.local.dao.AccountDao
import com.yiyoubi.app.data.local.dao.CategoryDao

suspend fun seedDefaultData(categoryDao: CategoryDao, accountDao: AccountDao) {
    // Only seed if no categories exist
    val existing = categoryDao.getAll()
    if (existing.isNotEmpty()) return

    val expenseCategories = listOf(
        listOf("餐饮", "utensils", "#ef4444"),
        listOf("交通", "car", "#f97316"),
        listOf("购物", "shopping-bag", "#eab308"),
        listOf("居住", "home", "#22c55e"),
        listOf("娱乐", "gamepad-2", "#06b6d4"),
        listOf("医疗", "heart-pulse", "#ec4899"),
        listOf("教育", "book-open", "#8b5cf6"),
        listOf("通讯", "smartphone", "#6366f1"),
        listOf("服饰", "shirt", "#d946ef"),
        listOf("日用品", "package", "#14b8a6"),
        listOf("美容美发", "sparkles", "#f472b6"),
        listOf("运动健身", "dumbbell", "#10b981"),
        listOf("宠物", "paw-print", "#f59e0b"),
        listOf("旅行度假", "backpack", "#3b82f6"),
        listOf("数码产品", "tablet", "#8b5cf6"),
        listOf("汽车", "car", "#84cc16"),
        listOf("社交", "users", "#f43f5e"),
        listOf("其他支出", "ellipsis", "#6b7280"),
    )

    val incomeCategories = listOf(
        listOf("工资", "briefcase", "#22c55e"),
        listOf("奖金", "award", "#eab308"),
        listOf("理财", "trending-up", "#06b6d4"),
        listOf("兼职", "laptop", "#8b5cf6"),
        listOf("租金收入", "building", "#f97316"),
        listOf("退款", "undo-2", "#06b6d4"),
        listOf("红包", "gift", "#ef4444"),
        listOf("其他收入", "ellipsis", "#6b7280"),
    )

    expenseCategories.forEachIndexed { i, c ->
        categoryDao.insert(CategoryEntity(name = c[0] as String, type = "expense", icon = c[1] as String, color = c[2] as String, sortOrder = i, isPreset = 1))
    }

    incomeCategories.forEachIndexed { i, c ->
        categoryDao.insert(CategoryEntity(name = c[0] as String, type = "income", icon = c[1] as String, color = c[2] as String, sortOrder = i, isPreset = 1))
    }

    accountDao.insert(AccountEntity(name = "现金", type = "cash", currency = "CNY", icon = "Wallet", color = "#3b82f6", sortOrder = 0, includeInTotal = 1))
    accountDao.insert(AccountEntity(name = "微信支付", type = "digital", currency = "CNY", icon = "MessageCircle", color = "#07c160", sortOrder = 1, includeInTotal = 1))
    accountDao.insert(AccountEntity(name = "支付宝", type = "digital", currency = "CNY", icon = "WalletMinimal", color = "#1677ff", sortOrder = 2, includeInTotal = 1))
    accountDao.insert(AccountEntity(name = "银行卡", type = "bank", currency = "CNY", icon = "CreditCard", color = "#fa541c", sortOrder = 3, includeInTotal = 1))
}
