package com.example.ui.laborers

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.Laborer
import com.example.data.repository.ContractorRepository
import com.example.ui.components.InfoCard
import com.example.ui.components.SectionHeader
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Clear
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaborersScreen(
    repository: ContractorRepository,
    onBack: () -> Unit,
    onAddLaborer: () -> Unit,
    onLaborerClick: (String) -> Unit
) {
    var laborers by remember { mutableStateOf<List<Laborer>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        repository.getLaborers().collectLatest { laborers = it }
    }

    val filteredLaborers = remember(laborers, searchQuery) {
        laborers.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                    it.skillType.contains(searchQuery, ignoreCase = true) ||
                    it.phone.contains(searchQuery)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
        topBar = {
            TopAppBar(
                title = { Text("मजदूर मैनेजमेंट (Laborers)") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
            FloatingActionButton(onClick = onAddLaborer) {
                Icon(Icons.Default.Add, contentDescription = "Add Laborer")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("नाम, फोन या हुनर (Skill) से खोजें...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    shape = RoundedCornerShape(8.dp),
                    singleLine = true
                )
                
                SectionHeader(title = "मजदूरों की सूची (${filteredLaborers.size})")
            }

            items(filteredLaborers) { laborer ->
                val siteStatus = if (!laborer.currentSiteName.isNullOrBlank()) {
                    "🏗️ ${laborer.currentSiteName}"
                } else {
                    "🟢 उपलब्ध (Free)"
                }
                val locationText = listOf(laborer.district, laborer.state).filter { it.isNotBlank() }.joinToString(", ")
                InfoCard(
                    title = laborer.name,
                    subtitle = "${laborer.skillType} • ₹${laborer.dailyWage.toInt()}/दिन\n${if (locationText.isNotBlank()) "$locationText • " else ""}$siteStatus",
                    icon = Icons.Default.Person,
                    onClick = { onLaborerClick(laborer.id) }
                )
            }
        }
    }
}
