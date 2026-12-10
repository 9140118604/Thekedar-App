package com.example.ui.laborers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Attendance
import com.example.data.model.Laborer
import com.example.data.model.Payment
import com.example.data.repository.ContractorRepository
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.collectLatest
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaborerLedgerScreen(
    repository: ContractorRepository,
    laborerId: String,
    onBack: () -> Unit,
    onPay: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var laborer by remember { mutableStateOf<Laborer?>(null) }
    var attendanceLogs by remember { mutableStateOf<List<Attendance>>(emptyList()) }
    var payments by remember { mutableStateOf<List<Payment>>(emptyList()) }
    
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    LaunchedEffect(laborerId) {
        repository.getLaborerStream(laborerId).collectLatest { laborer = it }
    }
    LaunchedEffect(laborerId) {
        repository.getAttendanceForLaborer(laborerId).collectLatest { attendanceLogs = it }
    }
    LaunchedEffect(laborerId) {
        repository.getPaymentsForLaborer(laborerId).collectLatest { payments = it }
    }

    val totalEarnings = attendanceLogs.filter { it.status == "PRESENT" }.sumOf { it.wageAmount }
    val totalPaid = payments.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val balance = totalEarnings - totalPaid

    // Combine and sort events
    val ledgerEvents = remember(attendanceLogs, payments) {
        val events = mutableListOf<LedgerEvent>()
        
        attendanceLogs.forEach { log ->
            val dayValStr = if (log.dayValue % 1.0 == 0.0) log.dayValue.toInt().toString() else log.dayValue.toString()
            events.add(
                LedgerEvent(
                    date = log.date,
                    amount = log.wageAmount,
                    title = if (log.status == "PRESENT") "$dayValStr हाज़िरी (P) - कमाई" else "अनुपस्थित (A)",
                    subtitle = log.siteName,
                    type = if (log.status == "PRESENT") EventType.EARNED else EventType.NEUTRAL,
                    id = log.id
                )
            )
        }
        
        payments.forEach { pay ->
            events.add(
                LedgerEvent(
                    date = pay.date,
                    amount = pay.amount,
                    title = if (pay.type == "EXPENSE") "मजदूरी भुगतान" else "एडवांस वापसी",
                    subtitle = pay.note ?: "पेमेंट",
                    type = if (pay.type == "EXPENSE") EventType.PAID else EventType.RECEIVED,
                    id = pay.id
                )
            )
        }
        
        events.sortedByDescending { it.date }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(laborer?.name ?: "लेबर खाता", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("लेन-देन की पूरी हिस्ट्री", style = MaterialTheme.typography.labelSmall)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val balanceText = if (balance >= 0) "बकाया: ₹${balance.toInt()}" else "एडवांस: ₹${Math.abs(balance).toInt()}"
                        val eventsText = ledgerEvents.take(10).joinToString("\n") { 
                            "${dateFormat.format(it.date.toDate())}: ${it.title} - ₹${it.amount.toInt()}"
                        }
                        
                        val shareText = """
                            *📋 लेबर खाता रिपोर्ट: ${laborer?.name}*
                            ----------------------------
                            💰 कुल कमाई: ₹${totalEarnings.toInt()}
                            💸 कुल भुगतान: ₹${totalPaid.toInt()}
                            ⚖️ *${balanceText}*
                            ----------------------------
                            *हालिया लेनदेन:*
                            $eventsText
                            ----------------------------
                            _ठेकेदार ऐप (Thekedaar) द्वारा जनरेट किया गया_
                        """.trimIndent()
                        
                        val sendIntent = android.content.Intent().apply {
                            action = android.content.Intent.ACTION_SEND
                            putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                            type = "text/plain"
                        }
                        val shareIntent = android.content.Intent.createChooser(sendIntent, "लेबर खाता शेयर करें")
                        context.startActivity(shareIntent)
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share Ledger")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onPay(laborerId) },
                icon = { Icon(Icons.Default.AddCard, null) },
                text = { Text("नया पेमेंट जोड़ें") }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Summary Card
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("कुल कमाई (Earned)", style = MaterialTheme.typography.labelSmall)
                            Text("₹${totalEarnings.toInt()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("कुल दिया (Paid)", style = MaterialTheme.typography.labelSmall)
                            Text("₹${totalPaid.toInt()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                    Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.2f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(if (balance >= 0) "कुल बकाया (Due)" else "कुल एडवांस (Advance)", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = "₹${Math.abs(balance).toInt()}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (balance >= 0) Color(0xFFD32F2F) else Color(0xFF388E3C)
                            )
                        }
                        if (balance > 0) {
                            Button(onClick = { onPay(laborerId) }) {
                                Text("हिसाब चुकता करें")
                            }
                        }
                    }
                }
            }

            Text(
                text = "लेबर लेजर हिस्ट्री (Statement)",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (ledgerEvents.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("कोई लेनदेन हिस्ट्री नहीं मिली", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 80.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ledgerEvents) { event ->
                        LedgerEventItem(event, dateFormat, timeFormat)
                    }
                }
            }
        }
    }
}

@Composable
fun LedgerEventItem(
    event: LedgerEvent,
    dateFormat: SimpleDateFormat,
    timeFormat: SimpleDateFormat
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val icon = when (event.type) {
                EventType.EARNED -> Icons.Default.WorkHistory
                EventType.PAID -> Icons.Default.Payments
                EventType.RECEIVED -> Icons.Default.AccountBalanceWallet
                EventType.NEUTRAL -> Icons.Default.EventBusy
            }
            val color = when (event.type) {
                EventType.EARNED -> Color(0xFF1976D2)
                EventType.PAID -> Color(0xFFD32F2F)
                EventType.RECEIVED -> Color(0xFF388E3C)
                EventType.NEUTRAL -> Color.Gray
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(color.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(event.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                Text(event.subtitle, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                Text(
                    text = "${dateFormat.format(event.date.toDate())} | ${timeFormat.format(event.date.toDate())}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.LightGray
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (event.type == EventType.EARNED || event.type == EventType.RECEIVED) "+ ₹${event.amount.toInt()}" else "- ₹${event.amount.toInt()}",
                    fontWeight = FontWeight.Bold,
                    color = if (event.type == EventType.EARNED || event.type == EventType.RECEIVED) Color(0xFF388E3C) else Color(0xFFD32F2F),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = if (event.type == EventType.EARNED) "कमाई" else if (event.type == EventType.PAID) "पेमेंट" else if (event.type == EventType.RECEIVED) "वापसी" else "एब्सेंट",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }
        }
    }
}

data class LedgerEvent(
    val date: Timestamp,
    val amount: Double,
    val title: String,
    val subtitle: String,
    val type: EventType,
    val id: String
)

enum class EventType {
    EARNED, PAID, RECEIVED, NEUTRAL
}
