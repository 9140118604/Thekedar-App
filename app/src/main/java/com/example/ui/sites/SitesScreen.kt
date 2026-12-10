package com.example.ui.sites

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Business
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Laborer
import com.example.data.model.Payment
import com.example.data.model.Site
import com.example.data.repository.ContractorRepository
import com.example.ui.components.InfoCard
import com.example.ui.components.SummaryCard
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SitesScreen(
    repository: ContractorRepository,
    onBack: () -> Unit,
    onAddSite: () -> Unit,
    onSiteClick: (String) -> Unit
) {
    var sites by remember { mutableStateOf<List<Site>>(emptyList()) }
    var allPayments by remember { mutableStateOf<List<Payment>>(emptyList()) }
    var laborers by remember { mutableStateOf<List<Laborer>>(emptyList()) }

    LaunchedEffect(Unit) {
        repository.getSites().collectLatest { sites = it }
    }
    LaunchedEffect(Unit) {
        repository.getAllPayments().collectLatest { allPayments = it }
    }
    LaunchedEffect(Unit) {
        repository.getLaborers().collectLatest { laborers = it }
    }

    val totalBudget = sites.sumOf { it.totalBudget }
    val totalReceived = allPayments.filter { it.type == "INCOME" }.sumOf { it.amount }
    val totalSpent = allPayments.filter { it.type == "EXPENSE" }.sumOf { it.amount }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("साइट मैनेजमेंट") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddSite) {
                Icon(Icons.Default.Add, contentDescription = "Add Site")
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
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "ओवरऑल समरी (सभी साइट्स)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                SummaryCard(
                    budget = totalBudget,
                    received = totalReceived,
                    spent = totalSpent
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "साइट्स की लिस्ट",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            items(sites) { site ->
                val assignedCount = laborers.count { it.currentSiteId == site.id }
                val statusText = if (site.status.contains("ONGOING")) "🟢 चालू" else if (site.status.contains("COMPLETED")) "✅ पूरा" else "⏸️ रुका"
                InfoCard(
                    title = site.name,
                    subtitle = "${site.ownerName} • ${site.location}\n👥 $assignedCount लेबर कार्यरत • $statusText",
                    icon = Icons.Default.Business,
                    onClick = { onSiteClick(site.id) }
                )
            }
        }
    }
}
