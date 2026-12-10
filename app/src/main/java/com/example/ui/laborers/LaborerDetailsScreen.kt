package com.example.ui.laborers

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Attendance
import com.example.data.model.Laborer
import com.example.data.model.Site
import com.example.data.repository.ContractorRepository
import com.example.ui.sites.InfoRow
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlinx.coroutines.flow.collectLatest
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaborerDetailsScreen(
    repository: ContractorRepository,
    laborerId: String,
    onBack: () -> Unit,
    onEditLaborer: (String) -> Unit,
    onPayLaborer: (String) -> Unit
) {
    val context = LocalContext.current
    var laborer by remember { mutableStateOf<Laborer?>(null) }
    var sites by remember { mutableStateOf<List<Site>>(emptyList()) }
    var attendanceLogs by remember { mutableStateOf<List<Attendance>>(emptyList()) }
    var payments by remember { mutableStateOf<List<com.example.data.model.Payment>>(emptyList()) }
    
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("हाज़िरी (Work)", "पेमेंट (Money)", "विवरण (Profile)")
    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    LaunchedEffect(laborerId) {
        repository.getLaborerStream(laborerId).collectLatest { laborer = it }
    }
    LaunchedEffect(laborerId) {
        repository.getAttendanceForLaborer(laborerId).collectLatest { attendanceLogs = it }
    }
    LaunchedEffect(laborerId) {
        repository.getPaymentsForLaborer(laborerId).collectLatest { payments = it }
    }
    LaunchedEffect(Unit) {
        repository.getSites().collectLatest { sites = it }
    }

    val totalDihari = attendanceLogs.sumOf { it.dayValue }
    val totalAbsentDays = attendanceLogs.count { it.status == "ABSENT" }
    val totalEarnings = attendanceLogs.sumOf { it.wageAmount }
    val totalPaid = payments.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val balance = totalEarnings - totalPaid

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
        topBar = {
            TopAppBar(
                title = { Text(laborer?.name ?: "मजदूर विवरण") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onEditLaborer(laborerId) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Laborer", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                windowInsets = TopAppBarDefaults.windowInsets
            )
        },
        floatingActionButton = {
            if (selectedTab == 1) {
                ExtendedFloatingActionButton(
                    onClick = { onPayLaborer(laborerId) },
                    icon = { Icon(Icons.Default.AddCard, null) },
                    text = { Text("पैसे दें / एडवांस") }
                )
            }
        }
    ) { padding ->
        if (laborer == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(modifier = Modifier.padding(padding)) {
                TabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title, fontSize = 12.sp) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("कुल कमाई", style = MaterialTheme.typography.labelSmall)
                                        Text("₹$totalEarnings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("कुल दिया", style = MaterialTheme.typography.labelSmall)
                                        Text("₹$totalPaid", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                        Text("बकाया (Balance)", style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            text = "₹$balance",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (balance > 0) Color(0xFFF44336) else Color(0xFF4CAF50)
                                        )
                                    }
                                }

                                if (balance > 0) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = { onPayLaborer(laborerId) },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Default.Payments, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("मजदूरी / पेमेंट करें")
                                    }
                                } else {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedButton(
                                        onClick = { onPayLaborer(laborerId) },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Default.AddCard, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("एडवांस (Advance) दें")
                                    }
                                }
                            }
                        }
                    }

                    when (selectedTab) {
                        0 -> { // Work History
                            item {
                                Text("काम का रिकॉर्ड (🟢 $totalDihari दिहाड़ी, 🔴 $totalAbsentDays A)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            if (attendanceLogs.isEmpty()) {
                                item { Text("अभी तक कोई काम रिकॉर्ड नहीं है।", color = Color.Gray) }
                            } else {
                                items(attendanceLogs) { log ->
                                    val siteName = if (log.siteName.isNotBlank()) log.siteName else sites.find { it.id == log.siteId }?.name ?: "Unknown Site"
                                    val isPresent = log.status == "PRESENT"
                                    Card(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isPresent) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                                        )
                                    ) {
                                        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(siteName, fontWeight = FontWeight.Bold)
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Surface(
                                                        color = if (isPresent) Color(0xFF2E7D32) else Color(0xFFC62828),
                                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                                                    ) {
                                                        val dayValStr = if (log.dayValue % 1.0 == 0.0) log.dayValue.toInt().toString() else log.dayValue.toString()
                                                        Text(
                                                            text = if (isPresent) "🟢 $dayValStr P" else "🔴 A",
                                                            color = Color.White,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Text(if (log.dateString.isNotBlank()) log.dateString else dateFormat.format(log.date.toDate()), style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                            }
                                            Text(if (isPresent) "₹${log.wageAmount.toInt()}" else "₹0", fontWeight = FontWeight.Bold, color = if (isPresent) MaterialTheme.colorScheme.primary else Color.Gray)
                                        }
                                    }
                                }
                            }
                        }
                        1 -> { // Payment History
                            item {
                                Text("पेमेंट का रिकॉर्ड", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            if (payments.isEmpty()) {
                                item { Text("कोई पेमेंट रिकॉर्ड नहीं है।", color = Color.Gray) }
                            } else {
                                items(payments) { payment ->
                                    com.example.ui.sites.PaymentItem(payment, dateFormat)
                                }
                            }
                        }
                        2 -> { // Profile Info
                            item {
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        val assignedSite = laborer!!.currentSiteName
                                        val siteStatusText = if (!assignedSite.isNullOrBlank()) "🏗️ $assignedSite पर कार्यरत" else "🟢 किसी साइट पर असाइन नहीं है (उपलब्ध)"
                                        InfoRow(Icons.Default.Business, "वर्तमान साइट (Assigned Site)", siteStatusText)
                                        InfoRow(Icons.Default.Person, "नाम", laborer!!.name)
                                        InfoRow(Icons.Default.Face, "पिता का नाम", laborer!!.fatherName)
                                        InfoRow(Icons.Default.Phone, "फोन", laborer!!.phone) {
                                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${laborer!!.phone}"))
                                            context.startActivity(intent)
                                        }
                                        if (laborer!!.alternatePhone.isNotBlank()) {
                                            InfoRow(Icons.Default.PhoneIphone, "दूसरा फोन", laborer!!.alternatePhone) {
                                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${laborer!!.alternatePhone}"))
                                                context.startActivity(intent)
                                            }
                                        }
                                        InfoRow(Icons.Default.Star, "काम/Skill", laborer!!.skillType)
                                        InfoRow(Icons.Default.Payments, "तय मज़दूरी (Fixed Wage)", "₹${laborer!!.dailyWage} / दिन")
                                        InfoRow(Icons.Default.Map, "राज्य / ज़िला", "${laborer!!.state} / ${laborer!!.district}")
                                        if (laborer!!.pincode.isNotBlank()) {
                                            InfoRow(Icons.Default.PinDrop, "पिनकोड (Pincode)", laborer!!.pincode)
                                        }
                                        InfoRow(Icons.Default.Home, "पता (Village)", laborer!!.address)
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }
}
