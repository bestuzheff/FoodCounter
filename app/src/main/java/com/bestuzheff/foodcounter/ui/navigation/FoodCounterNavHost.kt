package com.bestuzheff.foodcounter.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bestuzheff.foodcounter.domain.model.AppSettings
import com.bestuzheff.foodcounter.domain.model.MealType
import com.bestuzheff.foodcounter.ui.catalog.CatalogScreen
import com.bestuzheff.foodcounter.ui.diary.DiaryScreen
import com.bestuzheff.foodcounter.ui.home.HomeScreen
import com.bestuzheff.foodcounter.ui.onboarding.OnboardingScreen
import com.bestuzheff.foodcounter.ui.product.ProductFormScreen
import com.bestuzheff.foodcounter.ui.scanner.ScannerScreen
import com.bestuzheff.foodcounter.ui.search.SearchScreen
import com.bestuzheff.foodcounter.ui.settings.SettingsScreen
import java.time.LocalDate
import java.time.LocalTime

object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val DIARY = "diary"
    const val CATALOG = "catalog"
    const val SETTINGS = "settings"
    const val SCANNER = "scanner?date={date}&meal={meal}"
    const val CATALOG_SCANNER = "catalog_scanner"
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

private data class BottomTab(
    val route: String,
    val title: String,
    val icon: ImageVector,
)

private val bottomTabs = listOf(
    BottomTab(Routes.HOME, "Главная", Icons.Default.Home),
    BottomTab(Routes.DIARY, "Дневник", Icons.Default.CalendarMonth),
    BottomTab(Routes.CATALOG, "Каталог", Icons.Default.LibraryBooks),
    BottomTab(Routes.SETTINGS, "Настройки", Icons.Default.Settings),
)

private val rootRoutes = bottomTabs.map { it.route }.toSet()

@Composable
fun FoodCounterNavHost(settings: AppSettings) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in rootRoutes
    val startDestination = remember {
        if (settings.onboardingDone) Routes.HOME else Routes.ONBOARDING
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .height(62.dp),
                    windowInsets = WindowInsets(0, 0, 0, 0),
                ) {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navController.navigateToTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.title,
                                    modifier = Modifier.size(22.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                )
                            },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.ONBOARDING) {
                OnboardingScreen(
                    onDone = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                        }
                    },
                )
            }

            composable(Routes.HOME) {
                HomeScreen(
                    onOpenGoals = { navController.navigateToTab(Routes.SETTINGS) },
                    onScan = { date ->
                        navController.navigate(
                            Routes.scanner(date, MealType.forTime(LocalTime.now()))
                        )
                    },
                    onAdd = { date, meal ->
                        navController.navigate(Routes.search(date, meal))
                    },
                )
            }

            composable(Routes.DIARY) {
                DiaryScreen(
                    onScan = { date -> navController.navigate(Routes.scanner(date)) },
                    onAdd = { date, meal -> navController.navigate(Routes.search(date, meal)) },
                )
            }

            composable(Routes.CATALOG) {
                CatalogScreen(
                    onScan = { navController.navigate(Routes.CATALOG_SCANNER) },
                    onCreateManual = { name ->
                        navController.navigate(
                            Routes.productForm(name = name.takeIf { it.isNotBlank() })
                        )
                    },
                    onOpenProduct = { productId ->
                        navController.navigate(Routes.productForm(productId = productId))
                    },
                )
            }

            composable(Routes.CATALOG_SCANNER) {
                ScannerScreen(
                    date = LocalDate.now(),
                    initialMeal = MealType.forTime(LocalTime.now()),
                    catalogMode = true,
                    onBack = { navController.popBackStack() },
                    onManualCreate = { barcode, name ->
                        navController.navigate(
                            Routes.productForm(
                                barcode = barcode,
                                name = name,
                            )
                        ) {
                            popUpTo(Routes.CATALOG_SCANNER) { inclusive = true }
                        }
                    },
                    onEditProduct = { productId ->
                        navController.navigate(Routes.productForm(productId = productId)) {
                            popUpTo(Routes.CATALOG_SCANNER) { inclusive = true }
                        }
                    },
                    onSaved = { navController.popBackToTabRoot() },
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen()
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
                    onManualCreate = { barcode, name ->
                        navController.navigate(
                            Routes.productForm(
                                barcode = barcode,
                                date = date,
                                meal = meal,
                                name = name,
                            )
                        )
                    },
                    onEditProduct = { productId ->
                        navController.navigate(Routes.productForm(productId = productId))
                    },
                    onSaved = { navController.popBackToTabRoot() },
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
                    onSaved = { navController.popBackToTabRoot() },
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
            ) {
                val dateEpochDay = it.arguments?.getLong("date") ?: 0L
                val addedToDiary = dateEpochDay > 0L
                val finish: () -> Unit = {
                    if (addedToDiary) {
                        navController.popBackToTabRoot()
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
}

private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private fun NavHostController.popBackToTabRoot() {
    val root = currentBackStack.value
        .mapNotNull { it.destination.route }
        .lastOrNull { it in rootRoutes }
    if (root != null) {
        popBackStack(root, inclusive = false)
    } else {
        popBackStack()
    }
}
