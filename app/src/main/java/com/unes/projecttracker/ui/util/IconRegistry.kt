package com.unes.projecttracker.ui.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

data class IconInfo(
    val identifier: String,
    val name: String,
    val icon: ImageVector
)

object IconRegistry {
    private val iconMap = mapOf(
        "construction" to Icons.Default.Construction,
        "build" to Icons.Default.Build,
        "group" to Icons.Default.Group,
        "directions_car" to Icons.Default.DirectionsCar,
        "hotel" to Icons.Default.Hotel,
        "restaurant" to Icons.Default.Restaurant,
        "bolt" to Icons.Default.Bolt,
        "handyman" to Icons.Default.Handyman,
        "room_service" to Icons.Default.RoomService,
        "category" to Icons.Default.Category,
        "home" to Icons.Default.Home,
        "shopping_cart" to Icons.Default.ShoppingCart,
        "shopping_bag" to Icons.Default.ShoppingBag,
        "medical_services" to Icons.Default.MedicalServices,
        "flight" to Icons.Default.Flight,
        "local_gas_station" to Icons.Default.LocalGasStation,
        "school" to Icons.Default.School,
        "pets" to Icons.Default.Pets,
        "fitness_center" to Icons.Default.FitnessCenter,
        "local_cafe" to Icons.Default.LocalCafe,
        "smartphone" to Icons.Default.Smartphone,
        "checkroom" to Icons.Default.Checkroom,
        "computer" to Icons.Default.Computer,
        "local_grocery_store" to Icons.Default.LocalGroceryStore,
        "local_hospital" to Icons.Default.LocalHospital,
        "local_pharmacy" to Icons.Default.LocalPharmacy,
        "local_mall" to Icons.Default.LocalMall,
        "park" to Icons.Default.Park,
        "palette" to Icons.Default.Palette,
        "brush" to Icons.Default.Brush,
        "science" to Icons.Default.Science,
        "sports_esports" to Icons.Default.SportsEsports,
        "movie" to Icons.Default.Movie,
        "music_note" to Icons.Default.MusicNote,
        "receipt" to Icons.Default.Receipt,
        "account_balance" to Icons.Default.AccountBalance,
        "credit_card" to Icons.Default.CreditCard,
        "savings" to Icons.Default.Savings,
        "wallet" to Icons.Default.Wallet,
        "attach_money" to Icons.Default.AttachMoney,
        "lightbulb" to Icons.Default.Lightbulb,
        "water_drop" to Icons.Default.WaterDrop,
        "eco" to Icons.Default.Eco,
        "child_care" to Icons.Default.ChildCare,
        "card_giftcard" to Icons.Default.CardGiftcard,
        "celebration" to Icons.Default.Celebration,
        "cake" to Icons.Default.Cake,
        "local_bar" to Icons.Default.LocalBar,
        "liquor" to Icons.Default.Liquor,
        "fastfood" to Icons.Default.Fastfood,
        "bakery_dining" to Icons.Default.BakeryDining,
        "lunch_dining" to Icons.Default.LunchDining,
        "dinner_dining" to Icons.Default.DinnerDining,
        "local_pizza" to Icons.Default.LocalPizza,
        "flight_takeoff" to Icons.Default.FlightTakeoff,
        "train" to Icons.Default.Train,
        "directions_bus" to Icons.Default.DirectionsBus,
        "directions_bike" to Icons.AutoMirrored.Filled.DirectionsBike,
        "directions_walk" to Icons.AutoMirrored.Filled.DirectionsWalk,
        "local_shipping" to Icons.Default.LocalShipping,
        "warehouse" to Icons.Default.Warehouse,
        "inventory" to Icons.Default.Inventory,
        "assignment" to Icons.AutoMirrored.Filled.Assignment,
        "description" to Icons.Default.Description,
        "folder" to Icons.Default.Folder,
        "label" to Icons.AutoMirrored.Filled.Label,
        "bookmark" to Icons.Default.Bookmark,
        "star" to Icons.Default.Star,
        "favorite" to Icons.Default.Favorite,
        "flag" to Icons.Default.Flag,
        "settings" to Icons.Default.Settings,
        "tune" to Icons.Default.Tune,
        "hardware" to Icons.Default.Hardware,
        "plumbing" to Icons.Default.Plumbing,
        "electrical_services" to Icons.Default.ElectricalServices,
        "cleaning_services" to Icons.Default.CleaningServices,
        "security" to Icons.Default.Security,
        "lock" to Icons.Default.Lock,
        "shield" to Icons.Default.Shield,
        "verified" to Icons.Default.Verified
    )

    fun getIcon(identifier: String?): ImageVector {
        if (identifier.isNullOrBlank()) return Icons.Default.Category
        return iconMap[identifier.trim().lowercase()] ?: Icons.Default.Category
    }

    val availableIcons: List<IconInfo> by lazy {
        iconMap.map { (key, vector) ->
            IconInfo(
                identifier = key,
                name = key.replace('_', ' ').replaceFirstChar { it.uppercase() },
                icon = vector
            )
        }
    }
}
