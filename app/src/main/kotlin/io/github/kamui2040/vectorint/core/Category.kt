package io.github.kamui2040.vectorint.core

@JvmInline
value class CategoryId(
    val value: String,
) {
    init {
        require(value.matches(VALID_ID)) { "Category ID is invalid" }
    }

    companion object {
        private val VALID_ID = Regex("[a-z0-9][a-z0-9_-]{0,63}")
    }
}

enum class CategoryIcon {
    OTHER,
    HOME,
    GROCERIES,
    DINING,
    TRANSPORT,
    HEALTH,
    INSURANCE,
    UTILITIES,
    SUBSCRIPTIONS,
    SHOPPING,
    LEISURE,
    EDUCATION,
    TRAVEL,
    SAVINGS,
    SALARY,
    WORK,
    GIFTS,
    PETS,
    CHILDCARE,
    RENT,
    HOME_REPAIRS,
    SUPERMARKET,
    FRESH_FOOD,
    COFFEE,
    FUEL,
    PUBLIC_TRANSPORT,
    PARKING,
    PHARMACY,
    WATER,
    INTERNET,
    STREAMING,
    SOFTWARE,
    CLOTHING,
    ELECTRONICS,
    SPORT,
    BOOKS,
    ACCOMMODATION,
    INVESTMENTS,
    BIKE,
    MUSIC,
    PHONE,
}

enum class PredefinedCategory(
    val id: CategoryId,
    val icon: CategoryIcon,
    val parentId: CategoryId? = null,
) {
    HOUSING(CategoryId("housing"), CategoryIcon.HOME),
    GROCERIES(CategoryId("groceries"), CategoryIcon.GROCERIES),
    DINING(CategoryId("dining"), CategoryIcon.DINING),
    TRANSPORT(CategoryId("transport"), CategoryIcon.TRANSPORT),
    HEALTH(CategoryId("health"), CategoryIcon.HEALTH),
    INSURANCE(CategoryId("insurance"), CategoryIcon.INSURANCE),
    UTILITIES(CategoryId("utilities"), CategoryIcon.UTILITIES),
    SUBSCRIPTIONS(CategoryId("subscriptions"), CategoryIcon.SUBSCRIPTIONS),
    SHOPPING(CategoryId("shopping"), CategoryIcon.SHOPPING),
    LEISURE(CategoryId("leisure"), CategoryIcon.LEISURE),
    EDUCATION(CategoryId("education"), CategoryIcon.EDUCATION),
    TRAVEL(CategoryId("travel"), CategoryIcon.TRAVEL),
    SAVINGS(CategoryId("savings"), CategoryIcon.SAVINGS),
    SALARY(CategoryId("salary"), CategoryIcon.SALARY),
    RENT(CategoryId("housing_rent"), CategoryIcon.RENT, CategoryId("housing")),
    HOME_REPAIRS(CategoryId("housing_home_repairs"), CategoryIcon.HOME_REPAIRS, CategoryId("housing")),
    SUPERMARKET(CategoryId("groceries_supermarket"), CategoryIcon.SUPERMARKET, CategoryId("groceries")),
    FRESH_FOOD(CategoryId("groceries_fresh_food"), CategoryIcon.FRESH_FOOD, CategoryId("groceries")),
    RESTAURANTS(CategoryId("dining_restaurants"), CategoryIcon.DINING, CategoryId("dining")),
    COFFEE(CategoryId("dining_coffee"), CategoryIcon.COFFEE, CategoryId("dining")),
    FUEL(CategoryId("transport_fuel"), CategoryIcon.FUEL, CategoryId("transport")),
    PUBLIC_TRANSPORT(CategoryId("transport_public_transport"), CategoryIcon.PUBLIC_TRANSPORT, CategoryId("transport")),
    PARKING(CategoryId("transport_parking"), CategoryIcon.PARKING, CategoryId("transport")),
    PHARMACY(CategoryId("health_pharmacy"), CategoryIcon.PHARMACY, CategoryId("health")),
    DOCTOR(CategoryId("health_doctor"), CategoryIcon.HEALTH, CategoryId("health")),
    CAR_INSURANCE(CategoryId("insurance_car_insurance"), CategoryIcon.TRANSPORT, CategoryId("insurance")),
    HOME_INSURANCE(CategoryId("insurance_home_insurance"), CategoryIcon.HOME, CategoryId("insurance")),
    ELECTRICITY(CategoryId("utilities_electricity"), CategoryIcon.UTILITIES, CategoryId("utilities")),
    WATER(CategoryId("utilities_water"), CategoryIcon.WATER, CategoryId("utilities")),
    INTERNET(CategoryId("utilities_internet"), CategoryIcon.INTERNET, CategoryId("utilities")),
    STREAMING(CategoryId("subscriptions_streaming"), CategoryIcon.STREAMING, CategoryId("subscriptions")),
    SOFTWARE(CategoryId("subscriptions_software"), CategoryIcon.SOFTWARE, CategoryId("subscriptions")),
    CLOTHING(CategoryId("shopping_clothing"), CategoryIcon.CLOTHING, CategoryId("shopping")),
    ELECTRONICS(CategoryId("shopping_electronics"), CategoryIcon.ELECTRONICS, CategoryId("shopping")),
    SPORT(CategoryId("leisure_sport"), CategoryIcon.SPORT, CategoryId("leisure")),
    CINEMA(CategoryId("leisure_cinema"), CategoryIcon.STREAMING, CategoryId("leisure")),
    BOOKS(CategoryId("education_books"), CategoryIcon.BOOKS, CategoryId("education")),
    COURSES(CategoryId("education_courses"), CategoryIcon.EDUCATION, CategoryId("education")),
    ACCOMMODATION(CategoryId("travel_accommodation"), CategoryIcon.ACCOMMODATION, CategoryId("travel")),
    FLIGHTS(CategoryId("travel_flights"), CategoryIcon.TRAVEL, CategoryId("travel")),
    EMERGENCY_FUND(CategoryId("savings_emergency_fund"), CategoryIcon.SAVINGS, CategoryId("savings")),
    INVESTMENTS(CategoryId("savings_investments"), CategoryIcon.INVESTMENTS, CategoryId("savings")),
    REGULAR_PAY(CategoryId("salary_regular_pay"), CategoryIcon.SALARY, CategoryId("salary")),
    BONUS(CategoryId("salary_bonus"), CategoryIcon.GIFTS, CategoryId("salary")),
    ;

    companion object {
        private val byId = entries.associateBy(PredefinedCategory::id)

        fun fromId(id: CategoryId): PredefinedCategory? = byId[id]

        fun rootId(id: CategoryId?): CategoryId? = id?.let { fromId(it)?.parentId ?: it }

        fun childrenOf(id: CategoryId): List<PredefinedCategory> = entries.filter { it.parentId == id }
    }
}

data class CustomCategory(
    val id: CategoryId,
    val name: String,
    val icon: CategoryIcon,
    val parentId: CategoryId? = null,
    val deleted: Boolean = false,
) {
    init {
        val predefined = PredefinedCategory.fromId(id)
        require(predefined != null || id.value.startsWith(CUSTOM_ID_PREFIX)) { "Category ID is unknown" }
        require(!deleted || predefined != null) { "Only predefined categories need deletion records" }
        require(parentId != id) { "A category cannot be its own parent" }
        require(name.isNotBlank()) { "Custom category name must not be blank" }
        require(name == name.trim()) { "Custom category name must not have surrounding whitespace" }
        require(name.length <= MAX_NAME_LENGTH) { "Custom category name is too long" }
    }

    companion object {
        const val CUSTOM_ID_PREFIX = "custom_"
        const val MAX_NAME_LENGTH = 80
    }
}

internal class CategoryCatalog(
    categories: List<CustomCategory>,
) {
    private val overrides = categories.associateBy(CustomCategory::id)
    private val defaults = PredefinedCategory.entries.associateBy(PredefinedCategory::id)

    val ids: Set<CategoryId> =
        (defaults.keys + overrides.keys).filterTo(linkedSetOf()) { overrides[it]?.deleted != true }

    fun parentId(id: CategoryId): CategoryId? = overrides[id]?.let { return it.parentId } ?: defaults[id]?.parentId

    fun rootId(id: CategoryId?): CategoryId? = id?.takeIf { it in ids }?.let { parentId(it) ?: it }

    fun requireValid() {
        require(
            ids.all { id ->
                val parent = parentId(id)
                parent == null || (parent in ids && parentId(parent) == null)
            },
        ) { "Each subcategory must belong to an existing top-level category" }
    }
}
