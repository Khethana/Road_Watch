package com.roadwatch.nativeapp.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roadwatch.nativeapp.data.model.Report
import com.roadwatch.nativeapp.data.repository.ReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AdminViewModel @Inject constructor(
    private val reportRepository: ReportRepository
) : ViewModel() {

    private val _reports = MutableStateFlow<List<Report>>(emptyList())
    val reports: StateFlow<List<Report>> = _reports.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        loadAllReports()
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

    fun updateStatus(reportId: String, newStatus: String) {
        viewModelScope.launch {
            val result = reportRepository.updateReportStatus(reportId, newStatus)
            if (result.isSuccess) {
                _reports.value = _reports.value.map {
                    if (it.id == reportId) it.copy(status = newStatus.lowercase()) else it
                }
                _snackbarMessage.value = "Report #${reportId.take(8)} status changed to $newStatus"
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }
}
