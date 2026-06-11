package com.yiyoubi.app.ui.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.yiyoubi.app.ui.theme.Primary

fun parseColor(hex: String?): Color {
    if (hex == null) return Primary
    return try { Color(android.graphics.Color.parseColor(hex)) } catch (_: Exception) { Primary }
}

val colorOptions = listOf(
    "#f472b6", "#fb7185", "#ef4444", "#f97316", "#f59e0b",
    "#a3e635", "#10b981", "#14b8a6", "#06b6d4", "#3b82f6",
    "#6366f1", "#8b5cf6", "#a855f7", "#6b7280",
)

data class CatIconDef(val name: String, val icon: ImageVector)

val catIconList = listOf(
    CatIconDef("utensils", Icons.Filled.Restaurant),
    CatIconDef("shopping-bag", Icons.Filled.ShoppingBag),
    CatIconDef("car", Icons.Filled.DirectionsCar),
    CatIconDef("home", Icons.Filled.Home),
    CatIconDef("film", Icons.Filled.Movie),
    CatIconDef("heart-pulse", Icons.Filled.Favorite),
    CatIconDef("book-open", Icons.Filled.Book),
    CatIconDef("zap", Icons.Filled.Bolt),
    CatIconDef("coffee", Icons.Filled.Coffee),
    CatIconDef("cooking-pot", Icons.Filled.RestaurantMenu),
    CatIconDef("cake-slice", Icons.Filled.Cake),
    CatIconDef("pizza", Icons.Filled.RamenDining),
    CatIconDef("salad", Icons.Filled.Spa),
    CatIconDef("bone", Icons.Filled.Pets),
    CatIconDef("wine", Icons.Filled.Liquor),
    CatIconDef("beer", Icons.Filled.SportsBar),
    CatIconDef("droplet", Icons.Filled.WaterDrop),
    CatIconDef("cup-soda", Icons.Filled.LocalCafe),
    CatIconDef("train", Icons.Filled.Train),
    CatIconDef("bus", Icons.Filled.DirectionsBus),
    CatIconDef("fuel", Icons.Filled.LocalGasStation),
    CatIconDef("plane", Icons.Filled.Flight),
    CatIconDef("map-pin", Icons.Filled.LocationOn),
    CatIconDef("compass", Icons.Filled.Explore),
    CatIconDef("smartphone", Icons.Filled.Smartphone),
    CatIconDef("laptop", Icons.Filled.Computer),
    CatIconDef("tv", Icons.Filled.Tv),
    CatIconDef("camera", Icons.Filled.CameraAlt),
    CatIconDef("headphones", Icons.Filled.Headphones),
    CatIconDef("gamepad-2", Icons.Filled.VideogameAsset),
    CatIconDef("ticket", Icons.Filled.ConfirmationNumber),
    CatIconDef("trophy", Icons.Filled.EmojiEvents),
    CatIconDef("gift", Icons.Filled.CardGiftcard),
    CatIconDef("store", Icons.Filled.Store),
    CatIconDef("tag", Icons.Filled.Sell),
    CatIconDef("building", Icons.Filled.Business),
    CatIconDef("briefcase", Icons.Filled.Work),
    CatIconDef("trending-up", Icons.Filled.TrendingUp),
    CatIconDef("wallet", Icons.Filled.AccountBalanceWallet),
    CatIconDef("pill", Icons.Filled.MedicalServices),
    CatIconDef("leaf", Icons.Filled.Park),
    CatIconDef("key", Icons.Filled.VpnKey),
    CatIconDef("lightbulb", Icons.Filled.Lightbulb),
    CatIconDef("scissors", Icons.Filled.ContentCut),
    CatIconDef("sparkles", Icons.Filled.AutoAwesome),
    CatIconDef("crown", Icons.Filled.WorkspacePremium),
    CatIconDef("receipt", Icons.Filled.Receipt),
    CatIconDef("globe", Icons.Filled.Public),
    CatIconDef("baby", Icons.Filled.ChildFriendly),
    CatIconDef("dog", Icons.Filled.Pets),
    CatIconDef("cat", Icons.Filled.Pets),
    CatIconDef("paw-print", Icons.Filled.Pets),
    CatIconDef("music", Icons.Filled.MusicNote),
    CatIconDef("dumbbell", Icons.Filled.FitnessCenter),
    CatIconDef("shirt", Icons.Filled.Checkroom),
    CatIconDef("gem", Icons.Filled.Diamond),
    CatIconDef("pen", Icons.Filled.Edit),
    CatIconDef("ellipsis", Icons.Filled.MoreHoriz),
)

val accountIconList = listOf(
    Icons.Filled.AccountBalanceWallet,
    Icons.Filled.CreditCard,
    Icons.Filled.Smartphone,
    Icons.Filled.Business,
    Icons.Filled.AccountBalance,
    Icons.Filled.Savings,
)

val accountIconMap = mapOf(
    "Wallet" to Icons.Filled.AccountBalanceWallet,
    "CreditCard" to Icons.Filled.CreditCard,
    "Smartphone" to Icons.Filled.Smartphone,
    "Business" to Icons.Filled.Business,
    "AccountBalance" to Icons.Filled.AccountBalance,
    "Savings" to Icons.Filled.Savings,
)
