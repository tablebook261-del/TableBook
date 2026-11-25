package com.example.tablebook.navigation

// Navigation routes used by TableBook.
object AppRoutes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val RESERVATION_DETAILS = "reservation_details"
    const val RESERVATION_DETAILS_WITH_ARGS =
        "$RESERVATION_DETAILS/{selectedDate}/{selectedTime}"

    fun reservationDetails(selectedDate: String, selectedTime: String): String =
        "$RESERVATION_DETAILS/${android.net.Uri.encode(selectedDate)}/${android.net.Uri.encode(selectedTime)}"
}
