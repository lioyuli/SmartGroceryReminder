package com.smartgrocery.reminder.data.models

/**
 * Standard product categories for organizing grocery items.
 */
object ProductCategories {
    val ALL = listOf(
        "Food",
        "Beverages",
        "Household Supplies",
        "Personal Care",
        "Healthcare",
        "Hardware & Home",
        "Other"
    )
}

/**
 * Default shop categories and starter item-to-shop matching rules.
 */
object DefaultShopData {
    val DEFAULT_SHOP_CATEGORIES = listOf(
        "Supermarket",
        "Grocery Store",
        "Convenience Store",
        "Pharmacy",
        "Bakery",
        "Fresh Market",
        "Hardware Store"
    )

    data class StarterRule(
        val keyword: String,
        val productCategory: String,
        val shopCategories: List<String>
    )

    val STARTER_RULES = listOf(
        StarterRule("milk", "Beverages", listOf("Supermarket", "Grocery Store", "Convenience Store")),
        StarterRule("bread", "Food", listOf("Supermarket", "Bakery", "Convenience Store")),
        StarterRule("eggs", "Food", listOf("Supermarket", "Grocery Store", "Fresh Market")),
        StarterRule("shampoo", "Personal Care", listOf("Supermarket", "Pharmacy")),
        StarterRule("medicine", "Healthcare", listOf("Pharmacy")),
        StarterRule("paracetamol", "Healthcare", listOf("Pharmacy")),
        StarterRule("vitamins", "Healthcare", listOf("Pharmacy", "Supermarket")),
        StarterRule("vegetables", "Food", listOf("Supermarket", "Grocery Store", "Fresh Market")),
        StarterRule("fruit", "Food", listOf("Supermarket", "Grocery Store", "Fresh Market")),
        StarterRule("chicken", "Food", listOf("Supermarket", "Fresh Market")),
        StarterRule("fish", "Food", listOf("Supermarket", "Fresh Market")),
        StarterRule("rice", "Food", listOf("Supermarket", "Grocery Store")),
        StarterRule("coffee", "Beverages", listOf("Supermarket", "Grocery Store", "Convenience Store")),
        StarterRule("water", "Beverages", listOf("Supermarket", "Convenience Store")),
        StarterRule("toothpaste", "Personal Care", listOf("Supermarket", "Pharmacy", "Convenience Store")),
        StarterRule("soap", "Personal Care", listOf("Supermarket", "Pharmacy")),
        StarterRule("detergent", "Household Supplies", listOf("Supermarket", "Grocery Store")),
        StarterRule("tissue", "Household Supplies", listOf("Supermarket", "Convenience Store", "Pharmacy")),
        StarterRule("light bulb", "Hardware & Home", listOf("Hardware Store", "Supermarket")),
        StarterRule("batteries", "Hardware & Home", listOf("Hardware Store", "Convenience Store", "Supermarket"))
    )
}
