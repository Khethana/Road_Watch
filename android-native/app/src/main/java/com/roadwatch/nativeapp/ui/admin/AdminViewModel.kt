package com.roadwatch.nativeapp.ui.admin

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roadwatch.nativeapp.data.model.Report
import com.roadwatch.nativeapp.data.model.User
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
class AdminViewModel @Inject constructor(
    private val reportRepository: ReportRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _reports = MutableStateFlow<List<Report>>(emptyList())
    val reports: StateFlow<List<Report>> = _reports.asStateFlow()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isUpdating = MutableStateFlow(false)
    val isUpdating: StateFlow<Boolean> = _isUpdating.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        loadAllReports()
        loadCurrentUser()
    }

    private fun loadCurrentUser() {
        viewModelScope.launch {
            _currentUser.value = authRepository.getCurrentUser().getOrNull()
        }
    }

    private fun loadAllReports() {
        viewModelScope.launch {
            _isLoading.value = true
            val result = reportRepository.getAllReportsForAnalytics()
            if (result.isSuccess) {
                val sorted = result.getOrNull()?.sortedByDescending { it.createdAt } ?: emptyList()
                _reports.value = sorted
            }
            _isLoading.value = false
        }
    }

    fun updateStatus(
        context: Context,
        reportId: String,
        newStatus: String,
        note: String,
        assignedTo: String,
        proofImageUri: Uri?,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isUpdating.value = true
            val base64Proof = proofImageUri?.let { ImageUtils.compressToBase64(context, it) }
            val adminName = _currentUser.value?.name ?: "Municipal Admin"
            val result = reportRepository.updateReportStatus(
                reportId = reportId,
                newStatus = newStatus,
                note = note,
                assignedTo = assignedTo,
                resolutionImageBase64 = base64Proof,
                updatedBy = adminName
            )
            if (result.isSuccess) {
                val updated = result.getOrNull()
                if (updated != null) {
                    _reports.value = _reports.value.map {
                        if (it.id == reportId) updated else it
                    }
                }
                _snackbarMessage.value = if (newStatus == "resolved" || newStatus == "awaiting_approval") {
                    "Report #${reportId.take(8)} submitted for reporter approval"
                } else {
                    "Report #${reportId.take(8)} marked as ${newStatus.replace("_", " ")}"
                }
                onComplete()
            } else {
                _snackbarMessage.value = result.exceptionOrNull()?.message ?: "Failed to update status"
            }
            _isUpdating.value = false
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }
}
