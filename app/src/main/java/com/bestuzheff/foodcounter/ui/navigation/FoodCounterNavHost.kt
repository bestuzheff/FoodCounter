package com.bestuzheff.foodcounter.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bestuzheff.foodcounter.domain.model.AppSettings
import com.bestuzheff.foodcounter.domain.model.MealType
import com.bestuzheff.foodcounter.ui.diary.DiaryScreen
import com.bestuzheff.foodcounter.ui.onboarding.OnboardingScreen
import com.bestuzheff.foodcounter.ui.product.ProductFormScreen
import com.bestuzheff.foodcounter.ui.scanner.ScannerScreen
import com.bestuzheff.foodcounter.ui.search.SearchScreen
import com.bestuzheff.foodcounter.ui.settings.SettingsScreen
import java.time.LocalDate
import java.time.LocalTime

object Routes {
    const val ONBOARDING = "onboarding"
    const val DIARY = "diary"
    const val SETTINGS = "settings"
    const val SCANNER = "scanner?date={date}&meal={meal}"
    const val SEARCH = "search?date={date}&meal={meal}"
    const val PRODUCT_FORM =
        "product_form?productId={productId}&barcode={barcode}&date={date}&meal={meal}&name={name}"

    fun scanner(date: LocalDate, meal: MealType? = null): String =
        "scanner?date=${date.toEpochDay()}&meal=${meal?.name.orEmpty()}"

    fun search(date: LocalDate, meal: MealType): String =
        "search?date=${date.toEpochDay()}&meal=${meal.name}"

    fun productForm(
        productId: Long = 0L,
        barcode: String? = null,
        date: LocalDate? = null,
        meal: MealType? = null,
        name: String? = null,
    ): String = buildString {
        append("product_form?productId=").append(productId)
        append("&barcode=").append(Uri.encode(barcode.orEmpty()))
        append("&date=").append(date?.toEpochDay() ?: 0L)
        append("&meal=").append(meal?.name.orEmpty())
        append("&name=").append(Uri.encode(name.orEmpty()))
    }
}

@Composable
fun FoodCounterNavHost(settings: AppSettings) {
    val navController = rememberNavController()
    val startDestination = remember {
        if (settings.onboardingDone) Routes.DIARY else Routes.ONBOARDING
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
    ) {
        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                onDone = {
                    navController.navigate(Routes.DIARY) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.DIARY) {
            DiaryScreen(
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onScan = { date -> navController.navigate(Routes.scanner(date)) },
                onAdd = { date, meal -> navController.navigate(Routes.search(date, meal)) },
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = Routes.SCANNER,
            arguments = listOf(
                navArgument("date") {
                    type = NavType.LongType
                    defaultValue = LocalDate.now().toEpochDay()
                },
                navArgument("meal") {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { entry ->
            val date = entry.arguments?.getLong("date")?.let(LocalDate::ofEpochDay)
                ?: LocalDate.now()
            val meal = entry.arguments?.getString("meal")
                ?.takeIf { it.isNotBlank() }
                ?.let(MealType::fromStorage)
                ?: MealType.forTime(LocalTime.now())

            ScannerScreen(
                date = date,
                initialMeal = meal,
                onBack = { navController.popBackStack() },
                onManualCreate = { barcode ->
                    navController.navigate(
                        Routes.productForm(
                            barcode = barcode,
                            date = date,
                            meal = meal,
                        )
                    )
                },
                onEditProduct = { productId ->
                    navController.navigate(Routes.productForm(productId = productId))
                },
                onSaved = { navController.popBackToDiary() },
            )
        }

        composable(
            route = Routes.SEARCH,
            arguments = listOf(
                navArgument("date") {
                    type = NavType.LongType
                    defaultValue = LocalDate.now().toEpochDay()
                },
                navArgument("meal") {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { entry ->
            val date = entry.arguments?.getLong("date")?.let(LocalDate::ofEpochDay)
                ?: LocalDate.now()
            val meal = entry.arguments?.getString("meal")
                ?.takeIf { it.isNotBlank() }
                ?.let(MealType::fromStorage)
                ?: MealType.forTime(LocalTime.now())

            SearchScreen(
                date = date,
                initialMeal = meal,
                onBack = { navController.popBackStack() },
                onManualCreate = { name ->
                    navController.navigate(
                        Routes.productForm(
                            date = date,
                            meal = meal,
                            name = name.takeIf { it.isNotBlank() },
                        )
                    )
                },
                onEditProduct = { productId ->
                    navController.navigate(Routes.productForm(productId = productId))
                },
                onSaved = { navController.popBackToDiary() },
            )
        }

        composable(
            route = Routes.PRODUCT_FORM,
            arguments = listOf(
                navArgument("productId") {
                    type = NavType.LongType
                    defaultValue = 0L
                },
                navArgument("barcode") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("date") {
                    type = NavType.LongType
                    defaultValue = 0L
                },
                navArgument("meal") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("name") {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { entry ->
            val dateEpochDay = entry.arguments?.getLong("date") ?: 0L
            val addedToDiary = dateEpochDay > 0L
            val finish: () -> Unit = {
                if (addedToDiary) {
                    navController.popBackToDiary()
                } else {
                    navController.popBackStack()
                }
            }
            ProductFormScreen(
                onBack = { navController.popBackStack() },
                onSaved = finish,
                onDeleted = finish,
            )
        }
    }
}

private fun NavHostController.popBackToDiary() {
    if (!popBackStack(Routes.DIARY, inclusive = false)) {
        popBackStack()
    }
}
