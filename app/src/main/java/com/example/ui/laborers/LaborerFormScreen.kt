package com.example.ui.laborers

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.IndiaLocationData
import com.example.data.model.Laborer
import com.example.data.repository.ContractorRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaborerFormScreen(
    repository: ContractorRepository,
    laborerId: String? = null,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var fatherName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var alternatePhone by remember { mutableStateOf("") }
    var wage by remember { mutableStateOf("") }
    var skillType by remember { mutableStateOf("Laborer (मजदूर)") }
    var state by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var pincode by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(false) }
    val skills = listOf(
        "Mistri (मिस्त्री)",
        "Helper (हेल्पर)",
        "Painter (पेंटर)",
        "Electrician (बिजली वाला)",
        "Plumber (प्लम्बर)",
        "Carpenter (बढ़ई)",
        "Tile Mason (टाइल मिस्त्री)",
        "Laborer (मजदूर)"
    )

    var currentSiteId by remember { mutableStateOf<String?>(null) }
    var currentSiteName by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(laborerId) {
        if (laborerId != null) {
            val laborer = repository.getLaborerById(laborerId)
            laborer?.let {
                name = it.name
                fatherName = it.fatherName
                phone = it.phone
                alternatePhone = it.alternatePhone
                wage = if (it.dailyWage > 0) it.dailyWage.toInt().toString() else ""
                skillType = it.skillType
                state = it.state
                district = it.district
                pincode = it.pincode
                address = it.address
                currentSiteId = it.currentSiteId
                currentSiteName = it.currentSiteName
            }
        }
    }

    // Filtered states based on search/input (sorted alphabetically)
    val filteredStates = remember(state) {
        if (state.isBlank()) {
            IndiaLocationData.ALL_INDIAN_STATES
        } else {
            val matches = IndiaLocationData.ALL_INDIAN_STATES.filter {
                it.contains(state.trim(), ignoreCase = true)
            }
            if (matches.isEmpty()) IndiaLocationData.ALL_INDIAN_STATES else matches
        }
    }

    // Filtered districts for selected state (sorted alphabetically)
    val stateDistricts = remember(state) {
        IndiaLocationData.getDistrictsForState(state)
    }

    val filteredDistricts = remember(state, district) {
        if (district.isBlank()) {
            stateDistricts
        } else {
            val matches = stateDistricts.filter {
                it.contains(district.trim(), ignoreCase = true)
            }
            if (matches.isEmpty()) stateDistricts else matches
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (laborerId == null) "नया मजदूर जोड़ें" else "मजदूर सुधारें",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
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
            contentPadding = PaddingValues(top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Name
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("मजदूर का नाम (Full Name) *") },
                    placeholder = { Text("जैसे: रामू यादव") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Father's Name
            item {
                OutlinedTextField(
                    value = fatherName,
                    onValueChange = { fatherName = it },
                    label = { Text("पिता का नाम (Father's Name)") },
                    placeholder = { Text("जैसे: शिव कुमार यादव") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Phone
            item {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 10 && it.all { c -> c.isDigit() }) phone = it },
                    label = { Text("फोन नंबर (Mobile No.)") },
                    placeholder = { Text("10 अंकों का मोबाइल नंबर") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Alternate Phone
            item {
                OutlinedTextField(
                    value = alternatePhone,
                    onValueChange = { if (it.length <= 10 && it.all { c -> c.isDigit() }) alternatePhone = it },
                    label = { Text("दूसरा फोन नंबर (Alternate Mobile)") },
                    placeholder = { Text("वैकल्पिक संपर्क नंबर") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Daily Wage
            item {
                OutlinedTextField(
                    value = wage,
                    onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) wage = it },
                    label = { Text("तय दैनिक मज़दूरी (Fixed Daily Wage ₹) *") },
                    placeholder = { Text("जैसे: 500") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Skill Dropdown
            item {
                var skillExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = skillExpanded,
                    onExpandedChange = { skillExpanded = !skillExpanded }
                ) {
                    OutlinedTextField(
                        value = skillType,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("काम का प्रकार (Skill Type)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = skillExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = skillExpanded,
                        onDismissRequest = { skillExpanded = false }
                    ) {
                        skills.forEach { selection ->
                            DropdownMenuItem(
                                text = { Text(selection) },
                                onClick = {
                                    skillType = selection
                                    skillExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // State Dropdown (All 36 Indian States & UTs in alphabetical order)
            item {
                var stateExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = stateExpanded,
                    onExpandedChange = { stateExpanded = !stateExpanded }
                ) {
                    OutlinedTextField(
                        value = state,
                        onValueChange = {
                            state = it
                            stateExpanded = true
                            // If typed state changes, reset district
                            district = ""
                        },
                        label = { Text("राज्य (State / Union Territory) *") },
                        placeholder = { Text("चुनें या टाइप करें (Search or select)") },
                        trailingIcon = {
                            Row {
                                if (state.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            state = ""
                                            district = ""
                                        }
                                    ) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear State")
                                    }
                                }
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = stateExpanded)
                            }
                        },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = stateExpanded,
                        onDismissRequest = { stateExpanded = false },
                        modifier = Modifier.heightIn(max = 280.dp)
                    ) {
                        filteredStates.forEach { itemState ->
                            DropdownMenuItem(
                                text = { Text(itemState) },
                                onClick = {
                                    state = itemState
                                    district = "" // reset district on state change
                                    stateExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // District Dropdown (Cascades according to selected State)
            item {
                var districtExpanded by remember { mutableStateOf(false) }
                val isStateSelected = state.isNotBlank() && stateDistricts.isNotEmpty()

                ExposedDropdownMenuBox(
                    expanded = districtExpanded && isStateSelected,
                    onExpandedChange = {
                        if (isStateSelected) districtExpanded = !districtExpanded
                    }
                ) {
                    OutlinedTextField(
                        value = district,
                        onValueChange = {
                            if (isStateSelected) {
                                district = it
                                districtExpanded = true
                            }
                        },
                        enabled = isStateSelected,
                        label = {
                            Text(
                                if (isStateSelected) "ज़िला (District - ${stateDistricts.size} उपलब्ध)"
                                else "ज़िला (District - पहले राज्य चुनें)"
                            )
                        },
                        placeholder = {
                            Text(
                                if (isStateSelected) "चुनें या खोजें (Search district)"
                                else "कृपया पहले राज्य चुनें"
                            )
                        },
                        supportingText = {
                            if (!isStateSelected) {
                                Text("पहले ऊपर से राज्य का चुनाव करें")
                            }
                        },
                        trailingIcon = {
                            if (isStateSelected) {
                                Row {
                                    if (district.isNotBlank()) {
                                        IconButton(onClick = { district = "" }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Clear District")
                                        }
                                    }
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = districtExpanded)
                                }
                            }
                        },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    if (isStateSelected) {
                        ExposedDropdownMenu(
                            expanded = districtExpanded,
                            onDismissRequest = { districtExpanded = false },
                            modifier = Modifier.heightIn(max = 280.dp)
                        ) {
                            filteredDistricts.forEach { itemDistrict ->
                                DropdownMenuItem(
                                    text = { Text(itemDistrict) },
                                    onClick = {
                                        district = itemDistrict
                                        districtExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Pincode
            item {
                OutlinedTextField(
                    value = pincode,
                    onValueChange = {
                        if (it.length <= 6 && it.all { c -> c.isDigit() }) pincode = it
                    },
                    label = { Text("पिनकोड (6-digit Pincode)") },
                    placeholder = { Text("जैसे: 276001") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Address / Village
            item {
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("मजदूर का पता (Village / Town / Address)") },
                    placeholder = { Text("गांव / कस्बा / पता") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Save / Update Button
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        isLoading = true
                        scope.launch {
                            val laborer = Laborer(
                                id = laborerId ?: "",
                                name = name.trim(),
                                fatherName = fatherName.trim(),
                                phone = phone.trim(),
                                alternatePhone = alternatePhone.trim(),
                                dailyWage = wage.toDoubleOrNull() ?: 0.0,
                                skillType = skillType,
                                state = state.trim(),
                                district = district.trim(),
                                pincode = pincode.trim(),
                                address = address.trim(),
                                currentSiteId = currentSiteId,
                                currentSiteName = currentSiteName
                            )
                            if (laborerId == null) {
                                repository.addLaborer(laborer)
                            } else {
                                repository.updateLaborer(laborer)
                            }
                            isLoading = false
                            onBack()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    enabled = name.isNotBlank() && wage.isNotBlank() && !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Text(
                            text = if (laborerId == null) "मजदूर जोड़ें (Save Laborer)" else "अपडेट करें (Update Laborer)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Delete Button (if editing)
            if (laborerId != null) {
                item {
                    OutlinedButton(
                        onClick = {
                            isLoading = true
                            scope.launch {
                                repository.deleteLaborer(laborerId)
                                isLoading = false
                                onBack()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        enabled = !isLoading
                    ) {
                        Text("मजदूर को डिलीट करें (Delete)")
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(48.dp))
            }
        }
    }
}
