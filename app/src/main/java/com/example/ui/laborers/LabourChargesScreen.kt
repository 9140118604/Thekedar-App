package com.example.ui.laborers

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Attendance
import com.example.data.model.Laborer
import com.example.data.model.Payment
import com.example.data.model.Site
import com.example.data.repository.ContractorRepository
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabourChargesScreen(
    repository: ContractorRepository,
    onBack: () -> Unit,
    onPayLaborer: (String) -> Unit,
    onLaborerClick: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var laborers by remember { mutableStateOf<List<Laborer>>(emptyList()) }
    var sites by remember { mutableStateOf<List<Site>>(emptyList()) }
    var allAttendance by remember { mutableStateOf<List<Attendance>>(emptyList()) }
    var allPayments by remember { mutableStateOf<List<Payment>>(emptyList()) }

    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedLaborerIds by remember { mutableStateOf(setOf<String>()) }
    var showPayDialog by remember { mutableStateOf(false) }
    var payAmount by remember { mutableStateOf("") }
    var payNote by remember { mutableStateOf("मजदूरी भुगतान") }
    var payDate by remember { mutableStateOf(Date()) }
    val displayDateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    
    var searchQuery by remember { mutableStateOf("") }
    var selectedSiteId by remember { mutableStateOf<String?>(null) }
    var sortByBalance by remember { mutableStateOf(true) } // true: Due first, false: Name A-Z

    LaunchedEffect(Unit) {
        repository.getLaborers().collectLatest { laborers = it }
    }
    LaunchedEffect(Unit) {
        repository.getSites().collectLatest { sites = it }
    }
    LaunchedEffect(Unit) {
        repository.getAllAttendance().collectLatest { allAttendance = it }
    }
    LaunchedEffect(Unit) {
        repository.getAllPayments().collectLatest { allPayments = it }
    }

    val stats = remember(laborers, allAttendance, allPayments) {
        val totalDue = laborers.sumOf { laborer ->
            val earned = allAttendance.filter { it.laborerId == laborer.id && it.status == "PRESENT" }.sumOf { it.wageAmount }
            val paid = allPayments.filter { it.laborerId == laborer.id && it.type == "EXPENSE" }.sumOf { it.amount }
            val balance = earned - paid
            if (balance > 0) balance else 0.0
        }
        val totalAdvance = laborers.sumOf { laborer ->
            val earned = allAttendance.filter { it.laborerId == laborer.id && it.status == "PRESENT" }.sumOf { it.wageAmount }
            val paid = allPayments.filter { it.laborerId == laborer.id && it.type == "EXPENSE" }.sumOf { it.amount }
            val balance = earned - paid
            if (balance < 0) -balance else 0.0
        }
        val totalEarned = allAttendance.filter { it.status == "PRESENT" }.sumOf { it.wageAmount }
        val totalPaid = allPayments.filter { it.type == "EXPENSE" && it.laborerId != null }.sumOf { it.amount }
        
        object {
            val due = totalDue
            val advance = totalAdvance
            val earned = totalEarned
            val paid = totalPaid
        }
    }

    val filteredLaborers = remember(laborers, searchQuery, selectedSiteId, sortByBalance, allAttendance, allPayments) {
        laborers.filter { laborer ->
            val matchesSearch = laborer.name.lowercase().contains(searchQuery.lowercase().trim()) ||
                               laborer.skillType.lowercase().contains(searchQuery.lowercase().trim())
            val matchesSite = selectedSiteId == null || laborer.currentSiteId == selectedSiteId
            matchesSearch && matchesSite
        }.sortedWith { a, b ->
            if (sortByBalance) {
                val earnedA = allAttendance.filter { it.laborerId == a.id && it.status == "PRESENT" }.sumOf { it.wageAmount }
                val paidA = allPayments.filter { it.laborerId == a.id && it.type == "EXPENSE" }.sumOf { it.amount }
                val balanceA = earnedA - paidA
                
                val earnedB = allAttendance.filter { it.laborerId == b.id && it.status == "PRESENT" }.sumOf { it.wageAmount }
                val paidB = allPayments.filter { it.laborerId == b.id && it.type == "EXPENSE" }.sumOf { it.amount }
                val balanceB = earnedB - paidB
                
                balanceB.compareTo(balanceA) // Descending balance (Highest due first)
            } else {
                a.name.lowercase().compareTo(b.name.lowercase())
            }
        }
    }

    if (showPayDialog) {
        val selectedCount = selectedLaborerIds.size
        AlertDialog(
            onDismissRequest = { showPayDialog = false },
            title = { Text(if (selectedCount > 1) "बल्क पेमेंट ($selectedCount मजदूर)" else "मजदूरी भुगतान") },
            text = {
                Column {
                    if (selectedCount > 1) {
                        Text("चुने हुए सभी मजदूरों को बराबर राशि दी जाएगी।", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    OutlinedTextField(
                        value = payAmount,
                        onValueChange = { payAmount = it },
                        label = { Text("राशि (Amount ₹) ${if(selectedCount > 1) "प्रति मजदूर" else ""}") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        prefix = { Text("₹") },
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    // Date Selection
                    OutlinedTextField(
                        value = displayDateFormatter.format(payDate),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("पेमेंट तारीख (Date)") },
                        trailingIcon = {
                            IconButton(onClick = {
                                val c = Calendar.getInstance().apply { time = payDate }
                                android.app.DatePickerDialog(
                                    context,
                                    { _, year, month, day ->
                                        val newDate = Calendar.getInstance().apply {
                                            set(year, month, day)
                                        }.time
                                        payDate = newDate
                                    },
                                    c.get(Calendar.YEAR),
                                    c.get(Calendar.MONTH),
                                    c.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }) {
                                Icon(Icons.Default.CalendarMonth, null)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = payNote,
                        onValueChange = { payNote = it },
                        label = { Text("नोट / विवरण") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = payAmount.toDoubleOrNull() ?: 0.0
                        if (amount > 0) {
                            scope.launch {
                                val payments = laborers.filter { it.id in selectedLaborerIds }.map { laborer ->
                                    Payment(
                                        amount = amount,
                                        date = Timestamp(payDate),
                                        type = "EXPENSE",
                                        siteId = laborer.currentSiteId,
                                        laborerId = laborer.id,
                                        note = payNote
                                    )
                                }
                                try {
                                    repository.addPaymentsBatch(payments)
                                    android.widget.Toast.makeText(context, "${payments.size} मजदूरों का भुगतान सफल रहा!", android.widget.Toast.LENGTH_SHORT).show()
                                    isSelectionMode = false
                                    selectedLaborerIds = emptySet()
                                    showPayDialog = false
                                    payAmount = ""
                                    payDate = Date() // Reset to now
                                } catch (e: Exception) {
                                    android.widget.Toast.makeText(context, "त्रुटि: ${e.localizedMessage}", android.widget.Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    },
                    enabled = payAmount.isNotBlank()
                ) {
                    Text("पेमेंट सेव करें")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPayDialog = false }) {
                    Text("रद्द करें")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    if (isSelectionMode) {
                        Text("${selectedLaborerIds.size} मजदूर चुने गए")
                    } else {
                        Text("लेबर चार्ज (Labour Charges)")
                    }
                },
                navigationIcon = {
                    if (isSelectionMode) {
                        IconButton(onClick = { 
                            isSelectionMode = false
                            selectedLaborerIds = emptySet()
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel")
                        }
                    } else {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    if (isSelectionMode) {
                        IconButton(onClick = {
                            if (selectedLaborerIds.size == filteredLaborers.size && filteredLaborers.isNotEmpty()) {
                                selectedLaborerIds = emptySet()
                            } else {
                                selectedLaborerIds = filteredLaborers.map { it.id }.toSet()
                            }
                        }) {
                            Icon(
                                if (selectedLaborerIds.size == filteredLaborers.size && filteredLaborers.isNotEmpty()) 
                                    Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                contentDescription = "Select All"
                            )
                        }
                    } else {
                        IconButton(onClick = { isSelectionMode = true }) {
                            Icon(Icons.Default.LibraryAddCheck, contentDescription = "Select Mode")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isSelectionMode) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = if (isSelectionMode) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = if (isSelectionMode) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            if (isSelectionMode && selectedLaborerIds.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { showPayDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = { Icon(Icons.Default.Payments, null) },
                    text = { Text("पेमेंट करें (Pay ₹)") }
                )
            } else if (!isSelectionMode) {
                ExtendedFloatingActionButton(
                    onClick = { isSelectionMode = true },
                    icon = { Icon(Icons.Default.LibraryAddCheck, null) },
                    text = { Text("बल्क पेमेंट") }
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Stats Section
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("कुल लेबर हिसाब (Global Stats)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("कुल कमाई (Earned)", style = MaterialTheme.typography.labelSmall)
                            Text("₹${stats.earned.toInt()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("कुल भुगतान (Paid)", style = MaterialTheme.typography.labelSmall)
                            Text("₹${stats.paid.toInt()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                    
                    Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.2f))
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("कुल बकाया (Total Due)", style = MaterialTheme.typography.labelSmall)
                            Text("₹${stats.due.toInt()}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F))
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("कुल एडवांस (Advance)", style = MaterialTheme.typography.labelSmall)
                            Text("₹${stats.advance.toInt()}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF388E3C))
                        }
                    }
                }
            }

            // Filters Section
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("मजदूर खोजें (नाम या काम)") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        FilterChip(
                            selected = selectedSiteId == null,
                            onClick = { selectedSiteId = null },
                            label = { Text("सभी साइट्स") }
                        )
                    }
                    items(sites) { site ->
                        FilterChip(
                            selected = selectedSiteId == site.id,
                            onClick = { selectedSiteId = site.id },
                            label = { Text(site.name) }
                        )
                    }
                }
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "दिख रहे: ${filteredLaborers.size} मजदूर",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                    TextButton(onClick = { sortByBalance = !sortByBalance }) {
                        Icon(
                            if (sortByBalance) Icons.Default.Sort else Icons.Default.SortByAlpha,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (sortByBalance) "बकाया क्रम" else "नाम क्रम", fontSize = 12.sp)
                    }
                }
            }

            // Laborer List
            if (filteredLaborers.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.PersonOff, contentDescription = null, modifier = Modifier.size(48.dp), tint = Color.Gray)
                        Text("कोई मजदूर नहीं मिला", color = Color.Gray)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 80.dp)
                ) {
                    items(filteredLaborers, key = { it.id }) { laborer ->
                        val earned = allAttendance.filter { it.laborerId == laborer.id && it.status == "PRESENT" }.sumOf { it.wageAmount }
                        val paid = allPayments.filter { it.laborerId == laborer.id && it.type == "EXPENSE" }.sumOf { it.amount }
                        val balance = earned - paid
                        val isSelected = laborer.id in selectedLaborerIds

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    if (isSelectionMode) {
                                        selectedLaborerIds = if (isSelected) {
                                            selectedLaborerIds - laborer.id
                                        } else {
                                            selectedLaborerIds + laborer.id
                                        }
                                    } else {
                                        onLaborerClick(laborer.id)
                                    }
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
                            ),
                            border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (isSelectionMode) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            selectedLaborerIds = if (checked) {
                                                selectedLaborerIds + laborer.id
                                            } else {
                                                selectedLaborerIds - laborer.id
                                            }
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(laborer.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Work, null, modifier = Modifier.size(12.dp), tint = Color.Gray)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(laborer.skillType, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                        if (laborer.currentSiteName != null) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(Icons.Default.Business, null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(laborer.currentSiteName!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    val totalDihari = allAttendance.filter { it.laborerId == laborer.id }.sumOf { it.dayValue }
                                    val dihariStr = if (totalDihari % 1.0 == 0.0) totalDihari.toInt().toString() else totalDihari.toString()
                                    
                                    Text("कुल दिहाड़ी: $dihariStr", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                                    if (balance > 0) {
                                        Text("बकाया: ₹${balance.toInt()}", fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F), style = MaterialTheme.typography.bodyMedium)
                                    } else if (balance < 0) {
                                        Text("एडवांस: ₹${(-balance).toInt()}", fontWeight = FontWeight.Bold, color = Color(0xFF388E3C), style = MaterialTheme.typography.bodyMedium)
                                    } else {
                                        Text("हिसाब बराबर", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
