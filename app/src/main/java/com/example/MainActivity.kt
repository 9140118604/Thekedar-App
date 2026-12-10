package com.example

// Trigger re-deploy to clear MTaaS Tools screen
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.UserSessionManager
import com.example.data.repository.ContractorRepository
import com.example.ui.auth.AuthManager
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.ProfileScreen
import com.example.ui.auth.SubscriptionScreen
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.sites.SitesScreen
import com.example.ui.sites.SiteFormScreen
import com.example.ui.sites.SiteDetailsScreen
import com.example.ui.payments.PaymentFormScreen
import com.example.ui.laborers.LaborersScreen
import com.example.ui.laborers.LaborerFormScreen
import com.example.ui.laborers.LaborerDetailsScreen
import com.example.ui.laborers.LabourChargesScreen
import com.example.ui.laborers.LaborerLedgerScreen
import com.example.ui.attendance.AttendanceScreen
import com.example.ui.attendance.AttendanceModuleScreen
import com.example.ui.navigation.Screen
import com.example.ui.theme.ThekedaarTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ThekedaarTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val credentialManager = remember { CredentialManager.create(context) }
    val repository = remember { ContractorRepository(context) }
    
    // Check initial Firebase auth user and session state
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    val hasLocalSession = remember { UserSessionManager.isLoggedIn(context) }
    // If local session exists or Firebase user might be restoring, start in checking state
    var isCheckingAuth by remember { mutableStateOf(currentUser == null && hasLocalSession) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                UserSessionManager.saveSession(
                    context,
                    auth.currentUser!!.uid,
                    auth.currentUser!!.email,
                    auth.currentUser!!.displayName
                )
                isCheckingAuth = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null && hasLocalSession) {
            AuthManager.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    isCheckingAuth = false
                },
                onUnauthenticated = {
                    scope.launch {
                        // Increase delay to give Firebase more time to restore session from disk
                        delay(2500)
                        val fbUser = Firebase.auth.currentUser
                        if (fbUser != null) {
                            currentUser = fbUser
                        } else {
                            // Do NOT clear the session flag here. 
                            // If auto-sign-in failed, just show the login screen.
                            // The user might have a valid session that just couldn't be restored silently.
                            // We only clear on explicit sign out.
                        }
                        isCheckingAuth = false
                    }
                },
                scope = scope
            )
        } else {
            // Wait a small bit to see if Firebase restores immediately
            delay(500)
            currentUser = Firebase.auth.currentUser
            isCheckingAuth = false
        }
    }

    if (isCheckingAuth) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_thekedaar_logo),
                        contentDescription = "Thekedaar Logo",
                        modifier = Modifier
                            .size(90.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Thekedaar",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "ठेकेदारों के लिए डिजिटल हिसाब-किताब",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "लॉगिन सत्र लोड हो रहा है...",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    } else if (currentUser == null) {
        AuthScreen(onAuthSuccess = {
            currentUser = Firebase.auth.currentUser
            isCheckingAuth = false
        })
    } else {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            NavHost(navController = navController, startDestination = Screen.Dashboard.route) {
                composable(Screen.Dashboard.route) {
                DashboardScreen(
                    repository = repository,
                    userName = currentUser?.displayName ?: "User",
                    userEmail = currentUser?.email ?: "",
                    userPhotoUrl = currentUser?.photoUrl?.toString(),
                    onNavigateToSites = { navController.navigate(Screen.Sites.route) },
                    onNavigateToLaborers = { navController.navigate(Screen.Laborers.route) },
                    onNavigateToAttendanceModule = { navController.navigate(Screen.AttendanceModule.route) },
                    onNavigateToLabourCharges = { navController.navigate(Screen.LabourCharges.route) },
                    onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                    onNavigateToSubscription = { navController.navigate(Screen.Subscription.route) },
                    onSignOut = {
                        AuthManager.signOut(context, credentialManager, {
                            currentUser = null
                        }, scope)
                    }
                )
            }
            composable(Screen.Subscription.route) {
                SubscriptionScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Profile.route) {
                ProfileScreen(
                    userName = currentUser?.displayName ?: "User",
                    userEmail = currentUser?.email ?: "",
                    userPhotoUrl = currentUser?.photoUrl?.toString(),
                    onBack = { navController.popBackStack() },
                    onUpdateProfile = { name, photoUri ->
                        scope.launch {
                            val success = AuthManager.updateProfile(context, name, photoUri)
                            if (success) {
                                // Force state update by re-fetching user
                                currentUser = Firebase.auth.currentUser
                                Toast.makeText(context, "प्रोफाइल अपडेट हो गई है!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "अपडेट विफल रहा!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onSignOut = {
                        AuthManager.signOut(context, credentialManager, {
                            currentUser = null
                        }, scope)
                    }
                )
            }
            composable(Screen.Sites.route) {
                SitesScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() },
                    onAddSite = { navController.navigate(Screen.AddSite.route) },
                    onSiteClick = { siteId -> 
                        navController.navigate(Screen.SiteDetails.createRoute(siteId)) 
                    }
                )
            }
            composable(Screen.AddSite.route) {
                SiteFormScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = Screen.EditSite.route,
                arguments = listOf(navArgument("siteId") { type = NavType.StringType })
            ) { backStackEntry ->
                val siteId = backStackEntry.arguments?.getString("siteId") ?: ""
                SiteFormScreen(
                    repository = repository,
                    siteId = siteId,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = Screen.SiteDetails.route,
                arguments = listOf(navArgument("siteId") { type = NavType.StringType })
            ) { backStackEntry ->
                val siteId = backStackEntry.arguments?.getString("siteId") ?: ""
                SiteDetailsScreen(
                    repository = repository,
                    siteId = siteId,
                    onBack = { navController.popBackStack() },
                    onAddPayment = { id -> navController.navigate(Screen.PaymentForm.createRoute("INCOME", id)) },
                    onEditSite = { id -> navController.navigate(Screen.EditSite.createRoute(id)) }
                )
            }
            composable(
                route = Screen.PaymentForm.route,
                arguments = listOf(
                    navArgument("type") { type = NavType.StringType },
                    navArgument("siteId") { type = NavType.StringType },
                    navArgument("laborerId") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val type = backStackEntry.arguments?.getString("type") ?: "INCOME"
                val siteId = backStackEntry.arguments?.getString("siteId") ?: "none"
                val laborerId = backStackEntry.arguments?.getString("laborerId") ?: "none"
                PaymentFormScreen(
                    repository = repository,
                    siteId = if (siteId == "none") null else siteId,
                    laborerId = if (laborerId == "none") null else laborerId,
                    initialType = type,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Laborers.route) {
                LaborersScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() },
                    onAddLaborer = { navController.navigate(Screen.AddLaborer.route) },
                    onLaborerClick = { id -> navController.navigate(Screen.LaborerDetails.createRoute(id)) }
                )
            }
            composable(Screen.AddLaborer.route) {
                LaborerFormScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = Screen.EditLaborer.route,
                arguments = listOf(navArgument("laborerId") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("laborerId") ?: ""
                LaborerFormScreen(
                    repository = repository,
                    laborerId = id,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = Screen.LaborerDetails.route,
                arguments = listOf(navArgument("laborerId") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id") ?: backStackEntry.arguments?.getString("laborerId") ?: ""
                LaborerDetailsScreen(
                    repository = repository,
                    laborerId = id,
                    onBack = { navController.popBackStack() },
                    onEditLaborer = { lid -> navController.navigate(Screen.EditLaborer.createRoute(lid)) },
                    onPayLaborer = { lid -> navController.navigate(Screen.PaymentForm.createRoute("EXPENSE", "none", lid)) }
                )
            }
            composable(Screen.AttendanceModule.route) {
                AttendanceModuleScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() },
                    onSiteSelected = { siteId ->
                        navController.navigate(Screen.AttendanceDetail.createRoute(siteId))
                    }
                )
            }
            composable(
                route = Screen.AttendanceDetail.route,
                arguments = listOf(navArgument("siteId") { type = NavType.StringType })
            ) { backStackEntry ->
                val siteId = backStackEntry.arguments?.getString("siteId") ?: ""
                AttendanceScreen(
                    repository = repository,
                    siteId = siteId,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.LabourCharges.route) {
                LabourChargesScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() },
                    onPayLaborer = { lid -> navController.navigate(Screen.PaymentForm.createRoute("EXPENSE", "none", lid)) },
                    onLaborerClick = { lid -> navController.navigate(Screen.LaborerLedger.createRoute(lid)) }
                )
            }
            composable(
                route = Screen.LaborerLedger.route,
                arguments = listOf(navArgument("laborerId") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("laborerId") ?: ""
                LaborerLedgerScreen(
                    repository = repository,
                    laborerId = id,
                    onBack = { navController.popBackStack() },
                    onPay = { lid -> navController.navigate(Screen.PaymentForm.createRoute("EXPENSE", "none", lid)) }
                )
            }
        }
    }
}
}

