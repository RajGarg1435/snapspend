package com.rajgarg.snapspend.ui.screens

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rajgarg.snapspend.R
import com.rajgarg.snapspend.ui.components.createReceiptPhotoUri
import com.rajgarg.snapspend.ui.components.formatDate
import com.rajgarg.snapspend.ui.components.todayUtcMillis
import com.rajgarg.snapspend.ui.viewmodels.AddEditUiState
import com.rajgarg.snapspend.ui.viewmodels.AmountError
import com.rajgarg.snapspend.ui.viewmodels.NOTE_MAX_LENGTH
import com.rajgarg.snapspend.ui.viewmodels.ScanResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val DAY_MILLIS = 86_400_000L

// The keyboard animates open; wait a moment so the field is scrolled into the final, smaller area.
private const val KEYBOARD_SETTLE_MILLIS = 300L

@StringRes
private fun AmountError.messageRes(): Int = when (this) {
    AmountError.Empty -> R.string.error_amount_empty
    AmountError.Invalid -> R.string.error_amount_invalid
    AmountError.NotPositive -> R.string.error_amount_zero
    AmountError.TooLarge -> R.string.error_amount_large
}

@StringRes
private fun ScanResult.messageRes(): Int = when (this) {
    ScanResult.Filled -> R.string.scan_filled
    ScanResult.FilledGuess -> R.string.scan_filled_guess
    ScanResult.NoAmount -> R.string.scan_no_amount
    ScanResult.Failed -> R.string.scan_failed
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class,
    ExperimentalFoundationApi::class
)
@Composable
fun AddEditScreen(
    uiState: AddEditUiState,
    onAmountChange: (String) -> Unit,
    onCategorySelected: (Long) -> Unit,
    onDateSelected: (Long) -> Unit,
    onNoteChange: (String) -> Unit,
    onReceiptSelected: (Uri) -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    // System photo picker: no storage permission needed.
    val pickReceipt = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onReceiptSelected(uri)
    }
    val context = LocalContext.current

    // Uri of the photo being taken; saved so it survives rotation while the camera is open.
    var pendingPhotoUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    // True when the phone has no camera app that can take the photo.
    var cameraUnavailable by rememberSaveable { mutableStateOf(false) }
    val takePhoto = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val photoUri = pendingPhotoUri
        if (success && photoUri != null) onReceiptSelected(photoUri)
        pendingPhotoUri = null
    }

    // Used to scroll the note field into view when the keyboard opens.
    val scope = rememberCoroutineScope()
    val noteBringIntoView = remember { BringIntoViewRequester() }

    if (uiState.isLoading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        val amountErrorText = uiState.amountError?.let { stringResource(it.messageRes()) }

        Column(
            modifier = modifier
                .fillMaxSize()
                .imePadding() // shrink the scrollable area by the keyboard height
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(
                    if (uiState.isEdit) R.string.title_edit_expense else R.string.title_add_expense
                ),
                style = MaterialTheme.typography.headlineSmall
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        cameraUnavailable = false
                        val photoUri = createReceiptPhotoUri(context)
                        pendingPhotoUri = photoUri
                        try {
                            takePhoto.launch(photoUri)
                        } catch (e: ActivityNotFoundException) {
                            // No camera app installed: do not crash, point to the gallery instead.
                            pendingPhotoUri = null
                            cameraUnavailable = true
                        }
                    },
                    enabled = !uiState.isScanning,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = stringResource(R.string.action_take_photo))
                }
                OutlinedButton(
                    onClick = {
                        pickReceipt.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !uiState.isScanning,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = stringResource(R.string.action_pick_photo))
                }
            }
            if (cameraUnavailable) {
                Text(
                    text = stringResource(R.string.error_camera_unavailable),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (uiState.isScanning) {
                Text(
                    text = stringResource(R.string.scan_reading),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            uiState.scanResult?.let { result ->
                Text(
                    text = stringResource(result.messageRes()),
                    color = when (result) {
                        ScanResult.Filled -> MaterialTheme.colorScheme.primary
                        ScanResult.FilledGuess -> MaterialTheme.colorScheme.tertiary
                        ScanResult.NoAmount, ScanResult.Failed -> MaterialTheme.colorScheme.error
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }

            OutlinedTextField(
                value = uiState.amountText,
                onValueChange = onAmountChange,
                label = { Text(text = stringResource(R.string.label_amount)) },
                isError = amountErrorText != null,
                supportingText = {
                    if (amountErrorText != null) Text(text = amountErrorText)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = stringResource(R.string.label_category),
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.categories.forEach { category ->
                    FilterChip(
                        selected = category.id == uiState.selectedCategoryId,
                        onClick = { onCategorySelected(category.id) },
                        label = { Text(text = category.name) }
                    )
                }
            }
            if (uiState.categoryError) {
                Text(
                    text = stringResource(R.string.error_category_required),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Quick date chips: one tap for the most common days. Dates are UTC-midnight millis.
            val today = todayUtcMillis()
            val yesterday = today - DAY_MILLIS
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = uiState.dateMillis == today,
                    onClick = { onDateSelected(today) },
                    label = { Text(text = stringResource(R.string.date_today)) }
                )
                FilterChip(
                    selected = uiState.dateMillis == yesterday,
                    onClick = { onDateSelected(yesterday) },
                    label = { Text(text = stringResource(R.string.date_yesterday)) }
                )
            }
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = stringResource(R.string.button_date, formatDate(uiState.dateMillis)))
            }
            if (uiState.dateError) {
                Text(
                    text = stringResource(R.string.error_date_future),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            OutlinedTextField(
                value = uiState.note,
                onValueChange = onNoteChange,
                label = { Text(text = stringResource(R.string.label_note)) },
                supportingText = {
                    Text(
                        text = stringResource(
                            R.string.note_counter,
                            uiState.note.length,
                            NOTE_MAX_LENGTH
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End
                    )
                },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(noteBringIntoView)
                    .onFocusEvent { focusState ->
                        if (focusState.isFocused) {
                            scope.launch {
                                delay(KEYBOARD_SETTLE_MILLIS)
                                noteBringIntoView.bringIntoView()
                            }
                        }
                    }
            )

            if (uiState.saveFailed) {
                Text(
                    text = stringResource(R.string.error_save_failed),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Button(
                onClick = onSaveClick,
                enabled = !uiState.isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = stringResource(R.string.action_save))
            }
        }

        if (showDatePicker) {
            val pickerState = rememberDatePickerState(
                initialSelectedDateMillis = uiState.dateMillis,
                selectableDates = object : SelectableDates {
                    // Only today and past dates can be picked.
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                        utcTimeMillis <= todayUtcMillis()
                }
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        pickerState.selectedDateMillis?.let(onDateSelected)
                        showDatePicker = false
                    }) {
                        Text(text = stringResource(R.string.action_ok))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) {
                        Text(text = stringResource(R.string.action_cancel))
                    }
                }
            ) {
                DatePicker(state = pickerState)
            }
        }
    }
}