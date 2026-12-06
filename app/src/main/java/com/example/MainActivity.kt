package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.signOut
import com.example.data.repository.GoldLedgerRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ClientsScreen
import com.example.ui.screens.InvoiceDetailScreen
import com.example.ui.screens.InvoiceEditorScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.GoldLedgerTheme
import com.example.ui.viewmodel.GoldLedgerViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_LEDGER = "ledger"
const val ROUTE_NEW_INVOICE = "invoice_editor"
const val ROUTE_CLIENTS = "clients"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_INVOICE_DETAIL = "invoice_detail/{invoiceId}"

private data class TopTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val TOP_TABS = listOf(
    TopTab(ROUTE_LEDGER, R.string.nav_ledger, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    TopTab(ROUTE_NEW_INVOICE, R.string.nav_new_invoice, Icons.Filled.PostAdd, Icons.Outlined.PostAdd),
    TopTab(ROUTE_CLIENTS, R.string.nav_clients, Icons.Filled.People, Icons.Outlined.People),
    TopTab(ROUTE_SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GoldLedgerTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            GoldLedgerShell(
                currentUserId = user.uid,
                currentUserEmail = user.email,
            )
        }
    }
}

@Composable
private fun GoldLedgerShell(
    currentUserId: String,
    currentUserEmail: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: GoldLedgerViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                GoldLedgerViewModel(
                    repository = GoldLedgerRepository(db),
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail,
                )
            }
        }
    )

    val shopProfileState by viewModel.shopProfileState.collectAsStateWithLifecycle()
    val clientsState by viewModel.clientsState.collectAsStateWithLifecycle()
    val taxPresetsState by viewModel.taxPresetsState.collectAsStateWithLifecycle()
    val invoicesState by viewModel.invoicesState.collectAsStateWithLifecycle()
    val filteredInvoices by viewModel.filteredInvoices.collectAsStateWithLifecycle()
    val dailySummary by viewModel.dailySummary.collectAsStateWithLifecycle()
    val selectedDateEpochMs by viewModel.selectedDateEpochMs.collectAsStateWithLifecycle()
    val searchQuery by viewModel.ledgerSearchQuery.collectAsStateWithLifecycle()
    val selectedTypeFilter by viewModel.selectedTypeFilter.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelChrome = currentRoute in TOP_TABS.map { it.route }

    fun navigateToTab(route: String) {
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
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showTopLevelChrome && !useRail) {
                    NavigationBar {
                        TOP_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (tab.route == ROUTE_NEW_INVOICE && currentRoute != ROUTE_NEW_INVOICE) {
                                        viewModel.prepareNewInvoice()
                                    }
                                    navigateToTab(tab.route)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showTopLevelChrome && useRail) {
                    NavigationRail {
                        TOP_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab.route == ROUTE_NEW_INVOICE && currentRoute != ROUTE_NEW_INVOICE) {
                                        viewModel.prepareNewInvoice()
                                    }
                                    navigateToTab(tab.route)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_LEDGER,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(ROUTE_LEDGER) {
                        LedgerScreen(
                            shopProfileState = shopProfileState,
                            invoicesState = invoicesState,
                            filteredInvoices = filteredInvoices,
                            summary = dailySummary,
                            selectedDateEpochMs = selectedDateEpochMs,
                            searchQuery = searchQuery,
                            selectedTypeFilter = selectedTypeFilter,
                            onDateFilterChange = viewModel::setLedgerDateFilter,
                            onSearchChange = viewModel::setLedgerSearchQuery,
                            onTypeFilterChange = viewModel::setTransactionTypeFilter,
                            onNewInvoice = {
                                viewModel.prepareNewInvoice()
                                navigateToTab(ROUTE_NEW_INVOICE)
                            },
                            onOpenInvoice = { invoiceId ->
                                navController.navigate("invoice_detail/$invoiceId")
                            },
                        )
                    }

                    composable(ROUTE_NEW_INVOICE) {
                        InvoiceEditorScreen(
                            draft = draft,
                            shopProfile = (shopProfileState as? UiState.Success)?.data,
                            clients = (clientsState as? UiState.Success)?.data ?: emptyList(),
                            taxPresets = (taxPresetsState as? UiState.Success)?.data ?: emptyList(),
                            isSaving = isSaving,
                            onUpdateDraft = viewModel::updateDraft,
                            onSelectClient = viewModel::selectClientForDraft,
                            onApplyTaxPreset = viewModel::applyTaxPresetToDraft,
                            onSaveInvoice = {
                                viewModel.saveDraftInvoice { savedId ->
                                    navController.navigate("invoice_detail/$savedId") {
                                        popUpTo(ROUTE_LEDGER)
                                    }
                                }
                            },
                        )
                    }

                    composable(ROUTE_CLIENTS) {
                        ClientsScreen(
                            clientsState = clientsState,
                            onSaveClient = viewModel::saveClient,
                            onDeleteClient = viewModel::deleteClient,
                            onBillClient = { client ->
                                viewModel.prepareNewInvoice(preselectedClient = client)
                                navigateToTab(ROUTE_NEW_INVOICE)
                            },
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            userEmail = currentUserEmail,
                            shopProfileState = shopProfileState,
                            taxPresetsState = taxPresetsState,
                            isSaving = isSaving,
                            onSaveShopProfile = viewModel::saveShopProfile,
                            onSaveTaxPreset = viewModel::saveTaxPreset,
                            onDeleteTaxPreset = viewModel::deleteTaxPreset,
                            onSignOut = {
                                signOut(credentialManager = credentialManager, scope = scope)
                            },
                        )
                    }

                    composable(
                        route = ROUTE_INVOICE_DETAIL,
                        arguments = listOf(navArgument("invoiceId") { type = NavType.StringType }),
                    ) { entry ->
                        val invoiceId = entry.arguments?.getString("invoiceId").orEmpty()
                        val allInvoices = (invoicesState as? UiState.Success)?.data ?: emptyList()
                        val invoice = allInvoices.firstOrNull { it.id == invoiceId }

                        InvoiceDetailScreen(
                            invoice = invoice,
                            onBack = { navController.popBackStack() },
                            onEdit = { inv ->
                                viewModel.loadInvoiceIntoDraft(inv)
                                navController.navigate(ROUTE_NEW_INVOICE) {
                                    popUpTo(ROUTE_LEDGER)
                                }
                            },
                            onUpdatePayment = viewModel::updateInvoicePayment,
                            onDelete = { id ->
                                viewModel.deleteInvoice(id) {
                                    navController.popBackStack()
                                }
                            },
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                        )
                    }
                }
            }
        }
    }
}
