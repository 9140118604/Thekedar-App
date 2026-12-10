package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.Attendance
import com.example.data.model.Laborer
import com.example.data.model.Payment
import com.example.data.model.Site
import com.example.data.model.UserSubscription
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.google.firebase.firestore.toObjects
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Calendar

class ContractorRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private fun requireUserId(): String = auth.currentUser?.uid ?: error("User not authenticated")

    // Subscription
    fun getSubscription(): Flow<UserSubscription?> {
        val uid = requireUserId()
        return db.collection("subscriptions")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { it.toObjects(UserSubscription::class.java).firstOrNull() }
    }

    suspend fun initializeTrialIfMissing() {
        val uid = requireUserId()
        val existing = getSubscription().firstOrNull()
        if (existing == null) {
            val now = Timestamp.now()
            val cal = Calendar.getInstance()
            cal.time = now.toDate()
            cal.add(Calendar.DAY_OF_YEAR, 30)
            val expiry = Timestamp(cal.time)
            
            val sub = UserSubscription(
                userId = uid,
                registrationDate = now,
                subscriptionEndDate = expiry,
                status = "TRIAL"
            )
            db.collection("subscriptions").add(sub).await()
        }
    }

    suspend fun purchaseMonthlyPlan() {
        val uid = requireUserId()
        val current = getSubscription().firstOrNull() ?: return
        val now = Timestamp.now()
        
        val cal = Calendar.getInstance()
        // If current sub is still active, extend it. Otherwise start from now.
        val startDate = if (current.subscriptionEndDate != null && current.subscriptionEndDate.seconds > now.seconds) {
            current.subscriptionEndDate.toDate()
        } else {
            now.toDate()
        }
        
        cal.time = startDate
        cal.add(Calendar.MONTH, 1)
        val newExpiry = Timestamp(cal.time)
        
        db.collection("subscriptions").document(current.id).update(
            mapOf(
                "status" to "ACTIVE",
                "subscriptionEndDate" to newExpiry,
                "lastPaymentDate" to now
            )
        ).await()
    }

    // Sites
    fun getSites(): Flow<List<Site>> {
        val uid = requireUserId()
        return db.collection("sites")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { it.toObjects(Site::class.java) }
    }

    suspend fun addSite(site: Site) {
        val uid = requireUserId()
        val siteWithUser = site.copy(userId = uid)
        db.collection("sites").add(siteWithUser).await()
    }

    suspend fun updateSite(site: Site) {
        require(site.id.isNotBlank())
        val uid = requireUserId()
        db.collection("sites").document(site.id).set(site.copy(userId = uid)).await()
    }

    suspend fun deleteSite(siteId: String) {
        db.collection("sites").document(siteId).delete().await()
    }

    suspend fun getSiteById(siteId: String): Site? {
        return db.collection("sites").document(siteId).get().await().toObject(Site::class.java)
    }

    fun getSiteStream(siteId: String): Flow<Site?> {
        return db.collection("sites").document(siteId)
            .snapshots()
            .map { it.toObject(Site::class.java) }
    }

    // Laborers
    fun getLaborers(): Flow<List<Laborer>> {
        val uid = requireUserId()
        return db.collection("laborers")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { it.toObjects(Laborer::class.java) }
    }

    suspend fun addLaborer(laborer: Laborer) {
        val uid = requireUserId()
        val laborerWithUser = laborer.copy(userId = uid)
        db.collection("laborers").add(laborerWithUser).await()
    }

    suspend fun updateLaborer(laborer: Laborer) {
        require(laborer.id.isNotBlank())
        val uid = requireUserId()
        db.collection("laborers").document(laborer.id).set(laborer.copy(userId = uid)).await()
    }

    suspend fun deleteLaborer(laborerId: String) {
        db.collection("laborers").document(laborerId).delete().await()
    }

    suspend fun getLaborerById(laborerId: String): Laborer? {
        return db.collection("laborers").document(laborerId).get().await().toObject(Laborer::class.java)
    }

    fun getLaborerStream(laborerId: String): Flow<Laborer?> {
        return db.collection("laborers").document(laborerId)
            .snapshots()
            .map { it.toObject(Laborer::class.java) }
    }

    suspend fun assignLaborersToSite(
        siteId: String,
        siteName: String,
        selectedLaborerIds: Set<String>,
        previouslyAssignedLaborerIds: Set<String>
    ) {
        requireUserId()
        val batch = db.batch()
        
        for (lid in selectedLaborerIds) {
            val docRef = db.collection("laborers").document(lid)
            batch.update(docRef, mapOf(
                "currentSiteId" to siteId,
                "currentSiteName" to siteName
            ))
        }

        val removedLaborerIds = previouslyAssignedLaborerIds - selectedLaborerIds
        for (lid in removedLaborerIds) {
            val docRef = db.collection("laborers").document(lid)
            batch.update(docRef, mapOf(
                "currentSiteId" to null,
                "currentSiteName" to null
            ))
        }

        batch.commit().await()
    }

    suspend fun unassignLaborer(laborerId: String) {
        requireUserId()
        db.collection("laborers").document(laborerId).update(
            mapOf(
                "currentSiteId" to null,
                "currentSiteName" to null
            )
        ).await()
    }

    suspend fun assignSingleLaborer(laborerId: String, siteId: String, siteName: String) {
        requireUserId()
        db.collection("laborers").document(laborerId).update(
            mapOf(
                "currentSiteId" to siteId,
                "currentSiteName" to siteName
            )
        ).await()
    }

    // Attendance
    fun getAllAttendance(): Flow<List<Attendance>> {
        val uid = requireUserId()
        return db.collection("attendance")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { it.toObjects(Attendance::class.java) }
    }

    fun getAttendanceForSite(siteId: String): Flow<List<Attendance>> {
        val uid = requireUserId()
        return db.collection("attendance")
            .whereEqualTo("userId", uid)
            .whereEqualTo("siteId", siteId)
            .snapshots()
            .map { it.toObjects(Attendance::class.java) }
    }

    fun getAttendanceForLaborer(laborerId: String): Flow<List<Attendance>> {
        val uid = requireUserId()
        return db.collection("attendance")
            .whereEqualTo("userId", uid)
            .whereEqualTo("laborerId", laborerId)
            .snapshots()
            .map { it.toObjects(Attendance::class.java) }
    }

    suspend fun recordAttendance(attendance: Attendance) {
        val uid = requireUserId()
        val docId = if (attendance.id.isNotBlank()) {
            attendance.id
        } else if (attendance.dateString.isNotBlank()) {
            "${attendance.laborerId}_${attendance.dateString}"
        } else {
            db.collection("attendance").document().id
        }
        val attendanceWithUser = attendance.copy(id = docId, userId = uid)
        db.collection("attendance").document(docId).set(attendanceWithUser).await()
    }

    suspend fun saveAttendanceBatch(attendances: List<Attendance>) {
        val uid = requireUserId()
        val batch = db.batch()
        for (att in attendances) {
            val docId = if (att.id.isNotBlank()) {
                att.id
            } else if (att.dateString.isNotBlank()) {
                "${att.laborerId}_${att.dateString}"
            } else {
                db.collection("attendance").document().id
            }
            val docRef = db.collection("attendance").document(docId)
            val toSave = att.copy(id = docId, userId = uid)
            batch.set(docRef, toSave)
        }
        batch.commit().await()
    }

    suspend fun deleteAttendance(attendanceId: String) {
        requireUserId()
        db.collection("attendance").document(attendanceId).delete().await()
    }

    // Payments
    fun getPaymentsForSite(siteId: String): Flow<List<Payment>> {
        val uid = requireUserId()
        return db.collection("payments")
            .whereEqualTo("userId", uid)
            .whereEqualTo("siteId", siteId)
            .snapshots()
            .map { it.toObjects(Payment::class.java) }
    }

    fun getAllPayments(): Flow<List<Payment>> {
        val uid = requireUserId()
        return db.collection("payments")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { it.toObjects(Payment::class.java) }
    }

    suspend fun addPayment(payment: Payment) {
        val uid = requireUserId()
        val paymentWithUser = payment.copy(userId = uid)
        db.collection("payments").add(paymentWithUser).await()
    }

    suspend fun addPaymentsBatch(payments: List<Payment>) {
        val uid = requireUserId()
        val batch = db.batch()
        for (payment in payments) {
            val docRef = db.collection("payments").document()
            val toSave = payment.copy(id = docRef.id, userId = uid)
            batch.set(docRef, toSave)
        }
        batch.commit().await()
    }

    fun getPaymentsForLaborer(laborerId: String): Flow<List<Payment>> {
        val uid = requireUserId()
        return db.collection("payments")
            .whereEqualTo("userId", uid)
            .whereEqualTo("laborerId", laborerId)
            .snapshots()
            .map { it.toObjects(Payment::class.java) }
    }


}
