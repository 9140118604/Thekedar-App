package com.example.ui.attendance

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Attendance
import com.example.data.model.Laborer
import com.example.data.repository.ContractorRepository
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    repository: ContractorRepository,
    siteId: String,
    onBack: () -> Unit
) {
    var attendanceLogs by remember { mutableStateOf<List<Attendance>>(emptyList()) }
    var laborers by remember { mutableStateOf<List<Laborer>>(emptyList()) }
    var showAddDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    LaunchedEffect(siteId) {
        repository.getAttendanceForSite(siteId).collectLatest { attendanceLogs = it }
    }
    LaunchedEffect(Unit) {
        repository.getLaborers().collectLatest { laborers = it }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("हाज़िरी रिकॉर्ड") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Record Attendance")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            items(attendanceLogs) { log ->
                val laborerName = if (log.laborerName.isNotBlank()) log.laborerName else laborers.find { it.id == log.laborerId }?.name ?: "Unknown"
                val isPresent = log.status == "PRESENT"
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPresent) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = laborerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = if (isPresent) Color(0xFF2E7D32) else Color(0xFFC62828),
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = if (isPresent) "🟢 P (प्रेजेंट)" else "🔴 A (एब्सेंट)",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (log.dateString.isNotBlank()) log.dateString else dateFormat.format(log.date.toDate()),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                        }
                        Text(
                            text = if (isPresent) "₹${log.wageAmount.toInt()}" else "₹0",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isPresent) MaterialTheme.colorScheme.primary else Color.Gray
                        )
                    }
                }
            }
        }

        if (showAddDialog) {
            RecordAttendanceDialog(
                siteId = siteId,
                laborers = laborers,
                onDismiss = { showAddDialog = false },
                onRecord = { laborerId, status, wage ->
                    scope.launch {
                        val laborer = laborers.find { it.id == laborerId }
                        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                        repository.recordAttendance(
                            Attendance(
                                id = "${laborerId}_$todayStr",
                                laborerId = laborerId,
                                laborerName = laborer?.name ?: "",
                                siteId = siteId,
                                siteName = laborer?.currentSiteName ?: "",
                                date = Timestamp.now(),
                                dateString = todayStr,
                                status = status,
                                wageAmount = if (status == "PRESENT") wage else 0.0
                            )
                        )
                        showAddDialog = false
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordAttendanceDialog(
    siteId: String = "",
    laborers: List<Laborer>,
    onDismiss: () -> Unit,
    onRecord: (String, String, Double) -> Unit
) {
    val sortedLaborers = remember(laborers, siteId) {
        laborers.sortedWith(compareByDescending<Laborer> { it.currentSiteId == siteId }.thenBy { it.name })
    }
    var selectedLaborer by remember { mutableStateOf<Laborer?>(null) }
    var status by remember { mutableStateOf("PRESENT") }
    var wage by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("हाज़िरी लगायें (P / A)") },
        text = {
            Column {
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedLaborer?.let {
                            if (it.currentSiteId == siteId) "${it.name} (इस साइट पर)" else it.name
                        } ?: "मजदूर चुनें",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        sortedLaborers.forEach { laborer ->
                            val isAssigned = laborer.currentSiteId == siteId
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = laborer.name,
                                            fontWeight = if (isAssigned) FontWeight.Bold else FontWeight.Normal
                                        )
                                        if (isAssigned) {
                                            Text(
                                                text = "इस साइट पर",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF2E7D32)
                                            )
                                        } else if (!laborer.currentSiteName.isNullOrBlank()) {
                                            Text(
                                                text = "व्यस्त: ${laborer.currentSiteName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFE65100)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    selectedLaborer = laborer
                                    wage = if (laborer.dailyWage > 0) laborer.dailyWage.toInt().toString() else ""
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                // P और A टॉगल
                Text("हाज़िरी स्टेटस:", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = status == "PRESENT",
                        onClick = { status = "PRESENT" },
                        label = { Text("🟢 P (प्रेजेंट)") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = status == "ABSENT",
                        onClick = { status = "ABSENT" },
                        label = { Text("🔴 A (एब्सेंट)") },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (status == "PRESENT") {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = wage,
                        onValueChange = { wage = it },
                        label = { Text("आज की मज़दूरी (₹)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    selectedLaborer?.let {
                        val wageVal = if (status == "PRESENT") (wage.toDoubleOrNull() ?: 0.0) else 0.0
                        onRecord(it.id, status, wageVal)
                    }
                },
                enabled = selectedLaborer != null && (status == "ABSENT" || wage.isNotBlank())
            ) {
                Text("रिकॉर्ड करें")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("रद्द करें")
            }
        }
    )
}
