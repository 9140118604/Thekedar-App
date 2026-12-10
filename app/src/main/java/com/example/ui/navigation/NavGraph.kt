package com.example.ui.navigation

sealed class Screen(val route: String) {
    object Auth : Screen("auth")
    object Dashboard : Screen("dashboard")
    object Sites : Screen("sites")
    object AddSite : Screen("add_site")
    object EditSite : Screen("edit_site/{siteId}") {
        fun createRoute(siteId: String) = "edit_site/$siteId"
    }
    object SiteDetails : Screen("site_details/{siteId}") {
        fun createRoute(siteId: String) = "site_details/$siteId"
    }
    object PaymentForm : Screen("payment_form/{type}/{siteId}/{laborerId}") {
        fun createRoute(type: String, siteId: String, laborerId: String = "none") = "payment_form/$type/$siteId/$laborerId"
    }
    object Laborers : Screen("laborers")
    object AddLaborer : Screen("add_laborer")
    object EditLaborer : Screen("edit_laborer/{laborerId}") {
        fun createRoute(laborerId: String) = "edit_laborer/$laborerId"
    }
    object LaborerDetails : Screen("laborer_details/{laborerId}") {
        fun createRoute(laborerId: String) = "laborer_details/$laborerId"
    }
    object AttendanceModule : Screen("attendance_module")
    object AttendanceDetail : Screen("attendance_detail/{siteId}") {
        fun createRoute(siteId: String) = "attendance_detail/$siteId"
    }
    object LabourCharges : Screen("labour_charges")
    object LaborerLedger : Screen("laborer_ledger/{laborerId}") {
        fun createRoute(laborerId: String) = "laborer_ledger/$laborerId"
    }
    object Profile : Screen("profile")
    object Subscription : Screen("subscription")
}
