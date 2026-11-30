package com.example.tablebook.repository

import com.example.tablebook.model.Reservation
import com.example.tablebook.model.ReservationStatus
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

// Handles reading and creating reservations in Firestore.
class BookingRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val firebaseAuth = FirebaseAuth.getInstance()

    fun getReservationsForDate(
        date: String,
        onResult: (List<Reservation>?, String?) -> Unit
    ) {
        firestore.collection("reservations")
            .whereEqualTo("date", date)
            .get()
            .addOnSuccessListener { documents ->
                val reservations = documents.documents.mapNotNull { document ->
                    val time = document.getString("time")
                    val status = document.getString("status")

                    if (time == null || status == null) {
                        null
                    } else {
                        Reservation(
                            reservationId = document.id,
                            userId = document.getString("userId") ?: "",
                            date = document.getString("date") ?: date,
                            time = time,
                            status = status,
                            createdAtMillis = document.getLong("createdAtMillis") ?: 0L
                        )
                    }
                }.filter { reservation ->
                    reservation.status == ReservationStatus.CONFIRMED.name
                }

                onResult(reservations, null)
            }
            .addOnFailureListener { error ->
                onResult(
                    null,
                    error.localizedMessage ?: "Could not load reservations. Please try again."
                )
            }
    }

    // Loads the signed-in user's current active reservation.
    fun getMyActiveReservation(onResult: (Reservation?, String?) -> Unit) {
        val user = firebaseAuth.currentUser
        if (user == null) {
            onResult(null, "Please log in to view your reservation.")
            return
        }

        firestore.collection("reservations")
            .whereEqualTo("userId", user.uid)
            .get()
            .addOnSuccessListener { documents ->
                val reservation = documents.documents.firstNotNullOfOrNull { document ->
                    val status = document.getString("status")
                    val date = document.getString("date")
                    val time = document.getString("time")

                    if (status == ReservationStatus.CONFIRMED.name && date != null && time != null) {
                        Reservation(
                            reservationId = document.id,
                            userId = document.getString("userId") ?: user.uid,
                            date = date,
                            time = time,
                            status = status,
                            createdAtMillis = document.getLong("createdAtMillis") ?: 0L
                        )
                    } else {
                        null
                    }
                }
                onResult(reservation, null)
            }
            .addOnFailureListener { error ->
                onResult(
                    null,
                    error.localizedMessage ?: "Could not load your reservation. Please try again."
                )
            }
    }

    // Creates a reservation only when the slot and the user's active booking are free.
    fun createReservation(
        date: String,
        time: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val user = firebaseAuth.currentUser
        if (user == null) {
            onResult(false, "Please log in before booking a table.")
            return
        }

        val reservations = firestore.collection("reservations")
        val reservationId = "${date}_$time".replace(":", "-").replace("/", "-")
        val reservationRef = reservations.document(reservationId)
        val userReservations = reservations.whereEqualTo("userId", user.uid)

        userReservations.get()
            .addOnSuccessListener { userBookings ->
                val hasActiveReservation = userBookings.documents.any { document ->
                    document.getString("status") == ReservationStatus.CONFIRMED.name
                }
                if (hasActiveReservation) {
                    onResult(
                        false,
                        "You already have an active reservation. Cancel it before booking another table."
                    )
                    return@addOnSuccessListener
                }

                firestore.runTransaction { transaction ->
                    val existingSlot = transaction.get(reservationRef)

                    if (existingSlot.exists() &&
                        existingSlot.getString("status") == ReservationStatus.CONFIRMED.name
                    ) {
                        throw IllegalStateException("This time slot has already been booked. Please choose another time.")
                    }

                    val reservation = Reservation(
                        reservationId = reservationId,
                        userId = user.uid,
                        date = date,
                        time = time,
                        status = ReservationStatus.CONFIRMED.name,
                        createdAtMillis = System.currentTimeMillis()
                    )

                    transaction.set(reservationRef, reservation)
                    null
                }.addOnSuccessListener {
                    onResult(true, null)
                }.addOnFailureListener { error ->
                    onResult(
                        false,
                        error.localizedMessage ?: "Could not confirm your reservation. Please try again."
                    )
                }
            }
            .addOnFailureListener { error ->
                onResult(
                    false,
                    error.localizedMessage ?: "Could not confirm your reservation. Please try again."
                )
            }
    }

    // Cancels the signed-in user's confirmed reservation in Firestore.
    fun cancelReservation(
        reservationId: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val user = firebaseAuth.currentUser
        if (user == null) {
            onResult(false, "Please log in to cancel your reservation.")
            return
        }

        val reservationRef = firestore.collection("reservations").document(reservationId)
        firestore.runTransaction { transaction ->
            val document = transaction.get(reservationRef)
            if (!document.exists()) {
                throw IllegalStateException("This reservation could not be found.")
            }
            if (document.getString("userId") != user.uid) {
                throw SecurityException("You can only cancel your own reservation.")
            }
            if (document.getString("status") != ReservationStatus.CONFIRMED.name) {
                throw IllegalStateException("This reservation is no longer active.")
            }

            transaction.update(
                reservationRef,
                mapOf(
                    "status" to ReservationStatus.CANCELLED.name,
                    "cancelledAtMillis" to System.currentTimeMillis()
                )
            )
            null
        }.addOnSuccessListener {
            onResult(true, null)
        }.addOnFailureListener { error ->
            onResult(
                false,
                error.localizedMessage ?: "Could not cancel your reservation. Please try again."
            )
        }
    }
}
