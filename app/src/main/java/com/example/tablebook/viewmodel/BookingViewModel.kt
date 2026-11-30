package com.example.tablebook.viewmodel

import androidx.lifecycle.ViewModel
import com.example.tablebook.model.Reservation
import com.example.tablebook.repository.BookingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Holds the reservation information shown on the Home screen.
data class BookingScreenState(
    val isLoading: Boolean = false,
    val reservations: List<Reservation> = emptyList(),
    val errorMessage: String? = null,
    val myReservation: Reservation? = null,
    val isReservationLoading: Boolean = false,
    val reservationErrorMessage: String? = null
) {
    val bookedTimes: Set<String>
        get() = reservations.map { it.time }.toSet()
}

data class ReservationCreationState(
    val isSubmitting: Boolean = false,
    val isSuccessful: Boolean = false,
    val errorMessage: String? = null
)

data class ReservationCancellationState(
    val isCancelling: Boolean = false,
    val isSuccessful: Boolean = false,
    val errorMessage: String? = null
)

class BookingViewModel : ViewModel() {
    private val repository = BookingRepository()

    private val _screenState = MutableStateFlow(BookingScreenState())
    val screenState: StateFlow<BookingScreenState> = _screenState.asStateFlow()

    private val _creationState = MutableStateFlow(ReservationCreationState())
    val creationState: StateFlow<ReservationCreationState> = _creationState.asStateFlow()

    private val _cancellationState = MutableStateFlow(ReservationCancellationState())
    val cancellationState: StateFlow<ReservationCancellationState> = _cancellationState.asStateFlow()

    private var lastLoadedDate: String? = null

    fun loadReservations(date: String) {
        lastLoadedDate = date
        _screenState.value = _screenState.value.copy(
            isLoading = true,
            errorMessage = null
        )

        repository.getReservationsForDate(date) { reservations, error ->
            _screenState.value = _screenState.value.copy(
                isLoading = false,
                reservations = reservations ?: emptyList(),
                errorMessage = error
            )
        }
    }

    fun loadMyActiveReservation() {
        _screenState.value = _screenState.value.copy(
            isReservationLoading = true,
            reservationErrorMessage = null
        )

        repository.getMyActiveReservation { reservation, error ->
            _screenState.value = _screenState.value.copy(
                myReservation = reservation,
                isReservationLoading = false,
                reservationErrorMessage = error
            )
        }
    }

    fun cancelReservation(reservationId: String) {
        if (_cancellationState.value.isCancelling) return

        _cancellationState.value = ReservationCancellationState(isCancelling = true)
        repository.cancelReservation(reservationId) { success, error ->
            _cancellationState.value = ReservationCancellationState(
                isSuccessful = success,
                errorMessage = error
            )
            if (success) {
                loadMyActiveReservation()
                lastLoadedDate?.let(::loadReservations)
            }
        }
    }

    fun confirmReservation(date: String, time: String) {
        if (_creationState.value.isSubmitting) return

        _creationState.value = ReservationCreationState(isSubmitting = true)
        repository.createReservation(date, time) { success, error ->
            _creationState.value = ReservationCreationState(
                isSuccessful = success,
                errorMessage = error
            )
        }
    }
}
