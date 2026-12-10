package com.example.ui.payments

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Attendance
import com.example.data.model.Payment
import com.example.data.repository.ContractorRepository
import com.google.firebase.Timestamp
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentFormScreen(
    repository: ContractorRepository,
    siteId: String? = null,
    laborerId: String? = null,
    initialType: String = "INCOME",
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(initialType) }
    var selectedSiteId by remember { mutableStateOf(siteId) }
    var selectedLaborerId by remember { mutableStateOf(laborerId) }
    
    var sites by remember { mutableStateOf<List<com.example.data.model.Site>>(emptyList()) }
    var laborers by remember { mutableStateOf<List<com.example.data.model.Laborer>>(emptyList()) }
    var allAttendance by remember { mutableStateOf<List<com.example.data.model.Attendance>>(emptyList()) }
    var allPayments by remember { mutableStateOf<List<com.example.data.model.Payment>>(emptyList()) }

    var dateText by remember { mutableStateOf(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())) }
    var dateTimestamp by remember { mutableStateOf(Timestamp.now()) }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        repository.getSites().collectLatest { sites = it }
    }
    LaunchedEffect(Unit) {
        repository.getLaborers().collectLatest { laborers = it }
    }
    LaunchedEffect(Unit) {
        repository.getAllAttendance().collectLatest { allAttendance = it }
    }
    LaunchedEffect(Unit) {
        repository.getAllPayments().collectLatest { allPayments = it }
    }

    val laborerBalance = remember(selectedLaborerId, allAttendance, allPayments) {
        if (selectedLaborerId == null) 0.0
        else {
            val earned = allAttendance.filter { it.laborerId == selectedLaborerId && it.status == "PRESENT" }.sumOf { it.wageAmount }
            val paid = allPayments.filter { it.laborerId == selectedLaborerId && it.type == "EXPENSE" }.sumOf { it.amount }
            earned - paid
        }
    }

    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        topBar = {
            TopAppBar(
                title = { Text("पेमेंट रिकॉर्ड करें") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp)
        ) {
            item {
                Text("पेमेंट का प्रकार", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = selectedType == "INCOME",
                        onClick = { selectedType = "INCOME" },
                        label = { Text("मालिक से मिला (Income)") },
                        modifier = Modifier.padding(4.dp)
                    )
                    FilterChip(
                        selected = selectedType == "EXPENSE",
                        onClick = { selectedType = "EXPENSE" },
                        label = { Text("खर्च / भुगतान (Expense)") },
                        modifier = Modifier.padding(4.dp)
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))

                // Laborer Selection (Moved up as it's often the focus for laborers)
                var laborerExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = laborerExpanded,
                    onExpandedChange = { laborerExpanded = !laborerExpanded }
                ) {
                    OutlinedTextField(
                        value = laborers.find { it.id == selectedLaborerId }?.name ?: "कोई मजदूर नहीं चुना",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("मजदूर चुनें (Laborer)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = laborerExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = laborerExpanded,
                        onDismissRequest = { laborerExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("कोई मजदूर नहीं (General Expense)") },
                            onClick = {
                                selectedLaborerId = null
                                laborerExpanded = false
                            }
                        )
                        laborers.forEach { laborer ->
                            DropdownMenuItem(
                                text = { Text(laborer.name) },
                                onClick = {
                                    selectedLaborerId = laborer.id
                                    // If laborer is assigned to a site, auto-select that site
                                    laborer.currentSiteId?.let { selectedSiteId = it }
                                    laborerExpanded = false
                                }
                            )
                        }
                    }
                }

                if (selectedLaborerId != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = if (laborerBalance > 0) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("वर्तमान बकाया (Current Balance)", style = MaterialTheme.typography.labelSmall)
                                Text("₹$laborerBalance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            if (laborerBalance > 0 && selectedType == "EXPENSE") {
                                TextButton(onClick = { amount = laborerBalance.toInt().toString() }) {
                                    Text("पूरा भुगतान भरें")
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Site Selection
                var siteExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = siteExpanded,
                    onExpandedChange = { siteExpanded = !siteExpanded }
                ) {
                    OutlinedTextField(
                        value = sites.find { it.id == selectedSiteId }?.name ?: "कोई साइट नहीं चुनी",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("साइट चुनें (Site - Optional)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = siteExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = siteExpanded,
                        onDismissRequest = { siteExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("कोई साइट नहीं") },
                            onClick = {
                                selectedSiteId = null
                                siteExpanded = false
                            }
                        )
                        sites.forEach { site ->
                            DropdownMenuItem(
                                text = { Text(site.name) },
                                onClick = {
                                    selectedSiteId = site.id
                                    siteExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("राशि (Amount ₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                
                if (selectedLaborerId != null && selectedType == "EXPENSE") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SuggestionChip(
                            onClick = { note = "मजदूरी का भुगतान" },
                            label = { Text("मजदूरी") }
                        )
                        SuggestionChip(
                            onClick = { note = "एडवांस (Advance)" },
                            label = { Text("एडवांस") }
                        )
                        SuggestionChip(
                            onClick = { note = "त्यौहार का बोनस" },
                            label = { Text("बोनस") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { 
                        dateText = it
                        try {
                            val d = dateFormat.parse(it)
                            if (d != null) dateTimestamp = Timestamp(d)
                        } catch (e: Exception) {}
                    },
                    label = { Text("तारीख (DD/MM/YYYY)") },
                    trailingIcon = { Icon(Icons.Default.DateRange, null) },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("नोट (जैसे: मजदूरी, एडवांस, किराया)") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = {
                        isLoading = true
                        scope.launch {
                            val payment = Payment(
                                amount = amount.toDoubleOrNull() ?: 0.0,
                                date = dateTimestamp,
                                type = selectedType,
                                siteId = selectedSiteId,
                                laborerId = selectedLaborerId,
                                note = note
                            )
                            repository.addPayment(payment)
                            isLoading = false
                            onBack()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = amount.isNotBlank() && !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text("पेमेंट सेव करें")
                    }
                }
            }
        }
    }
}
