package com.roadwatch.nativeapp.ui.report

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roadwatch.nativeapp.data.model.Report
import com.roadwatch.nativeapp.data.model.StatusHistoryEntry
import com.roadwatch.nativeapp.data.repository.AuthRepository
import com.roadwatch.nativeapp.data.repository.ReportRepository
import com.roadwatch.nativeapp.utils.ImageUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReportViewModel @Inject constructor(
    private val reportRepository: ReportRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    fun submitReport(
        context: Context,
        title: String,
        description: String,
        severity: String,
        state: String,
        city: String,
        area: String,
        lat: Double,
        lng: Double,
        imageUri: Uri?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (title.isBlank() || description.isBlank() || area.isBlank() || imageUri == null) {
            onError("Please fill all fields and select an image")
            return
        }

        viewModelScope.launch {
            _isSubmitting.value = true
            
            // 1. Get current user
            val userResult = authRepository.getCurrentUser()
            val user = userResult.getOrNull()
            
            if (user == null) {
                onError("Authentication error")
                _isSubmitting.value = false
                return@launch
            }

            // 2. Compress image to base64
            val base64Image = ImageUtils.compressToBase64(context, imageUri)
            if (base64Image == null) {
                onError("Failed to process image")
                _isSubmitting.value = false
                return@launch
            }

            // 3. Create Report object
            val isoDate = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }.format(java.util.Date())

            val report = Report(
                title = title,
                description = description,
                severity = severity.lowercase(),
                status = "pending",
                state = state,
                city = city,
                area = area,
                lat = lat,
                lng = lng,
                reporter = user.name,
                reporterId = user.id,
                image = base64Image,
                ward = user.ward,
                date = isoDate.split("T")[0],
                createdAt = isoDate,
                updatedAt = isoDate,
                statusHistory = listOf(
                    StatusHistoryEntry(
                        status = "pending",
                        changedAt = isoDate,
                        changedBy = user.name,
                        note = "Issue reported"
                    )
                )
            )

            // 4. Save to Firestore
            val result = reportRepository.createReport(report)
            if (result.isSuccess) {
                onSuccess()
            } else {
                onError(result.exceptionOrNull()?.message ?: "Submission failed")
            }
            
            _isSubmitting.value = false
        }
    }
}
