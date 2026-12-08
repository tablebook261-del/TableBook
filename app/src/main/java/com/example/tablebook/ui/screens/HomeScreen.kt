package com.example.tablebook.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.tablebook.ui.components.ReservationCard
import com.example.tablebook.ui.components.ReservationDatePicker
import com.example.tablebook.ui.components.TimeSlotItem
import com.example.tablebook.ui.components.getTodayDateMillis
import com.example.tablebook.model.SlotStatus
import com.example.tablebook.model.reservationTimeSlots
import com.example.tablebook.viewmodel.BookingViewModel
import androidx.compose.runtime.collectAsState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun HomeScreen(
    onTimeSlotSelected: (String, String) -> Unit = { _, _ -> },
    onLogoutClick: () -> Unit = {}
) {
    var selectedDateMillis by remember {
        mutableLongStateOf(getTodayDateMillis())
    }
    val bookingViewModel: BookingViewModel = viewModel()
    val bookingState by bookingViewModel.screenState.collectAsState()
    val cancellationState by bookingViewModel.cancellationState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh the signed-in user's reservation whenever Home becomes visible.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                bookingViewModel.loadMyActiveReservation()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Load bookings whenever the selected date changes.
    LaunchedEffect(selectedDateMillis) {
        bookingViewModel.loadReservations(formatFirestoreDate(selectedDateMillis))
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TableBook",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Your table, your time",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onLogoutClick) {
                    Text(text = "Log out")
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Find your perfect time",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Choose a date and book one of the available slots.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            ReservationDatePicker(
                selectedDateMillis = selectedDateMillis,
                onDateSelected = { selectedDateMillis = it }
            )

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = "Choose your time",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Select an available reservation slot",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
            )

            if (bookingState.isLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator()
                }
            }

            bookingState.errorMessage?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            reservationTimeSlots.forEach { slot ->
                val status = when {
                    bookingState.isLoading -> "Loading..."
                    bookingState.errorMessage != null -> "Unavailable"
                    bookingState.bookedTimes.contains(slot.time) -> SlotStatus.BOOKED.displayName
                    else -> SlotStatus.AVAILABLE.displayName
                }

                TimeSlotItem(
                    time = slot.time,
                    status = status,
                    enabled = !bookingState.isLoading &&
                        bookingState.errorMessage == null &&
                        !bookingState.bookedTimes.contains(slot.time),
                    onClick = {
                        onTimeSlotSelected(
                            formatFirestoreDate(selectedDateMillis),
                            slot.time
                        )
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "My reservation",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "View or manage your current booking",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
            )

            ReservationCard(
                reservation = bookingState.myReservation,
                isLoading = bookingState.isReservationLoading,
                errorMessage = bookingState.reservationErrorMessage,
                isCancelling = cancellationState.isCancelling,
                cancellationErrorMessage = cancellationState.errorMessage,
                onCancelClick = bookingViewModel::cancelReservation
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

// Use the same date format for Firestore queries and saved reservations.
private fun formatFirestoreDate(dateMillis: Long): String {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.UK)
    dateFormat.timeZone = TimeZone.getTimeZone("UTC")
    return dateFormat.format(Date(dateMillis))
}
