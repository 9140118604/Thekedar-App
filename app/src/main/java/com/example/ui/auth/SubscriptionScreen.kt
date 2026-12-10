package com.example.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserSubscription
import com.example.data.repository.ContractorRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    repository: ContractorRepository,
    onBack: () -> Unit
) {
    var subscription by remember { mutableStateOf<UserSubscription?>(null) }
    val scope = rememberCoroutineScope()
    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    LaunchedEffect(Unit) {
        repository.initializeTrialIfMissing()
        repository.getSubscription().collectLatest { subscription = it }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("सब्सक्रिप्शन प्लान", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Plan Info Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF1A237E), Color(0xFF3F51B5))
                            )
                        )
                        .padding(24.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                modifier = Modifier.size(48.dp),
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.2f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Star, null, tint = Color(0xFFFFD700), modifier = Modifier.size(28.dp))
                                }
                            }
                            Spacer(Modifier.width(16.dp))
                            Column {
                                val statusText = when(subscription?.status) {
                                    "TRIAL" -> "फ्री ट्रायल (Free Trial)"
                                    "ACTIVE" -> "प्रो प्लान (Pro Plan)"
                                    "EXPIRED" -> "प्लान समाप्त (Expired)"
                                    else -> "लोड हो रहा है..."
                                }
                                Text(statusText, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("मंथली सब्सक्रिप्शन", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        Spacer(Modifier.height(24.dp))

                        if (subscription?.subscriptionEndDate != null) {
                            val expiryDate = subscription?.subscriptionEndDate?.toDate()
                            val daysLeft = expiryDate?.let {
                                val diff = it.time - System.currentTimeMillis()
                                (diff / (1000 * 60 * 60 * 24)).coerceAtLeast(0)
                            } ?: 0

                            Text(
                                text = if (daysLeft > 0) "$daysLeft दिन शेष (Remaining)" else "प्लान समाप्त हो गया है",
                                color = Color.White,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "वैधता: ${dateFormat.format(expiryDate!!)} तक",
                                color = Color.White.copy(alpha = 0.6f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(32.dp))

            Text("Thekedaar Pro के फायदे", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Start))
            
            Spacer(Modifier.height(16.dp))

            BenefitItem(Icons.Default.CloudSync, "अनलिमिटेड साइट्स और लेबर", "बिना किसी रोक-टोक के डेटा जोड़ें")
            BenefitItem(Icons.Default.AutoGraph, "एडवांस रिपोर्ट और हिसाब", "महीने भर की पूरी कमाई देखें")
            BenefitItem(Icons.Default.Security, "फुल डेटा बैकअप", "आपका डेटा हमेशा सुरक्षित रहेगा")

            Spacer(Modifier.weight(1f))

            if (subscription?.status != "ACTIVE") {
                Button(
                    onClick = {
                        scope.launch {
                            repository.purchaseMonthlyPlan()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) {
                    Text("प्लान खरीदें (₹999 / महीना)", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                OutlinedButton(
                    onClick = { /* Extend logic */ },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("प्लान रिन्यू करें (Renew)", fontSize = 16.sp)
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("पहला महीना एकदम फ्री! उसके बाद ₹999/माह।", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
        }
    }
}

@Composable
fun BenefitItem(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
        }
    }
}
