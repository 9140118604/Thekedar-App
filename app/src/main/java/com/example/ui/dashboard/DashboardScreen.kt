package com.example.ui.dashboard

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Laborer
import com.example.data.model.Site
import com.example.data.model.UserSubscription
import com.example.data.repository.ContractorRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    repository: ContractorRepository,
    userName: String,
    userEmail: String,
    userPhotoUrl: String?,
    onNavigateToSites: () -> Unit,
    onNavigateToLaborers: () -> Unit,
    onNavigateToAttendanceModule: () -> Unit,
    onNavigateToLabourCharges: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToSubscription: () -> Unit,
    onSignOut: () -> Unit
) {
    var sites by remember { mutableStateOf<List<Site>>(emptyList()) }
    var laborers by remember { mutableStateOf<List<Laborer>>(emptyList()) }
    var subscription by remember { mutableStateOf<UserSubscription?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var allPayments by remember { mutableStateOf<List<com.example.data.model.Payment>>(emptyList()) }
    var allAttendance by remember { mutableStateOf<List<com.example.data.model.Attendance>>(emptyList()) }
    
    LaunchedEffect(Unit) {
        repository.initializeTrialIfMissing()
        repository.getSites().collectLatest { sites = it }
    }
    LaunchedEffect(Unit) {
        repository.getLaborers().collectLatest { laborers = it }
    }
    LaunchedEffect(Unit) {
        repository.getAllPayments().collectLatest { allPayments = it }
    }
    LaunchedEffect(Unit) {
        repository.getAllAttendance().collectLatest { allAttendance = it }
    }
    LaunchedEffect(Unit) {
        repository.getSubscription().collectLatest { subscription = it }
    }

    val totalIncome = allPayments.filter { it.type == "INCOME" }.sumOf { it.amount }
    val totalExpense = allPayments.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    
    val totalDue = remember(laborers, allAttendance, allPayments) {
        laborers.sumOf { laborer ->
            val earned = allAttendance.filter { it.laborerId == laborer.id && it.status == "PRESENT" }.sumOf { it.wageAmount }
            val paid = allPayments.filter { it.laborerId == laborer.id && it.type == "EXPENSE" }.sumOf { it.amount }
            val balance = earned - paid
            if (balance > 0) balance else 0.0
        }
    }
    
    val totalAdvance = remember(laborers, allAttendance, allPayments) {
        laborers.sumOf { laborer ->
            val earned = allAttendance.filter { it.laborerId == laborer.id && it.status == "PRESENT" }.sumOf { it.wageAmount }
            val paid = allPayments.filter { it.laborerId == laborer.id && it.type == "EXPENSE" }.sumOf { it.amount }
            val balance = earned - paid
            if (balance < 0) -balance else 0.0
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showLogoutDialog by remember { mutableStateOf(false) }

    val supportPhone = "+919140118604" 
    val supportWhatsApp = "9140118604"
    val companyName = "Samyak AI Services"

    val handleCall = {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$supportPhone"))
        context.startActivity(intent)
    }

    val handleWhatsApp = {
        try {
            val intent = Intent(Intent.ACTION_VIEW)
            intent.data = Uri.parse("https://api.whatsapp.com/send?phone=91$supportWhatsApp&text=नमस्ते Samyak AI, मुझे Thekedaar ऐप में सहायता चाहिए।")
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "WhatsApp इंस्टॉल नहीं है!", Toast.LENGTH_SHORT).show()
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            icon = { Icon(Icons.Default.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("लॉगआउट की पुष्टि") },
            text = { Text("क्या आप वाकई Thekedaar ऐप से लॉगआउट करना चाहते हैं?") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("हाँ, लॉगआउट करें")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showLogoutDialog = false }) {
                    Text("रद्द करें")
                }
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
                // Profile Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(24.dp)
                        .clickable { 
                            scope.launch { drawerState.close() }
                            onNavigateToProfile()
                        }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(60.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            if (userPhotoUrl != null) {
                                AsyncImage(
                                    model = userPhotoUrl,
                                    contentDescription = "Profile Photo",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = userName.take(1).uppercase(),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(
                                text = userName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                NavigationDrawerItem(
                    label = { Text("मेरी प्रोफाइल (My Profile)") },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        onNavigateToProfile()
                    },
                    icon = { Icon(Icons.Default.Person, null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                NavigationDrawerItem(
                    label = { 
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("सब्सक्रिप्शन (Subscription)")
                            if (subscription?.status == "TRIAL") {
                                Surface(
                                    color = Color(0xFFFF9800),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.padding(start = 8.dp)
                                ) {
                                    Text("Free", color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                }
                            }
                        }
                    },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        onNavigateToSubscription()
                    },
                    icon = { Icon(Icons.Default.Star, null, tint = Color(0xFFFFD700)) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                
                HorizontalDivider(Modifier.padding(vertical = 8.dp))

                Text(
                    "सहायता और सपोर्ट",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.Gray
                )

                NavigationDrawerItem(
                    label = { Text("कॉल करें (Support Call)") },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        handleCall()
                    },
                    icon = { Icon(Icons.Default.Call, null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                NavigationDrawerItem(
                    label = { Text("व्हाट्सएप (WhatsApp Help)") },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        handleWhatsApp()
                    },
                    icon = { Icon(Icons.Default.Chat, null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                HorizontalDivider(Modifier.padding(vertical = 8.dp))

                Text(
                    "डेवलपर जानकारी",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.Gray
                )

                ListItem(
                    headlineContent = { Text(companyName) },
                    supportingContent = { Text("Built with ❤️ for Contractors") },
                    leadingContent = { Icon(Icons.Default.Business, null) }
                )

                Spacer(Modifier.weight(1f))

                NavigationDrawerItem(
                    label = { Text("लॉगआउट (Sign Out)", color = Color.Red) },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        showLogoutDialog = true 
                    },
                    icon = { Icon(Icons.Default.Logout, null, tint = Color.Red) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Thekedaar", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Surface(
                                modifier = Modifier.size(36.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                            ) {
                                if (userPhotoUrl != null) {
                                    AsyncImage(
                                        model = userPhotoUrl,
                                        contentDescription = "Profile Photo",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = userName.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    },
                    actions = {}
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    // Trial Expiration Banner
                    if (subscription?.status == "TRIAL") {
                        val expiryDate = subscription?.subscriptionEndDate?.toDate()
                        val daysLeft = expiryDate?.let {
                            val diff = it.time - System.currentTimeMillis()
                            (diff / (1000 * 60 * 60 * 24)).coerceAtLeast(0)
                        } ?: 0
                        
                        if (daysLeft <= 7) {
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                color = Color(0xFFFF9800).copy(alpha = 0.1f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFFFF9800).copy(alpha = 0.3f)),
                                onClick = onNavigateToSubscription
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Info, null, tint = Color(0xFFFF9800), modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        "आपका फ्री ट्रायल $daysLeft दिनों में समाप्त हो जाएगा। अभी प्रो प्लान चुनें!",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFE65100),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(Icons.Default.ChevronRight, null, tint = Color(0xFFFF9800))
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    // 1. CONDENSED Claymorphism Overview
                    val netBusiness = totalIncome - totalExpense
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(12.dp, RoundedCornerShape(28.dp))
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF212121), Color(0xFF424242))
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("कुल बैलेंस", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.6f))
                                    Text("₹${netBusiness.toInt()}", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, color = Color(0xFFFFD700))
                                }
                                
                                // Sites & Labor Pill (Condensed)
                                Column(horizontalAlignment = Alignment.End) {
                                    Surface(
                                        color = Color.White.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Construction, null, modifier = Modifier.size(14.dp), tint = Color.White)
                                            Text("${sites.size} साइट", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(start = 4.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Surface(
                                        color = Color.White.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Groups, null, modifier = Modifier.size(14.dp), tint = Color.White)
                                            Text("${laborers.size} लेबर", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(start = 4.dp))
                                        }
                                    }
                                }
                            }
                            
                            Spacer(Modifier.height(12.dp))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("पेमेंट मिला", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
                                    Text("₹${totalIncome.toInt()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF81C784))
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("बकाया", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
                                    Text("₹${totalDue.toInt()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFFE57373))
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("एडवांस", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
                                    Text("₹${totalAdvance.toInt()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF64B5F6))
                                }
                            }
                        }
                    }
                }

                item {
                    // 2. Main Quick Actions (मुख्य काम)
                    Text(
                        text = "मुख्य काम",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                    
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // ROW 1: Sites & Labor List
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassActionCard(
                                title = "साइट्स",
                                icon = Icons.Default.MapsHomeWork,
                                modifier = Modifier.weight(1f),
                                color = Color(0xFF1976D2),
                                onClick = onNavigateToSites
                            )
                            GlassActionCard(
                                title = "लेबर लिस्ट",
                                icon = Icons.Default.FormatListBulleted,
                                modifier = Modifier.weight(1f),
                                color = Color(0xFF388E3C),
                                onClick = onNavigateToLaborers
                            )
                        }

                        // ROW 2: Attendance (Small Icon focus)
                        AttendanceCardCompact(onClick = onNavigateToAttendanceModule)

                        // ROW 3: Labour Charges
                        LabourChargesCard(onClick = onNavigateToLabourCharges)
                    }
                }

                item { Spacer(modifier = Modifier.height(40.dp)) }
            }
        }
    }
}

@Composable
fun GlassActionCard(title: String, icon: ImageVector, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(100.dp),
        shape = RoundedCornerShape(24.dp),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, null, modifier = Modifier.size(32.dp), tint = color)
            Spacer(Modifier.height(8.dp))
            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, color = color)
        }
    }
}

@Composable
fun AttendanceCardCompact(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFFF9800).copy(alpha = 0.08f),
        border = BorderStroke(1.dp, Color(0xFFFF9800).copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = Color(0xFFFF9800).copy(alpha = 0.2f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.FactCheck, null, modifier = Modifier.size(18.dp), tint = Color(0xFFFF9800))
                }
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text("हाज़िरी लगाएं", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = Color(0xFFE65100))
                Text("साइट के अनुसार डेली हाज़िरी", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            }
            Spacer(Modifier.weight(1f))
            Icon(Icons.Default.ChevronRight, null, tint = Color(0xFFFF9800))
        }
    }
}

@Composable
fun LabourChargesCard(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF673AB7).copy(alpha = 0.08f),
        border = BorderStroke(1.dp, Color(0xFF673AB7).copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = Color(0xFF673AB7).copy(alpha = 0.2f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.AccountBalanceWallet, null, modifier = Modifier.size(18.dp), tint = Color(0xFF673AB7))
                }
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text("लेबर चार्ज", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = Color(0xFF512DA8))
                Text("मजदूरी और भुगतान का हिसाब", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            }
            Spacer(Modifier.weight(1f))
            Icon(Icons.Default.ArrowForward, null, tint = Color(0xFF673AB7))
        }
    }
}
