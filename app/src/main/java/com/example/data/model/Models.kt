package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class Site(
    @DocumentId val id: String = "",
    val name: String = "",
    val ownerName: String = "",
    val ownerPhone: String = "",
    val location: String = "",
    val totalBudget: Double = 0.0,
    val siteType: String = "Residential", // Residential, Commercial, Renovation, etc.
    val startDate: Timestamp = Timestamp.now(),
    val estimatedCompletionDate: Timestamp? = null,
    val status: String = "ONGOING", // ONGOING, COMPLETED, ON_HOLD
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class Laborer(
    @DocumentId val id: String = "",
    val name: String = "",
    val fatherName: String = "",
    val phone: String = "",
    val alternatePhone: String = "",
    val dailyWage: Double = 0.0,
    val skillType: String = "Laborer", // Mistri, Helper, Painter, etc.
    val state: String = "",
    val district: String = "",
    val pincode: String = "",
    val address: String = "",
    val currentSiteId: String? = null,
    val currentSiteName: String? = null,
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class Attendance(
    @DocumentId val id: String = "",
    val laborerId: String = "",
    val laborerName: String = "",
    val siteId: String = "",
    val siteName: String = "",
    val date: Timestamp = Timestamp.now(),
    val dateString: String = "",
    val status: String = "PRESENT", // PRESENT (P) or ABSENT (A)
    val dayValue: Double = 1.0, // 0.0 for A, 0.5, 1.0, 1.5, 2.0 for P
    val wageAmount: Double = 0.0,
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class Payment(
    @DocumentId val id: String = "",
    val amount: Double = 0.0,
    val date: Timestamp = Timestamp.now(),
    val type: String = "EXPENSE", // INCOME or EXPENSE
    val siteId: String? = null,
    val laborerId: String? = null,
    val note: String? = null,
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
