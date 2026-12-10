package com.example.ui.sites

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Attendance
import com.example.data.model.Laborer
import com.example.data.model.Payment
import com.example.data.model.Site
import com.example.data.repository.ContractorRepository
import com.example.ui.components.SummaryCard
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteDetailsScreen(
    repository: ContractorRepository,
    siteId: String,
    onBack: () -> Unit,
    onAddPayment: (String) -> Unit,
    onEditSite: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var site by remember { mutableStateOf<Site?>(null) }
    var payments by remember { mutableStateOf<List<Payment>>(emptyList()) }
    var attendanceLogs by remember { mutableStateOf<List<Attendance>>(emptyList()) }
    var laborers by remember { mutableStateOf<List<Laborer>>(emptyList()) }
    
    var showAssignDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("पैसा (Money)", "लेबर (Laborers)", "हाज़िरी (Attendance)", "विवरण (Info)")
    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    LaunchedEffect(siteId) {
        repository.getSiteStream(siteId).collectLatest { site = it }
    }
    LaunchedEffect(siteId) {
        repository.getPaymentsForSite(siteId).collectLatest { payments = it }
    }
    LaunchedEffect(siteId) {
        repository.getAttendanceForSite(siteId).collectLatest { attendanceLogs = it }
    }
    LaunchedEffect(Unit) {
        repository.getLaborers().collectLatest { laborers = it }
    }

    val assignedLaborers = remember(laborers, siteId) {
        laborers.filter { it.currentSiteId == siteId }
    }
    val totalReceived = payments.filter { it.type == "INCOME" }.sumOf { it.amount }
    val totalSpent = payments.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val totalWageCost = attendanceLogs.sumOf { it.wageAmount }

    if (showAssignDialog && site != null) {
        AssignLaborersDialog(
            site = site!!,
            allLaborers = laborers,
            onDismiss = { showAssignDialog = false },
            onSave = { selectedIds ->
                scope.launch {
                    val previouslyAssigned = laborers.filter { it.currentSiteId == siteId }.map { it.id }.toSet()
                    repository.assignLaborersToSite(
                        siteId = siteId,
                        siteName = site!!.name,
                        selectedLaborerIds = selectedIds,
                        previouslyAssignedLaborerIds = previouslyAssigned
                    )
                    Toast.makeText(context, "लेबर सफलतापूर्वक असाइन किए गए!", Toast.LENGTH_SHORT).show()
                    showAssignDialog = false
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(site?.name ?: "साइट विवरण") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showAssignDialog = true }) {
                        Icon(Icons.Default.PersonAdd, contentDescription = "Assign Laborers")
                    }
                    IconButton(onClick = {
                        val remainingBudget = (site?.totalBudget ?: 0.0) - totalReceived
                        val statusEmoji = if (site?.status?.contains("COMPLETED") == true) "✅" else if (site?.status?.contains("ON_HOLD") == true) "⏸️" else "🏗️"
                        
                        val shareText = """
                            *${statusEmoji} ठेकेदार साइट रिपोर्ट: ${site?.name}*
                            ------------------------------------
                            👤 मालिक: ${site?.ownerName}
                            📞 फोन: ${site?.ownerPhone}
                            📍 लोकेशन: ${site?.location}
                            🏗️ प्रकार: ${site?.siteType}
                            👥 कार्यरत लेबर: ${assignedLaborers.size} मजदूर
                            📅 शुरू: ${dateFormat.format(site?.startDate?.toDate() ?: Date())}
                            🏁 अनुमानित अंत: ${site?.estimatedCompletionDate?.let { dateFormat.format(it.toDate()) } ?: "N/A"}
                            ------------------------------------
                            💰 कुल बजट: ₹${site?.totalBudget}
                            💸 मालिक से प्राप्त: ₹$totalReceived
                            📉 मालिक से बकाया: ₹$remainingBudget
                            ⚖️ कुल पेमेंट (Paid): ₹$totalSpent
                            🏗️ कुल मजदूरी लागत (Earned): ₹${totalWageCost.toInt()}
                            ------------------------------------
                            *स्टेटस: ${site?.status}*
                            _Generated via Thekedaar App_
                        """.trimIndent()
                        val sendIntent: Intent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, shareText)
                            type = "text/plain"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, "रिपोर्ट शेयर करें")
                        context.startActivity(shareIntent)
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share Report")
                    }
                    IconButton(onClick = { onEditSite(siteId) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Site")
                    }
                }
            )
        },
        floatingActionButton = {
            when (selectedTab) {
                0 -> {
                    ExtendedFloatingActionButton(
                        onClick = { onAddPayment(siteId) },
                        icon = { Icon(Icons.Default.AddCard, null) },
                        text = { Text("पेमेंट जोड़ें") }
                    )
                }
                1 -> {
                    ExtendedFloatingActionButton(
                        onClick = { showAssignDialog = true },
                        icon = { Icon(Icons.Default.PersonAdd, null) },
                        text = { Text("लेबर असाइन करें") }
                    )
                }
            }
        }
    ) { padding ->
        if (site == null) {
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
                    when (selectedTab) {
                        0 -> { // Payments Tab
                            item {
                                SummaryCard(
                                    budget = site!!.totalBudget,
                                    received = totalReceived,
                                    spent = totalSpent
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    text = "पैसों का हिसाब",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            if (payments.isEmpty()) {
                                item {
                                    Text("कोई पेमेंट रिकॉर्ड नहीं है।", color = Color.Gray, modifier = Modifier.padding(vertical = 16.dp))
                                }
                            } else {
                                items(payments) { payment ->
                                    PaymentItem(payment, dateFormat)
                                }
                            }
                        }
                        1 -> { // Laborers Tab
                            item {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "इस साइट पर कुल लेबर",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = "${assignedLaborers.size} मजदूर कार्यरत",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        Button(
                                            onClick = { showAssignDialog = true },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary
                                            )
                                        ) {
                                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("असाइन करें")
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "कार्यरत मजदूरों की सूची (${assignedLaborers.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            if (assignedLaborers.isEmpty()) {
                                item {
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 16.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                Icons.Default.GroupAdd,
                                                contentDescription = null,
                                                modifier = Modifier.size(48.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Text(
                                                text = "इस साइट पर अभी कोई लेबर असाइन नहीं है।",
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Medium,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "आप एक या एक से अधिक मजदूरों को एक साथ इस साइट पर असाइन कर सकते हैं।",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.Gray,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Button(onClick = { showAssignDialog = true }) {
                                                Icon(Icons.Default.PersonAdd, contentDescription = null)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("लेबर असाइन करें")
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(assignedLaborers, key = { it.id }) { laborer ->
                                    AssignedLaborerCard(
                                        laborer = laborer,
                                        onUnassign = {
                                            scope.launch {
                                                repository.unassignLaborer(laborer.id)
                                                Toast.makeText(context, "${laborer.name} को साइट से हटा दिया गया", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                        2 -> { // Attendance Tab
                            item {
                                Text(
                                    text = "साइट पर मजदूरों की हाज़िरी",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                            if (attendanceLogs.isEmpty()) {
                                item {
                                    Text("इस साइट पर अभी कोई हाज़िरी नहीं लगी है।", color = Color.Gray)
                                }
                            } else {
                                items(attendanceLogs) { log ->
                                    val laborerName = if (log.laborerName.isNotBlank()) log.laborerName else laborers.find { it.id == log.laborerId }?.name ?: "Unknown"
                                    val isPresent = log.status == "PRESENT"
                                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(laborerName, fontWeight = FontWeight.Bold)
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Surface(
                                                        color = if (isPresent) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                                                    ) {
                                                        val dayValStr = if (log.dayValue % 1.0 == 0.0) log.dayValue.toInt().toString() else log.dayValue.toString()
                                                        Text(
                                                            text = if (isPresent) "🟢 $dayValStr P" else "🔴 A",
                                                            color = if (isPresent) Color(0xFF2E7D32) else Color(0xFFC62828),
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
                        3 -> { // Info Tab
                            item {
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        InfoRow(Icons.Default.Person, "मालिक", site!!.ownerName)
                                        InfoRow(Icons.Default.Phone, "फोन", site!!.ownerPhone) {
                                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${site!!.ownerPhone}"))
                                            context.startActivity(intent)
                                        }
                                        InfoRow(Icons.Default.LocationOn, "लोकेशन", site!!.location) {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${site!!.location}"))
                                            context.startActivity(intent)
                                        }
                                        InfoRow(Icons.Default.Category, "प्रकार", site!!.siteType)
                                        
                                        val statusColor = if (site!!.status.contains("ONGOING")) Color(0xFF4CAF50) else if (site!!.status.contains("COMPLETED")) Color.Blue else Color.Gray
                                        var showStatusDialog by remember { mutableStateOf(false) }
                                        val statuses = listOf("ONGOING (चालू)", "COMPLETED (पूरा)", "ON_HOLD (रुका हुआ)")

                                        InfoRow(
                                            Icons.Default.Info, 
                                            "स्टेटस (Status) - क्लिक करके बदलें", 
                                            site!!.status, 
                                            valueColor = statusColor
                                        ) {
                                            showStatusDialog = true
                                        }

                                        if (showStatusDialog) {
                                            AlertDialog(
                                                onDismissRequest = { showStatusDialog = false },
                                                title = { Text("साइट स्टेटस बदलें") },
                                                text = {
                                                    Column {
                                                        statuses.forEach { selection ->
                                                             TextButton(
                                                                onClick = {
                                                                    scope.launch {
                                                                        repository.updateSite(site!!.copy(status = selection))
                                                                        site = site!!.copy(status = selection)
                                                                        showStatusDialog = false
                                                                    }
                                                                },
                                                                modifier = Modifier.fillMaxWidth()
                                                            ) {
                                                                Text(selection, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                                                            }
                                                        }
                                                    }
                                                },
                                                confirmButton = {},
                                                dismissButton = {
                                                    TextButton(onClick = { showStatusDialog = false }) {
                                                        Text("रद्द करें")
                                                    }
                                                }
                                            )
                                        }
                                        
                                        InfoRow(Icons.Default.PlayArrow, "काम शुरू हुआ", dateFormat.format(site!!.startDate.toDate()))
                                        
                                        site!!.estimatedCompletionDate?.let {
                                            InfoRow(Icons.Default.Event, "अनुमानित समाप्ति (End)", dateFormat.format(it.toDate()))
                                        }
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

@Composable
fun AssignedLaborerCard(
    laborer: Laborer,
    onUnassign: () -> Unit
) {
    var showConfirmDialog by remember { mutableStateOf(false) }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("साइट से हटाएं") },
            text = { Text("क्या आप ${laborer.name} को इस साइट से हटाना (Unassign करना) चाहते हैं? इससे उनकी पुरानी हाजिरी और पैसों के रिकॉर्ड पर कोई असर नहीं पड़ेगा।") },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        onUnassign()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("हटाएं")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showConfirmDialog = false }) {
                    Text("रद्द करें")
                }
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = laborer.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (laborer.fatherName.isNotBlank()) {
                    Text(
                        text = "पिता: ${laborer.fatherName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
                Text(
                    text = "${laborer.skillType} • ₹${laborer.dailyWage.toInt()}/दिन",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                if (laborer.district.isNotBlank() || laborer.state.isNotBlank()) {
                    Text(
                        text = listOf(laborer.district, laborer.state).filter { it.isNotBlank() }.joinToString(", "),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                }
            }

            IconButton(
                onClick = { showConfirmDialog = true }
            ) {
                Icon(
                    Icons.Default.PersonRemove,
                    contentDescription = "Remove from site",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun InfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    valueColor: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = if (valueColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else valueColor,
                fontWeight = if (valueColor != Color.Unspecified) FontWeight.Bold else FontWeight.Normal
            )
        }
        if (onClick != null) {
            IconButton(onClick = onClick) {
                Icon(if (icon == Icons.Default.Phone) Icons.Default.Call else Icons.Default.OpenInNew, null, tint = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

@Composable
fun PaymentItem(payment: Payment, dateFormat: SimpleDateFormat) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val icon = if (payment.type == "INCOME") Icons.Default.ArrowDownward else Icons.Default.ArrowUpward
            val color = if (payment.type == "INCOME") Color(0xFF4CAF50) else Color(0xFFF44336)
            
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color)
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (payment.type == "INCOME") "मालिक से प्राप्त" else "खर्च/मजदूरी",
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = dateFormat.format(payment.date.toDate()),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
                if (!payment.note.isNullOrBlank()) {
                    Text(text = payment.note, style = MaterialTheme.typography.bodySmall)
                }
            }
            
            Text(
                text = "₹${payment.amount}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}
