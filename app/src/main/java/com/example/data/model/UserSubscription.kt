package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class UserSubscription(
    @DocumentId val id: String = "",
    val userId: String = "",
    val registrationDate: Timestamp? = null,
    val subscriptionEndDate: Timestamp? = null,
    val status: String = "TRIAL", // TRIAL, ACTIVE, EXPIRED
    val lastPaymentDate: Timestamp? = null,
    val planType: String = "MONTHLY"
)
