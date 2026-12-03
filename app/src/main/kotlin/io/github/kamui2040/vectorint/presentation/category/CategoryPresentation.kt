package io.github.kamui2040.vectorint.presentation.category

import android.content.res.Resources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import io.github.kamui2040.vectorint.R
import io.github.kamui2040.vectorint.core.CategoryCatalog
import io.github.kamui2040.vectorint.core.CategoryIcon
import io.github.kamui2040.vectorint.core.CategoryId
import io.github.kamui2040.vectorint.core.CustomCategory
import io.github.kamui2040.vectorint.core.PredefinedCategory

internal data class CategoryInfo(
    val id: CategoryId?,
    val name: String,
    val icon: CategoryIcon,
    val custom: CustomCategory? = null,
)

@Composable
internal fun categoryInfo(
    id: CategoryId?,
    customCategories: List<CustomCategory>,
    includeParent: Boolean = true,
): CategoryInfo = categoryInfo(LocalResources.current, id, customCategories, includeParent)

internal fun categoryInfo(
    resources: Resources,
    id: CategoryId?,
    customCategories: List<CustomCategory>,
    includeParent: Boolean = true,
): CategoryInfo {
    if (id == null) {
        return CategoryInfo(null, resources.getString(R.string.category_other), CategoryIcon.OTHER)
    }
    val override = customCategories.firstOrNull { it.id == id }
    val predefined = PredefinedCategory.fromId(id)
    if (override?.deleted == true || (override == null && predefined == null)) {
        return CategoryInfo(null, resources.getString(R.string.category_other), CategoryIcon.OTHER)
    }
    val label = override?.name ?: resources.getString(checkNotNull(predefined).labelResource())
    val icon = override?.icon ?: checkNotNull(predefined).icon
    val parentId = if (override != null) override.parentId else predefined?.parentId
    val name =
        if (includeParent && parentId != null) {
            val parentName =
                customCategories.firstOrNull { it.id == parentId }?.name
                    ?: PredefinedCategory.fromId(parentId)?.let { resources.getString(it.labelResource()) }
            if (parentName == null) label else resources.getString(R.string.category_path, parentName, label)
        } else {
            label
        }
    return CategoryInfo(id, name, icon, override ?: CustomCategory(id, label, icon, parentId))
}

@Composable
internal fun categoryOptions(
    customCategories: List<CustomCategory>,
    parentId: CategoryId? = null,
): List<CategoryInfo> {
    val catalog = CategoryCatalog(customCategories)
    val options = mutableListOf<CategoryInfo>()
    catalog.ids.forEach { id ->
        if (catalog.parentId(id) == parentId) {
            options += categoryInfo(id, customCategories, includeParent = false)
        }
    }
    val collator =
        java.text.Collator.getInstance(
            io.github.kamui2040.vectorint.presentation.format.OsFormatLocaleProvider
                .currentFormatLocale(),
        )
    return options.sortedWith { a, b -> collator.compare(a.name, b.name) }
}

@Composable
internal fun CategorySummary(
    categoryId: CategoryId?,
    customCategories: List<CustomCategory>,
    color: Color = LocalContentColor.current,
) {
    val info = categoryInfo(categoryId, customCategories)
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = info.icon.imageVector(),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = color,
        )
        Text(
            text = info.name,
            color = color,
        )
    }
}

internal fun PredefinedCategory.labelResource(): Int =
    when (this) {
        PredefinedCategory.HOUSING -> R.string.category_housing
        PredefinedCategory.GROCERIES -> R.string.category_groceries
        PredefinedCategory.DINING -> R.string.category_dining
        PredefinedCategory.TRANSPORT -> R.string.category_transport
        PredefinedCategory.HEALTH -> R.string.category_health
        PredefinedCategory.INSURANCE -> R.string.category_insurance
        PredefinedCategory.UTILITIES -> R.string.category_utilities
        PredefinedCategory.SUBSCRIPTIONS -> R.string.category_subscriptions
        PredefinedCategory.SHOPPING -> R.string.category_shopping
        PredefinedCategory.LEISURE -> R.string.category_leisure
        PredefinedCategory.EDUCATION -> R.string.category_education
        PredefinedCategory.TRAVEL -> R.string.category_travel
        PredefinedCategory.SAVINGS -> R.string.category_savings
        PredefinedCategory.SALARY -> R.string.category_salary
        PredefinedCategory.RENT -> R.string.category_sub_rent
        PredefinedCategory.HOME_REPAIRS -> R.string.category_sub_home_repairs
        PredefinedCategory.SUPERMARKET -> R.string.category_sub_supermarket
        PredefinedCategory.FRESH_FOOD -> R.string.category_sub_fresh_food
        PredefinedCategory.RESTAURANTS -> R.string.category_sub_restaurants
        PredefinedCategory.COFFEE -> R.string.category_sub_coffee
        PredefinedCategory.FUEL -> R.string.category_sub_fuel
        PredefinedCategory.PUBLIC_TRANSPORT -> R.string.category_sub_public_transport
        PredefinedCategory.PARKING -> R.string.category_sub_parking
        PredefinedCategory.PHARMACY -> R.string.category_sub_pharmacy
        PredefinedCategory.DOCTOR -> R.string.category_sub_doctor
        PredefinedCategory.CAR_INSURANCE -> R.string.category_sub_car_insurance
        PredefinedCategory.HOME_INSURANCE -> R.string.category_sub_home_insurance
        PredefinedCategory.ELECTRICITY -> R.string.category_sub_electricity
        PredefinedCategory.WATER -> R.string.category_sub_water
        PredefinedCategory.INTERNET -> R.string.category_sub_internet
        PredefinedCategory.STREAMING -> R.string.category_sub_streaming
        PredefinedCategory.SOFTWARE -> R.string.category_sub_software
        PredefinedCategory.CLOTHING -> R.string.category_sub_clothing
        PredefinedCategory.ELECTRONICS -> R.string.category_sub_electronics
        PredefinedCategory.SPORT -> R.string.category_sub_sport
        PredefinedCategory.CINEMA -> R.string.category_sub_cinema
        PredefinedCategory.BOOKS -> R.string.category_sub_books
        PredefinedCategory.COURSES -> R.string.category_sub_courses
        PredefinedCategory.ACCOMMODATION -> R.string.category_sub_accommodation
        PredefinedCategory.FLIGHTS -> R.string.category_sub_flights
        PredefinedCategory.EMERGENCY_FUND -> R.string.category_sub_emergency_fund
        PredefinedCategory.INVESTMENTS -> R.string.category_sub_investments
        PredefinedCategory.REGULAR_PAY -> R.string.category_sub_regular_pay
        PredefinedCategory.BONUS -> R.string.category_sub_bonus
    }

internal fun CategoryIcon.labelResource(): Int =
    when (this) {
        CategoryIcon.OTHER -> R.string.category_other
        CategoryIcon.HOME -> R.string.category_icon_home
        CategoryIcon.GROCERIES -> R.string.category_icon_groceries
        CategoryIcon.DINING -> R.string.category_icon_dining
        CategoryIcon.TRANSPORT -> R.string.category_icon_transport
        CategoryIcon.HEALTH -> R.string.category_icon_health
        CategoryIcon.INSURANCE -> R.string.category_icon_insurance
        CategoryIcon.UTILITIES -> R.string.category_icon_utilities
        CategoryIcon.SUBSCRIPTIONS -> R.string.category_icon_subscriptions
        CategoryIcon.SHOPPING -> R.string.category_icon_shopping
        CategoryIcon.LEISURE -> R.string.category_icon_leisure
        CategoryIcon.EDUCATION -> R.string.category_icon_education
        CategoryIcon.TRAVEL -> R.string.category_icon_travel
        CategoryIcon.SAVINGS -> R.string.category_icon_savings
        CategoryIcon.SALARY -> R.string.category_icon_salary
        CategoryIcon.WORK -> R.string.category_icon_work
        CategoryIcon.GIFTS -> R.string.category_icon_gifts
        CategoryIcon.PETS -> R.string.category_icon_pets
        CategoryIcon.CHILDCARE -> R.string.category_icon_childcare
        CategoryIcon.RENT -> R.string.category_icon_extra_rent
        CategoryIcon.HOME_REPAIRS -> R.string.category_icon_extra_home_repairs
        CategoryIcon.SUPERMARKET -> R.string.category_icon_extra_supermarket
        CategoryIcon.FRESH_FOOD -> R.string.category_icon_extra_fresh_food
        CategoryIcon.COFFEE -> R.string.category_icon_extra_coffee
        CategoryIcon.FUEL -> R.string.category_icon_extra_fuel
        CategoryIcon.PUBLIC_TRANSPORT -> R.string.category_icon_extra_public_transport
        CategoryIcon.PARKING -> R.string.category_icon_extra_parking
        CategoryIcon.PHARMACY -> R.string.category_icon_extra_pharmacy
        CategoryIcon.WATER -> R.string.category_icon_extra_water
        CategoryIcon.INTERNET -> R.string.category_icon_extra_internet
        CategoryIcon.STREAMING -> R.string.category_icon_extra_streaming
        CategoryIcon.SOFTWARE -> R.string.category_icon_extra_software
        CategoryIcon.CLOTHING -> R.string.category_icon_extra_clothing
        CategoryIcon.ELECTRONICS -> R.string.category_icon_extra_electronics
        CategoryIcon.SPORT -> R.string.category_icon_extra_sport
        CategoryIcon.BOOKS -> R.string.category_icon_extra_books
        CategoryIcon.ACCOMMODATION -> R.string.category_icon_extra_accommodation
        CategoryIcon.INVESTMENTS -> R.string.category_icon_extra_investments
        CategoryIcon.BIKE -> R.string.category_icon_extra_bike
        CategoryIcon.MUSIC -> R.string.category_icon_extra_music
        CategoryIcon.PHONE -> R.string.category_icon_extra_phone
    }

internal fun CategoryIcon.imageVector(): ImageVector =
    when (this) {
        CategoryIcon.OTHER -> Icons.Rounded.Category
        CategoryIcon.HOME -> Icons.Rounded.Home
        CategoryIcon.GROCERIES -> Icons.Rounded.ShoppingCart
        CategoryIcon.DINING -> Icons.Rounded.Restaurant
        CategoryIcon.TRANSPORT -> Icons.Rounded.DirectionsCar
        CategoryIcon.HEALTH -> Icons.Rounded.MedicalServices
        CategoryIcon.INSURANCE -> Icons.Rounded.Shield
        CategoryIcon.UTILITIES -> Icons.Rounded.Bolt
        CategoryIcon.SUBSCRIPTIONS -> Icons.Rounded.Subscriptions
        CategoryIcon.SHOPPING -> Icons.Rounded.ShoppingBag
        CategoryIcon.LEISURE -> Icons.Rounded.SportsEsports
        CategoryIcon.EDUCATION -> Icons.Rounded.School
        CategoryIcon.TRAVEL -> Icons.Rounded.Flight
        CategoryIcon.SAVINGS -> Icons.Rounded.Savings
        CategoryIcon.SALARY -> Icons.Rounded.Payments
        CategoryIcon.WORK -> Icons.Rounded.Work
        CategoryIcon.GIFTS -> Icons.Rounded.Redeem
        CategoryIcon.PETS -> Icons.Rounded.Pets
        CategoryIcon.CHILDCARE -> Icons.Rounded.ChildCare
        CategoryIcon.RENT -> Icons.Rounded.Apartment
        CategoryIcon.HOME_REPAIRS -> Icons.Rounded.Build
        CategoryIcon.SUPERMARKET -> Icons.Rounded.LocalGroceryStore
        CategoryIcon.FRESH_FOOD -> Icons.Rounded.SetMeal
        CategoryIcon.COFFEE -> Icons.Rounded.LocalCafe
        CategoryIcon.FUEL -> Icons.Rounded.LocalGasStation
        CategoryIcon.PUBLIC_TRANSPORT -> Icons.Rounded.Train
        CategoryIcon.PARKING -> Icons.Rounded.LocalParking
        CategoryIcon.PHARMACY -> Icons.Rounded.LocalPharmacy
        CategoryIcon.WATER -> Icons.Rounded.WaterDrop
        CategoryIcon.INTERNET -> Icons.Rounded.Wifi
        CategoryIcon.STREAMING -> Icons.Rounded.Movie
        CategoryIcon.SOFTWARE -> Icons.Rounded.Computer
        CategoryIcon.CLOTHING -> Icons.Rounded.Checkroom
        CategoryIcon.ELECTRONICS -> Icons.Rounded.Devices
        CategoryIcon.SPORT -> Icons.Rounded.FitnessCenter
        CategoryIcon.BOOKS -> Icons.Rounded.MenuBook
        CategoryIcon.ACCOMMODATION -> Icons.Rounded.Hotel
        CategoryIcon.INVESTMENTS -> Icons.Rounded.ShowChart
        CategoryIcon.BIKE -> Icons.Rounded.DirectionsBike
        CategoryIcon.MUSIC -> Icons.Rounded.MusicNote
        CategoryIcon.PHONE -> Icons.Rounded.PhoneAndroid
    }
