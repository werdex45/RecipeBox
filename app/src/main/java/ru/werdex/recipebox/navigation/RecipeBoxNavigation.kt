package ru.werdex.recipebox.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.border
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import ru.werdex.recipebox.R
import ru.werdex.recipebox.domain.model.CookingNavigationMode
import ru.werdex.recipebox.domain.model.ThemeMode
import ru.werdex.recipebox.presentation.AppViewModelProvider
import ru.werdex.recipebox.presentation.browse.PantryRoute
import ru.werdex.recipebox.presentation.browse.RecipeSearchRoute
import ru.werdex.recipebox.presentation.browse.RecipeSearchViewModel
import ru.werdex.recipebox.presentation.recipe.FavoritesRoute
import ru.werdex.recipebox.presentation.recipe.ActiveTimersRoute
import ru.werdex.recipebox.presentation.recipe.ActiveTimersShortcut
import ru.werdex.recipebox.presentation.recipe.ActiveTimersViewModel
import ru.werdex.recipebox.presentation.recipe.CookingRoute
import ru.werdex.recipebox.presentation.recipe.RecipeDetailsRoute
import ru.werdex.recipebox.presentation.recipe.RecipeDetailsViewModel
import ru.werdex.recipebox.presentation.settings.AllergenSettingsRoute
import ru.werdex.recipebox.ui.components.BrowseBackground
import ru.werdex.recipebox.ui.components.browseRim
import ru.werdex.recipebox.ui.components.captureDockBackdrop
import ru.werdex.recipebox.ui.components.rememberDockBackdrop
import ru.werdex.recipebox.ui.theme.RecipeBoxPill
import ru.werdex.recipebox.ui.theme.Spacing

@Serializable internal data object Search
@Serializable internal data object Pantry
@Serializable internal data object Favorites
@Serializable internal data object Settings
@Serializable internal data object Allergens
@Serializable internal data object About
@Serializable internal data object ActiveTimers
@Serializable internal data class RecipeDetails(val id: Int)
@Serializable internal data class Cooking(val id: Int, val stepNumber: Int? = null)

internal enum class MainTab(val route: Any, @param:StringRes val title: Int, @param:DrawableRes val icon: Int) {
    SEARCH(Search, R.string.section_search, R.drawable.ic_search),
    PANTRY(Pantry, R.string.section_pantry, R.drawable.ic_pantry),
    FAVORITES(Favorites, R.string.section_favorites, R.drawable.ic_favorite_outline)
}

private val NavDestination.mainTab: MainTab?
    get() = MainTab.entries.firstOrNull { hasRoute(it.route::class) }

private val AnimatedContentTransitionScope<NavBackStackEntry>.isMainTabSwitch: Boolean
    get() = initialState.destination.mainTab != null && targetState.destination.mainTab != null

private fun AnimatedContentTransitionScope<NavBackStackEntry>.tabEnter() =
    if (isMainTabSwitch) fadeIn(tween(125)) else null

private fun AnimatedContentTransitionScope<NavBackStackEntry>.tabExit() =
    if (isMainTabSwitch) fadeOut(tween(125)) else null

@Composable
internal fun RecipeBoxNavigation(
    recipesReady: Boolean,
    themeMode: ThemeMode,
    onThemeChange: suspend (ThemeMode) -> Unit,
    cookingNavigation: CookingNavigationMode,
    onCookingNavigationChange: suspend (CookingNavigationMode) -> Unit,
    pendingTimerStep: Cooking?,
    onTimerStepOpened: (Cooking) -> Unit
) {
    val searchModel: RecipeSearchViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val timersModel: ActiveTimersViewModel = viewModel(factory = AppViewModelProvider.Factory)
    LaunchedEffect(recipesReady) { searchModel.setRecipesReady(recipesReady) }
    val navController = rememberNavController()
    val backdrop = rememberDockBackdrop()
    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    val selectedTab = destination?.mainTab
    val title = when {
        destination?.hasRoute<Settings>() == true -> null
        destination?.hasRoute<Allergens>() == true -> R.string.settings_allergens
        destination?.hasRoute<About>() == true -> R.string.section_about
        destination?.hasRoute<ActiveTimers>() == true -> R.string.timers_title
        destination?.hasRoute<RecipeDetails>() == true -> R.string.recipe_details
        destination?.hasRoute<Cooking>() == true -> R.string.cooking_title
        else -> selectedTab?.title ?: R.string.section_search
    }

    fun openTimerStep(target: Cooking) {
        val current = navController.currentBackStackEntry
        if (current?.destination?.hasRoute<Cooking>() == true && current.toRoute<Cooking>().id == target.id) {
            navController.popBackStack()
        }
        val details = RecipeDetails(target.id)
        val previous = navController.currentBackStackEntry
        if (previous?.destination?.hasRoute<RecipeDetails>() != true || previous.toRoute<RecipeDetails>() != details) {
            navController.navigate(details)
        }
        navController.navigate(target)
    }

    val graphReady = destination != null
    LaunchedEffect(pendingTimerStep, recipesReady, graphReady) {
        if (pendingTimerStep != null && recipesReady && graphReady) {
            openTimerStep(pendingTimerStep)
            onTimerStepOpened(pendingTimerStep)
        }
    }

    val timerShortcut: @Composable () -> Unit = {
        val count by timersModel.count.collectAsStateWithLifecycle(initialValue = 0)
        ActiveTimersShortcut(count) { navController.navigate(ActiveTimers) { launchSingleTop = true } }
    }

    fun openTab(tab: MainTab): MainTab? {
        val current = navController.currentDestination?.mainTab
        if (tab == current) return current
        if (tab == MainTab.SEARCH) {
            // Search is already at the bottom of the stack. Restoring it can replay a saved tab.
            if (!navController.popBackStack<Search>(inclusive = false, saveState = true)) {
                navController.navigate(Search) { launchSingleTop = true }
            }
        } else {
            navController.navigate(tab.route) {
                popUpTo<Search> { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        return navController.currentDestination?.mainTab
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            if (destination != null && selectedTab == null) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Spacing.extraLarge)
                        .padding(top = Spacing.small, bottom = Spacing.medium),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.large),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { navController.navigateUp() },
                        modifier = Modifier.size(48.dp).clip(RecipeBoxPill)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.74f))
                            .border(1.dp, browseRim(), RecipeBoxPill)
                    ) {
                        Icon(painterResource(R.drawable.ic_back), stringResource(R.string.action_back))
                    }
                    Box(Modifier.weight(1f)) {
                        if (title != null) {
                            Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (destination.hasRoute<RecipeDetails>() || destination.hasRoute<Cooking>()) timerShortcut()
                }
            }
        },
        bottomBar = {
            if (selectedTab != null) {
                MainTabBar(selectedTab, backdrop, ::openTab)
            }
        }
    ) { padding ->
        val direction = LocalLayoutDirection.current
        val bottomInset = padding.calculateBottomPadding()
        BrowseBackground(
            Modifier.fillMaxSize().captureDockBackdrop(if (selectedTab == null) null else backdrop)
        ) {
            NavHost(
                navController = navController,
                startDestination = Search,
                modifier = Modifier.fillMaxSize().padding(
                    start = padding.calculateStartPadding(direction),
                    top = padding.calculateTopPadding(),
                    end = padding.calculateEndPadding(direction),
                    bottom = if (selectedTab == null) bottomInset else 0.dp
                )
            ) {
                composable<Search>(enterTransition = { tabEnter() }, exitTransition = { tabExit() }) {
                    RecipeSearchRoute(
                        model = searchModel,
                        dockInset = bottomInset,
                        onOpenPantry = { openTab(MainTab.PANTRY) },
                        onOpenSettings = { navController.navigate(Settings) { launchSingleTop = true } },
                        onOpenAllergens = { navController.navigate(Allergens) { launchSingleTop = true } },
                        onOpenRecipe = { id -> navController.navigate(RecipeDetails(id)) { launchSingleTop = true } },
                        timerShortcut = timerShortcut
                    )
                }
                composable<Pantry>(enterTransition = { tabEnter() }, exitTransition = { tabExit() }) {
                    PantryRoute(dockInset = bottomInset, recipesReady = recipesReady, timerShortcut = timerShortcut) {
                        searchModel.showPantryMatches()
                        openTab(MainTab.SEARCH)
                    }
                }
                composable<Favorites>(enterTransition = { tabEnter() }, exitTransition = { tabExit() }) {
                    FavoritesRoute(dockInset = bottomInset, timerShortcut = timerShortcut) { id ->
                        navController.navigate(RecipeDetails(id)) { launchSingleTop = true }
                    }
                }
                composable<Settings> {
                    SettingsMenu(
                        themeMode = themeMode,
                        onThemeChange = onThemeChange,
                        cookingNavigation = cookingNavigation,
                        onCookingNavigationChange = onCookingNavigationChange,
                        onAllergens = { navController.navigate(Allergens) { launchSingleTop = true } },
                        onAbout = { navController.navigate(About) { launchSingleTop = true } }
                    )
                }
                composable<Allergens> { AllergenSettingsRoute(onSaved = { navController.popBackStack() }) }
                composable<About> { AboutScreen() }
                composable<ActiveTimers> {
                    ActiveTimersRoute(timersModel) { timer -> openTimerStep(Cooking(timer.recipeId, timer.stepNumber)) }
                }
                composable<RecipeDetails> { entry ->
                    val id = entry.toRoute<RecipeDetails>().id
                    RecipeDetailsRoute(
                        onBack = { navController.navigateUp() },
                        onStartCooking = { navController.navigate(Cooking(id)) { launchSingleTop = true } }
                    )
                }
                composable<Cooking> { entry ->
                    val route = entry.toRoute<Cooking>()
                    val recipeEntry = remember(entry) { navController.getBackStackEntry(RecipeDetails(route.id)) }
                    val model: RecipeDetailsViewModel = viewModel(
                        viewModelStoreOwner = recipeEntry,
                        factory = AppViewModelProvider.Factory
                    )
                    CookingRoute(model, route.stepNumber, cookingNavigation, onFinish = { navController.navigateUp() })
                }
            }
        }
    }
}

