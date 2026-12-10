package com.example.ui.sites

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Laborer
import com.example.data.model.Site

enum class LaborerFilter {
    ALL,
    AVAILABLE,
    THIS_SITE,
    BUSY_OTHER
}

enum class LaborerSort {
    DEFAULT,
    WAGE_LOWEST,   // मजदूरी: सबसे कम पहले
    WAGE_HIGHEST,  // मजदूरी: सबसे ज्यादा पहले
    NAME_AZ,       // लेबर: नाम A से Z
    NAME_ZA        // लेबर: नाम Z से A
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignLaborersDialog(
    site: Site,
    allLaborers: List<Laborer>,
    onDismiss: () -> Unit,
    onSave: (selectedIds: Set<String>) -> Unit
) {
    // Initially select all laborers that currently belong to this site
    val initialSelected = remember(site.id, allLaborers) {
        allLaborers.filter { it.currentSiteId == site.id }.map { it.id }.toSet()
    }
    var selectedIds by remember { mutableStateOf(initialSelected) }
    var searchQuery by remember { mutableStateOf("") }
    var currentFilter by remember { mutableStateOf(LaborerFilter.ALL) }
    var currentSort by remember { mutableStateOf(LaborerSort.DEFAULT) }

    // Counts for filter chips
    val thisSiteCount = allLaborers.count { it.currentSiteId == site.id }
    val availableCount = allLaborers.count { it.currentSiteId == null }
    val busyOtherCount = allLaborers.count { it.currentSiteId != null && it.currentSiteId != site.id }

    val filteredLaborers = remember(allLaborers, searchQuery, currentFilter, currentSort, site.id) {
        val list = allLaborers.filter { laborer ->
            // Filter by search text
            val matchesSearch = if (searchQuery.isBlank()) {
                true
            } else {
                val q = searchQuery.trim().lowercase()
                laborer.name.lowercase().contains(q) ||
                        laborer.phone.contains(q) ||
                        laborer.skillType.lowercase().contains(q) ||
                        laborer.district.lowercase().contains(q) ||
                        laborer.state.lowercase().contains(q) ||
                        (laborer.currentSiteName ?: "").lowercase().contains(q)
            }

            // Filter by category chip
            val matchesCategory = when (currentFilter) {
                LaborerFilter.ALL -> true
                LaborerFilter.AVAILABLE -> laborer.currentSiteId == null
                LaborerFilter.THIS_SITE -> laborer.currentSiteId == site.id
                LaborerFilter.BUSY_OTHER -> laborer.currentSiteId != null && laborer.currentSiteId != site.id
            }

            matchesSearch && matchesCategory
        }

        when (currentSort) {
            LaborerSort.DEFAULT -> list
            LaborerSort.WAGE_LOWEST -> list.sortedBy { it.dailyWage }
            LaborerSort.WAGE_HIGHEST -> list.sortedByDescending { it.dailyWage }
            LaborerSort.NAME_AZ -> list.sortedBy { it.name.lowercase() }
            LaborerSort.NAME_ZA -> list.sortedByDescending { it.name.lowercase() }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "लेबर असाइन करें",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "साइट: ${site.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    },
                    actions = {
                        Button(
                            onClick = { onSave(selectedIds) },
                            modifier = Modifier.padding(end = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("सेव करें (${selectedIds.size})", fontWeight = FontWeight.Bold)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            },
            bottomBar = {
                Surface(
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .navigationBarsPadding(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${selectedIds.size} लेबर चुने गए",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val transferredCount = allLaborers.count {
                                it.id in selectedIds && it.currentSiteId != null && it.currentSiteId != site.id
                            }
                            if (transferredCount > 0) {
                                Text(
                                    text = "$transferredCount लेबर दूसरी साइट से ट्रांसफर होंगे",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFE65100)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onDismiss) {
                                Text("रद्द करें")
                            }
                            Button(onClick = { onSave(selectedIds) }) {
                                Text("असाइन करें")
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // Search box
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("लेबर का नाम, फोन या काम खोजें...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )

                // Quick selection shortcuts & filter chips
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        FilterChip(
                            selected = currentFilter == LaborerFilter.ALL,
                            onClick = { currentFilter = LaborerFilter.ALL },
                            label = { Text("सभी (${allLaborers.size})") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = currentFilter == LaborerFilter.THIS_SITE,
                            onClick = { currentFilter = LaborerFilter.THIS_SITE },
                            label = { Text("इस साइट पर ($thisSiteCount)") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = currentFilter == LaborerFilter.AVAILABLE,
                            onClick = { currentFilter = LaborerFilter.AVAILABLE },
                            label = { Text("उपलब्ध ($availableCount)") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = currentFilter == LaborerFilter.BUSY_OTHER,
                            onClick = { currentFilter = LaborerFilter.BUSY_OTHER },
                            label = { Text("अन्य साइट पर व्यस्त ($busyOtherCount)") }
                        )
                    }
                }

                // 1-Click Sort Chips (बिना 'शॉर्ट बाय' लिखे, डायरेक्ट 1-क्लिक सॉर्टिंग)
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        FilterChip(
                            selected = currentSort == LaborerSort.WAGE_LOWEST,
                            onClick = {
                                currentSort = if (currentSort == LaborerSort.WAGE_LOWEST) LaborerSort.DEFAULT else LaborerSort.WAGE_LOWEST
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.ArrowUpward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("मज़दूरी: कम से ज़्यादा ⬆", fontSize = 12.sp) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = currentSort == LaborerSort.WAGE_HIGHEST,
                            onClick = {
                                currentSort = if (currentSort == LaborerSort.WAGE_HIGHEST) LaborerSort.DEFAULT else LaborerSort.WAGE_HIGHEST
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.ArrowDownward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("मज़दूरी: ज़्यादा से कम ⬇", fontSize = 12.sp) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = currentSort == LaborerSort.NAME_AZ,
                            onClick = {
                                currentSort = if (currentSort == LaborerSort.NAME_AZ) LaborerSort.DEFAULT else LaborerSort.NAME_AZ
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("लेबर नाम: A→Z", fontSize = 12.sp) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = currentSort == LaborerSort.NAME_ZA,
                            onClick = {
                                currentSort = if (currentSort == LaborerSort.NAME_ZA) LaborerSort.DEFAULT else LaborerSort.NAME_ZA
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("लेबर नाम: Z→A", fontSize = 12.sp) }
                        )
                    }
                    if (currentSort != LaborerSort.DEFAULT) {
                        item {
                            AssistChip(
                                onClick = { currentSort = LaborerSort.DEFAULT },
                                label = { Text("रीसेट", fontSize = 11.sp) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Reset Sort",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                // Batch Selection actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "दिख रहे: ${filteredLaborers.size} लेबर",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                val availableIds = allLaborers.filter { it.currentSiteId == null || it.currentSiteId == site.id }.map { it.id }
                                selectedIds = selectedIds + availableIds
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("उपलब्ध सभी चुनें", fontSize = 12.sp)
                        }

                        if (selectedIds.isNotEmpty()) {
                            TextButton(
                                onClick = { selectedIds = emptySet() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("सब हटाएं", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                Divider(modifier = Modifier.padding(vertical = 4.dp))

                // Laborers List
                if (filteredLaborers.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.PersonOff,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "कोई मजदूर नहीं मिला",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.Gray
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredLaborers, key = { it.id }) { laborer ->
                            val isSelected = laborer.id in selectedIds
                            val isAssignedHere = laborer.currentSiteId == site.id
                            val isBusyElsewhere = laborer.currentSiteId != null && laborer.currentSiteId != site.id

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds = if (isSelected) {
                                            selectedIds - laborer.id
                                        } else {
                                            selectedIds + laborer.id
                                        }
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                ),
                                shape = RoundedCornerShape(12.dp),
                                border = if (isSelected) {
                                    androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            selectedIds = if (checked) {
                                                selectedIds + laborer.id
                                            } else {
                                                selectedIds - laborer.id
                                            }
                                        }
                                    )

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = laborer.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "₹${laborer.dailyWage.toInt()}/दिन",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(2.dp))

                                        Text(
                                            text = "${laborer.skillType} • ${laborer.phone}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        if (laborer.district.isNotBlank() || laborer.state.isNotBlank()) {
                                            Text(
                                                text = listOf(laborer.district, laborer.state).filter { it.isNotBlank() }.joinToString(", "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.Gray
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        // Status badge
                                        when {
                                            isAssignedHere -> {
                                                Surface(
                                                    color = Color(0xFFE8F5E9),
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    Text(
                                                        text = "✅ इस साइट पर कार्यरत",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color(0xFF2E7D32),
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            isBusyElsewhere -> {
                                                Column {
                                                    Surface(
                                                        color = Color(0xFFFFF3E0),
                                                        shape = RoundedCornerShape(4.dp)
                                                    ) {
                                                        Text(
                                                            text = "⚠️ बिजी इन: ${laborer.currentSiteName ?: "अन्य साइट"}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color(0xFFE65100),
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                    if (isSelected) {
                                                        Text(
                                                            text = "असाइन करने पर यह '${laborer.currentSiteName}' से हटकर '${site.name}' में आ जाएगा",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color(0xFFD84315),
                                                            modifier = Modifier.padding(top = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            else -> {
                                                Surface(
                                                    color = Color(0xFFE3F2FD),
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    Text(
                                                        text = "🟢 उपलब्ध (Free)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color(0xFF1565C0),
                                                        fontWeight = FontWeight.Medium,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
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
        }
    }
}
