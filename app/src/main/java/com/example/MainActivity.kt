package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.MainViewModel
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuotationEditorScreen
import com.example.ui.screens.QuotationPreviewScreen
import com.example.ui.screens.QuotesDashboardScreen
import com.example.ui.theme.MeroQuotationTheme

private const val ROUTE_QUOTES = "quotes"
private const val ROUTE_CUSTOMERS = "customers"
private const val ROUTE_CATALOG = "catalog"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_EDITOR = "editor"
private const val ROUTE_PREVIEW = "preview/{quoteId}"

private data class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val TOP_TABS = listOf(
    TopTab(ROUTE_QUOTES, "Quotes", Icons.Filled.Description, Icons.Outlined.Description),
    TopTab(ROUTE_CUSTOMERS, "Customers", Icons.Filled.People, Icons.Outlined.People),
    TopTab(ROUTE_CATALOG, "Catalog", Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
    TopTab(ROUTE_PROFILE, "Profile", Icons.Filled.Business, Icons.Outlined.Business),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            val profile by vm.companyProfile.collectAsStateWithLifecycle()

            MeroQuotationTheme(themeMode = profile.themeMode) {
                MeroQuotationApp(vm = vm)
            }
        }
    }
}

@Composable
private fun MeroQuotationApp(vm: MainViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val profile by vm.companyProfile.collectAsStateWithLifecycle()
    val quotations by vm.quotations.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val catalogItems by vm.catalogItems.collectAsStateWithLifecycle()
    val editorState by vm.editorState.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showChrome = currentRoute in TOP_TABS.map { it.route }

    LaunchedEffect(Unit) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (currentRoute == ROUTE_QUOTES) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            vm.startNewQuotation()
                            navController.navigate(ROUTE_EDITOR)
                        },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text("New Quote") },
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.testTag("fab_new_quote"),
                    )
                }
            },
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                        TOP_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ) {
                        TOP_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_QUOTES,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(ROUTE_QUOTES) {
                        QuotesDashboardScreen(
                            quotations = quotations,
                            profile = profile,
                            onCreateNew = {
                                vm.startNewQuotation()
                                navController.navigate(ROUTE_EDITOR)
                            },
                            onOpenPreview = { id ->
                                navController.navigate("preview/$id")
                            },
                            onEditQuotation = { qwi ->
                                vm.loadQuotationForEdit(qwi)
                                navController.navigate(ROUTE_EDITOR)
                            },
                            onDuplicateQuotation = { qwi ->
                                vm.duplicateQuotation(qwi)
                            },
                            onDeleteQuotation = { id -> vm.deleteQuotation(id) },
                            onUpdateStatus = { id, status -> vm.updateQuotationStatus(id, status) },
                            onOpenProfileSetup = { navigateTopTab(ROUTE_PROFILE) },
                        )
                    }

                    composable(ROUTE_CUSTOMERS) {
                        CustomersScreen(
                            customers = customers,
                            onSaveCustomer = { vm.saveCustomer(it) },
                            onDeleteCustomer = { vm.deleteCustomer(it) },
                            onCreateQuoteForCustomer = { cust ->
                                vm.startNewQuotation(prefillCustomer = cust)
                                navController.navigate(ROUTE_EDITOR)
                            },
                        )
                    }

                    composable(ROUTE_CATALOG) {
                        CatalogScreen(
                            items = catalogItems,
                            profile = profile,
                            onSaveItem = { vm.saveCatalogItem(it) },
                            onDeleteItem = { vm.deleteCatalogItem(it) },
                        )
                    }

                    composable(ROUTE_PROFILE) {
                        ProfileScreen(
                            profile = profile,
                            onSaveProfile = { vm.saveCompanyProfile(it) },
                            onUpdateThemeMode = { vm.updateThemeMode(it) },
                            onPickLogo = { uri -> vm.saveLogoFromUri(context, uri) },
                            onRemoveLogo = { vm.removeLogo() },
                            onExportBackup = { uri -> vm.exportBackupToUri(context, uri) },
                            onImportBackup = { uri, replace -> vm.importBackupFromUri(context, uri, replace) },
                        )
                    }

                    composable(ROUTE_EDITOR) {
                        QuotationEditorScreen(
                            state = editorState,
                            profile = profile,
                            customers = customers,
                            catalogItems = catalogItems,
                            onUpdateState = { vm.updateEditor(it) },
                            onSelectCustomer = { vm.selectCustomerInEditor(it) },
                            onSaveCustomerToDirectory = { vm.saveEditorCustomerToDirectory() },
                            onAddLineItem = { vm.addLineItem(it) },
                            onUpdateLineItem = { id, fn -> vm.updateLineItem(id, fn) },
                            onRemoveLineItem = { vm.removeLineItem(it) },
                            onSave = { openPreview ->
                                vm.saveCurrentQuotation { savedId ->
                                    if (openPreview) {
                                        navController.navigate("preview/$savedId") {
                                            popUpTo(ROUTE_EDITOR) { inclusive = true }
                                        }
                                    } else {
                                        navController.popBackStack()
                                    }
                                }
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable(
                        route = ROUTE_PREVIEW,
                        arguments = listOf(navArgument("quoteId") { type = NavType.LongType })
                    ) { entry ->
                        val quoteId = entry.arguments?.getLong("quoteId") ?: -1L
                        val target = quotations.firstOrNull { it.quotation.id == quoteId }
                        if (target != null) {
                            QuotationPreviewScreen(
                                qwi = target,
                                profile = profile,
                                onEdit = {
                                    vm.loadQuotationForEdit(target)
                                    navController.navigate(ROUTE_EDITOR)
                                },
                                onUpdateStatus = { st -> vm.updateQuotationStatus(target.quotation.id, st) },
                                onShowMessage = { vm.emitMessage(it) },
                                onBack = { navController.popBackStack() },
                            )
                        } else {
                            LaunchedEffect(quoteId) {
                                if (quotations.isNotEmpty()) navController.popBackStack()
                            }
                        }
                    }
                }
            }
        }
    }
}
