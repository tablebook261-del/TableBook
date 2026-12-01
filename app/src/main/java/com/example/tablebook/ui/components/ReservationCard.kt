package com.example.tablebook.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.tablebook.model.Reservation

@Composable
fun ReservationCard(
    reservation: Reservation?,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    isCancelling: Boolean = false,
    cancellationErrorMessage: String? = null,
    onCancelClick: (String) -> Unit = {}
) {
    var showCancellationDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator()
                    Text(
                        text = "Loading your reservation...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                errorMessage != null -> {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                reservation == null -> {
                    Text(
                        text = "No active reservation",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Your confirmed reservation will appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                else -> {
                    Text(
                        text = "Reservation confirmed",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "TableBook Restaurant",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Date: ${reservation.date}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Time: ${reservation.time}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    cancellationErrorMessage?.let { message ->
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Button(
                        onClick = { showCancellationDialog = true },
                        enabled = !isCancelling,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isCancelling) {
                            CircularProgressIndicator(
                                modifier = Modifier.padding(end = 8.dp),
                                strokeWidth = 2.dp
                            )
                        }
                        Text(text = if (isCancelling) "Cancelling..." else "Cancel Reservation")
                    }
                }
            }
        }
    }

    if (showCancellationDialog && reservation != null) {
        AlertDialog(
            onDismissRequest = { showCancellationDialog = false },
            title = {
                Text(
                    text = "Cancel reservation?",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to cancel your reservation for ${reservation.date} at ${reservation.time}? This action cannot be undone."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancellationDialog = false
                        onCancelClick(reservation.reservationId)
                    }
                ) {
                    Text("Yes, cancel")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancellationDialog = false }) {
                    Text("Keep reservation")
                }
            }
        )
    }
}
