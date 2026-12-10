package com.example.ui.sites

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Site
import com.example.data.repository.ContractorRepository
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteFormScreen(
    repository: ContractorRepository,
    siteId: String? = null,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var owner by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var budget by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("Residential") }
    var status by remember { mutableStateOf("ONGOING") }
    var startDateText by remember { mutableStateOf(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())) }
    var startDateTimestamp by remember { mutableStateOf(Timestamp.now()) }
    var estimatedDateText by remember { mutableStateOf("") }
    var estimatedTimestamp by remember { mutableStateOf<Timestamp?>(null) }
    
    var isLoading by remember { mutableStateOf(false) }
    val siteTypes = listOf("Residential", "Commercial", "Renovation", "Other")
    val statuses = listOf("ONGOING (चालू)", "COMPLETED (पूरा)", "ON_HOLD (रुका हुआ)")
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    LaunchedEffect(siteId) {
        if (siteId != null) {
            val site = repository.getSiteById(siteId)
            site?.let {
                name = it.name
                owner = it.ownerName
                phone = it.ownerPhone
                location = it.location
                budget = it.totalBudget.toString()
                type = it.siteType
                status = it.status
                startDateTimestamp = it.startDate
                startDateText = dateFormat.format(it.startDate.toDate())
                it.estimatedCompletionDate?.let { ts ->
                    estimatedTimestamp = ts
                    estimatedDateText = dateFormat.format(ts.toDate())
                }
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        topBar = {
            TopAppBar(
                title = { Text(if (siteId == null) "नई साइट जोड़ें (New Site)" else "साइट सुधारें (Edit Site)") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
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
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("साइट का नाम") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                
                var statusExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = statusExpanded,
                    onExpandedChange = { statusExpanded = !statusExpanded }
                ) {
                    OutlinedTextField(
                        value = status,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("साइट स्टेटस (Active/Inactive)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = if (status.contains("ONGOING")) Color(0xFF4CAF50) else Color.Red
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = statusExpanded,
                        onDismissRequest = { statusExpanded = false }
                    ) {
                        statuses.forEach { selection ->
                            DropdownMenuItem(
                                text = { Text(selection) },
                                onClick = {
                                    status = selection
                                    statusExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = owner,
                    onValueChange = { owner = it },
                    label = { Text("मालिक का नाम") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("मालिक का फोन नंबर") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("लोकेशन") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = budget,
                    onValueChange = { budget = it },
                    label = { Text("कुल ठेका राशि (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = startDateText,
                    onValueChange = { 
                        startDateText = it
                        try {
                            val d = dateFormat.parse(it)
                            if (d != null) startDateTimestamp = Timestamp(d)
                        } catch (e: Exception) {}
                    },
                    label = { Text("काम शुरू होने की तारीख (DD/MM/YYYY)") },
                    trailingIcon = { Icon(Icons.Default.DateRange, null) },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = estimatedDateText,
                    onValueChange = { 
                        estimatedDateText = it
                        try {
                            val date = dateFormat.parse(it)
                            if (date != null) estimatedTimestamp = Timestamp(date)
                        } catch (e: Exception) {}
                    },
                    label = { Text("काम खत्म होने का अनुमान (DD/MM/YYYY)") },
                    placeholder = { Text("जैसे: 31/12/2026") },
                    trailingIcon = { Icon(Icons.Default.DateRange, null) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                var typeExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = typeExpanded,
                    onExpandedChange = { typeExpanded = !typeExpanded }
                ) {
                    OutlinedTextField(
                        value = type,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("साइट का प्रकार") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false }
                    ) {
                        siteTypes.forEach { selection ->
                            DropdownMenuItem(
                                text = { Text(selection) },
                                onClick = {
                                    type = selection
                                    typeExpanded = false
                                }
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = {
                        isLoading = true
                        scope.launch {
                            val site = Site(
                                id = siteId ?: "",
                                name = name,
                                ownerName = owner,
                                ownerPhone = phone,
                                location = location,
                                totalBudget = budget.toDoubleOrNull() ?: 0.0,
                                siteType = type,
                                status = status,
                                startDate = startDateTimestamp,
                                estimatedCompletionDate = estimatedTimestamp
                            )
                            if (siteId == null) {
                                repository.addSite(site)
                            } else {
                                repository.updateSite(site)
                            }
                            isLoading = false
                            onBack()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = name.isNotBlank() && !isLoading
                ) {
                    Text(if (siteId == null) "साइट जोड़ें" else "अपडेट करें")
                }
                
                if (siteId != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = {
                            isLoading = true
                            scope.launch {
                                repository.deleteSite(siteId)
                                isLoading = false
                                onBack()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        enabled = !isLoading
                    ) {
                        Text("साइट डिलीट करें")
                    }
                }
            }
        }
    }
}
