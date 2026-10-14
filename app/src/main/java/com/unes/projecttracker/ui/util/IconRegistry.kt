package com.unes.projecttracker.ui.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

data class IconInfo(
    val identifier: String,
    val name: String,
    val icon: ImageVector,
    val keywords: List<String> = emptyList()
)

private data class IconDefinition(
    val identifier: String,
    val vector: ImageVector,
    val keywords: List<String>
)

object IconRegistry {
    private val iconDefinitions = listOf(
        IconDefinition("construction", Icons.Default.Construction, listOf("construction", "building", "tools", "repair", "project")),
        IconDefinition("build", Icons.Default.Build, listOf("build", "tools", "wrench", "repair", "construct")),
        IconDefinition("group", Icons.Default.Group, listOf("group", "people", "team", "users", "community")),
        IconDefinition("directions_car", Icons.Default.DirectionsCar, listOf("car", "vehicle", "transport", "drive", "automobile")),
        IconDefinition("hotel", Icons.Default.Hotel, listOf("hotel", "stay", "lodging", "accommodation", "bed")),
        IconDefinition("restaurant", Icons.Default.Restaurant, listOf("restaurant", "food", "dining", "eat", "meal")),
        IconDefinition("bolt", Icons.Default.Bolt, listOf("bolt", "electrical", "power", "lightning", "energy")),
        IconDefinition("handyman", Icons.Default.Handyman, listOf("handyman", "repair", "fix", "tools", "worker")),
        IconDefinition("room_service", Icons.Default.RoomService, listOf("room service", "hotel", "service", "hospitality")),
        IconDefinition("category", Icons.Default.Category, listOf("category", "general", "default", "other")),
        IconDefinition("home", Icons.Default.Home, listOf("home", "house", "building", "residential")),
        IconDefinition("shopping_cart", Icons.Default.ShoppingCart, listOf("shopping cart", "cart", "store", "buy", "shop")),
        IconDefinition("shopping_bag", Icons.Default.ShoppingBag, listOf("shopping bag", "bag", "store", "buy", "shop")),
        IconDefinition("medical_services", Icons.Default.MedicalServices, listOf("medical", "health", "doctor", "hospital", "medicine")),
        IconDefinition("flight", Icons.Default.Flight, listOf("flight", "travel", "plane", "airplane", "trip")),
        IconDefinition("local_gas_station", Icons.Default.LocalGasStation, listOf("gas", "fuel", "station", "petrol", "car")),
        IconDefinition("school", Icons.Default.School, listOf("school", "education", "study", "learning", "university")),
        IconDefinition("pets", Icons.Default.Pets, listOf("pets", "animals", "dog", "cat", "vet")),
        IconDefinition("fitness_center", Icons.Default.FitnessCenter, listOf("fitness", "gym", "exercise", "workout", "sports")),
        IconDefinition("local_cafe", Icons.Default.LocalCafe, listOf("cafe", "coffee", "tea", "drink", "restaurant")),
        IconDefinition("smartphone", Icons.Default.Smartphone, listOf("smartphone", "phone", "mobile", "device", "tech")),
        IconDefinition("checkroom", Icons.Default.Checkroom, listOf("checkroom", "clothing", "coat", "wardrobe", "fashion")),
        IconDefinition("computer", Icons.Default.Computer, listOf("computer", "laptop", "pc", "tech", "work")),
        IconDefinition("local_grocery_store", Icons.Default.LocalGroceryStore, listOf("grocery", "supermarket", "food", "store", "shop")),
        IconDefinition("local_hospital", Icons.Default.LocalHospital, listOf("hospital", "medical", "health", "emergency")),
        IconDefinition("local_pharmacy", Icons.Default.LocalPharmacy, listOf("pharmacy", "medicine", "drugstore", "health")),
        IconDefinition("local_mall", Icons.Default.LocalMall, listOf("mall", "shopping", "store", "retail")),
        IconDefinition("park", Icons.Default.Park, listOf("park", "nature", "tree", "outdoors", "green")),
        IconDefinition("palette", Icons.Default.Palette, listOf("palette", "art", "color", "design", "paint")),
        IconDefinition("brush", Icons.Default.Brush, listOf("brush", "art", "paint", "design", "draw")),
        IconDefinition("science", Icons.Default.Science, listOf("science", "lab", "research", "experiment")),
        IconDefinition("sports_esports", Icons.Default.SportsEsports, listOf("games", "gaming", "esports", "controller", "play")),
        IconDefinition("movie", Icons.Default.Movie, listOf("movie", "film", "cinema", "entertainment")),
        IconDefinition("music_note", Icons.Default.MusicNote, listOf("music", "note", "song", "audio", "sound")),
        IconDefinition("receipt", Icons.Default.Receipt, listOf("receipt", "bill", "invoice", "paper", "expense")),
        IconDefinition("account_balance", Icons.Default.AccountBalance, listOf("bank", "finance", "money", "building", "government")),
        IconDefinition("credit_card", Icons.Default.CreditCard, listOf("credit card", "card", "payment", "money", "finance")),
        IconDefinition("savings", Icons.Default.Savings, listOf("savings", "piggy bank", "money", "finance", "bank")),
        IconDefinition("wallet", Icons.Default.Wallet, listOf("wallet", "money", "cash", "finance")),
        IconDefinition("attach_money", Icons.Default.AttachMoney, listOf("money", "cash", "currency", "dollar", "finance")),
        IconDefinition("lightbulb", Icons.Default.Lightbulb, listOf("lightbulb", "idea", "light", "innovation")),
        IconDefinition("water_drop", Icons.Default.WaterDrop, listOf("water", "drop", "fluid", "utility")),
        IconDefinition("eco", Icons.Default.Eco, listOf("eco", "environment", "green", "nature", "leaf")),
        IconDefinition("child_care", Icons.Default.ChildCare, listOf("child", "baby", "care", "kids")),
        IconDefinition("card_giftcard", Icons.Default.CardGiftcard, listOf("gift", "present", "card", "rewards")),
        IconDefinition("celebration", Icons.Default.Celebration, listOf("celebration", "party", "event", "balloon", "fun")),
        IconDefinition("cake", Icons.Default.Cake, listOf("cake", "birthday", "dessert", "food", "celebration")),
        IconDefinition("local_bar", Icons.Default.LocalBar, listOf("bar", "drinks", "alcohol", "pub")),
        IconDefinition("liquor", Icons.Default.Liquor, listOf("liquor", "alcohol", "drink", "bottle")),
        IconDefinition("fastfood", Icons.Default.Fastfood, listOf("fast food", "burger", "fries", "food")),
        IconDefinition("bakery_dining", Icons.Default.BakeryDining, listOf("bakery", "bread", "pastry", "food")),
        IconDefinition("lunch_dining", Icons.Default.LunchDining, listOf("lunch", "food", "meal", "dining")),
        IconDefinition("dinner_dining", Icons.Default.DinnerDining, listOf("dinner", "food", "meal", "dining")),
        IconDefinition("local_pizza", Icons.Default.LocalPizza, listOf("pizza", "food", "slice")),
        IconDefinition("flight_takeoff", Icons.Default.FlightTakeoff, listOf("flight", "travel", "plane", "departure")),
        IconDefinition("train", Icons.Default.Train, listOf("train", "transport", "railway", "travel")),
        IconDefinition("directions_bus", Icons.Default.DirectionsBus, listOf("bus", "transport", "transit")),
        IconDefinition("directions_bike", Icons.AutoMirrored.Filled.DirectionsBike, listOf("bike", "bicycle", "cycling", "transport")),
        IconDefinition("directions_walk", Icons.AutoMirrored.Filled.DirectionsWalk, listOf("walk", "pedestrian", "exercise")),
        IconDefinition("local_shipping", Icons.Default.LocalShipping, listOf("shipping", "delivery", "truck", "transport")),
        IconDefinition("warehouse", Icons.Default.Warehouse, listOf("warehouse", "storage", "inventory", "building")),
        IconDefinition("inventory", Icons.Default.Inventory, listOf("inventory", "stock", "items", "boxes")),
        IconDefinition("assignment", Icons.AutoMirrored.Filled.Assignment, listOf("assignment", "task", "document", "paper")),
        IconDefinition("description", Icons.Default.Description, listOf("description", "document", "text", "paper")),
        IconDefinition("folder", Icons.Default.Folder, listOf("folder", "file", "directory", "archive")),
        IconDefinition("label", Icons.AutoMirrored.Filled.Label, listOf("label", "tag", "marker")),
        IconDefinition("bookmark", Icons.Default.Bookmark, listOf("bookmark", "save", "marker")),
        IconDefinition("star", Icons.Default.Star, listOf("star", "favorite", "rating", "highlight")),
        IconDefinition("favorite", Icons.Default.Favorite, listOf("favorite", "heart", "love", "like")),
        IconDefinition("flag", Icons.Default.Flag, listOf("flag", "marker", "milestone", "banner")),
        IconDefinition("settings", Icons.Default.Settings, listOf("settings", "config", "gear", "preferences")),
        IconDefinition("tune", Icons.Default.Tune, listOf("tune", "settings", "sliders", "adjust")),
        IconDefinition("hardware", Icons.Default.Hardware, listOf("hardware", "tools", "equipment", "repair")),
        IconDefinition("plumbing", Icons.Default.Plumbing, listOf("plumbing", "pipes", "water", "repair", "sink")),
        IconDefinition("electrical_services", Icons.Default.ElectricalServices, listOf("electrical", "power", "electricity", "services", "repair")),
        IconDefinition("cleaning_services", Icons.Default.CleaningServices, listOf("cleaning", "clean", "broom", "services")),
        IconDefinition("security", Icons.Default.Security, listOf("security", "shield", "safety", "protection")),
        IconDefinition("lock", Icons.Default.Lock, listOf("lock", "security", "private", "password")),
        IconDefinition("shield", Icons.Default.Shield, listOf("shield", "security", "protection")),
        IconDefinition("verified", Icons.Default.Verified, listOf("verified", "check", "badge", "secure")),
        IconDefinition("engineering", Icons.Default.Engineering, listOf("engineering", "engineer", "labor", "worker", "construction")),
        IconDefinition("health_and_safety", Icons.Default.HealthAndSafety, listOf("safety", "health", "protection", "hard hat", "labor", "hardhat")),
        IconDefinition("architecture", Icons.Default.Architecture, listOf("architecture", "design", "blueprint", "planning", "building")),
        IconDefinition("square_foot", Icons.Default.SquareFoot, listOf("square foot", "measurement", "carpentry", "flooring", "size")),
        IconDefinition("straighten", Icons.Default.Straighten, listOf("straighten", "measure", "ruler", "carpentry", "tools")),
        IconDefinition("format_paint", Icons.Default.FormatPaint, listOf("paint", "painting", "renovation", "brush", "color")),
        IconDefinition("roofing", Icons.Default.Roofing, listOf("roofing", "roof", "house", "construction", "repair")),
        IconDefinition("foundation", Icons.Default.Foundation, listOf("foundation", "concrete", "basement", "building", "structure")),
        IconDefinition("fence", Icons.Default.Fence, listOf("fence", "fencing", "yard", "boundary", "property")),
        IconDefinition("yard", Icons.Default.Yard, listOf("yard", "landscaping", "garden", "outdoors", "grass")),
        IconDefinition("grass", Icons.Default.Grass, listOf("grass", "lawn", "landscaping", "green", "nature")),
        IconDefinition("forest", Icons.Default.Forest, listOf("forest", "trees", "landscaping", "nature", "wood")),
        IconDefinition("deck", Icons.Default.Deck, listOf("deck", "patio", "carpentry", "wood", "outdoor")),
        IconDefinition("bathtub", Icons.Default.Bathtub, listOf("bathtub", "plumbing", "bathroom", "tub", "renovation")),
        IconDefinition("kitchen", Icons.Default.Kitchen, listOf("kitchen", "appliances", "renovation", "cabinets")),
        IconDefinition("shower", Icons.Default.Shower, listOf("shower", "plumbing", "bathroom", "water", "renovation")),
        IconDefinition("outlet", Icons.Default.Outlet, listOf("outlet", "electrical", "plug", "power", "wall")),
        IconDefinition("power", Icons.Default.Power, listOf("power", "electrical", "plug", "connector")),
        IconDefinition("door_front", Icons.Default.DoorFront, listOf("door", "carpentry", "entrance", "home", "renovation")),
        IconDefinition("window", Icons.Default.Window, listOf("window", "glass", "renovation", "house", "building")),
        IconDefinition("countertops", Icons.Default.Countertops, listOf("countertops", "kitchen", "counter", "renovation", "surface")),
        IconDefinition("table_restaurant", Icons.Default.TableRestaurant, listOf("table", "furniture", "dining", "carpentry")),
        IconDefinition("chair", Icons.Default.Chair, listOf("chair", "furniture", "seating", "carpentry")),
        IconDefinition("fireplace", Icons.Default.Fireplace, listOf("fireplace", "heating", "chimney", "home", "renovation")),
        IconDefinition("precision_manufacturing", Icons.Default.PrecisionManufacturing, listOf("precision", "manufacturing", "tools", "heavy equipment")),
        IconDefinition("texture", Icons.Default.Texture, listOf("texture", "flooring", "surface", "pattern", "material")),
        IconDefinition("layers", Icons.Default.Layers, listOf("layers", "flooring", "foundation", "structure", "stack")),
        IconDefinition("home_work", Icons.Default.HomeWork, listOf("home", "work", "renovation", "property")),
        IconDefinition("apartment", Icons.Default.Apartment, listOf("apartment", "building", "flat", "property")),
        IconDefinition("work", Icons.Default.Work, listOf("work", "job", "client", "business", "briefcase")),
        IconDefinition("business", Icons.Default.Business, listOf("business", "office", "company", "building")),
        IconDefinition("store", Icons.Default.Store, listOf("store", "shop", "business", "retail")),
        IconDefinition("luggage", Icons.Default.Luggage, listOf("luggage", "travel", "trip", "suitcase", "vacation")),
        IconDefinition("beach_access", Icons.Default.BeachAccess, listOf("beach", "vacation", "holiday", "summer")),
        IconDefinition("weekend", Icons.Default.Weekend, listOf("sofa", "furniture", "living room", "weekend")),
        IconDefinition("directions_boat", Icons.Default.DirectionsBoat, listOf("boat", "ship", "ferry", "sea")),
        IconDefinition("agriculture", Icons.Default.Agriculture, listOf("agriculture", "farm", "tractor", "land"))
    )

    /** Curated subset offered for projects, in display order. */
    val projectIconIds = listOf(
        "home_work", "home", "apartment", "construction", "roofing", "kitchen", "bathtub", "yard",
        "directions_car", "luggage", "flight", "beach_access", "celebration", "favorite", "child_care", "pets",
        "work", "business", "store", "computer", "school", "fitness_center", "music_note", "agriculture"
    )

    private val iconMap = iconDefinitions.associate { it.identifier to it.vector }

    fun getIcon(identifier: String?): ImageVector {
        if (identifier.isNullOrBlank()) return Icons.Default.Category
        return iconMap[identifier.trim().lowercase()] ?: Icons.Default.Category
    }

    fun getProjectIcon(identifier: String?): ImageVector =
        iconMap[identifier?.trim()?.lowercase()] ?: Icons.Default.HomeWork

    val projectIcons: List<IconInfo> by lazy {
        projectIconIds.mapNotNull { id -> availableIcons.find { it.identifier == id } }
    }

    val availableIcons: List<IconInfo> by lazy {
        iconDefinitions.map { def ->
            IconInfo(
                identifier = def.identifier,
                name = def.identifier.replace('_', ' ').replaceFirstChar { it.uppercase() },
                icon = def.vector,
                keywords = def.keywords
            )
        }
    }

    fun searchIcons(query: String?): List<IconInfo> {
        if (query.isNullOrBlank()) return availableIcons
        val trimmed = query.trim().lowercase()
        return availableIcons.filter { icon ->
            icon.identifier.contains(trimmed, ignoreCase = true) ||
            icon.keywords.any { it.contains(trimmed, ignoreCase = true) }
        }
    }
}
