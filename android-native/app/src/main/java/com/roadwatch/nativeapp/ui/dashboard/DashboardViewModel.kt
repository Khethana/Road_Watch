package com.roadwatch.nativeapp.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.DocumentSnapshot
import com.roadwatch.nativeapp.data.model.FilterState
import com.roadwatch.nativeapp.data.model.Report
import com.roadwatch.nativeapp.data.model.User
import com.roadwatch.nativeapp.data.repository.AuthRepository
import com.roadwatch.nativeapp.data.repository.ReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: ReportRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _reports = MutableStateFlow<List<Report>>(emptyList())
    val reports: StateFlow<List<Report>> = _reports.asStateFlow()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _scopeFilter = MutableStateFlow("all") // "all" or "mine"
    val scopeFilter: StateFlow<String> = _scopeFilter.asStateFlow()

    private val _quickStatusFilter = MutableStateFlow("all")
    val quickStatusFilter: StateFlow<String> = _quickStatusFilter.asStateFlow()

    private val _filters = MutableStateFlow(FilterState())
    val filters: StateFlow<FilterState> = _filters.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val visibleReports: StateFlow<List<Report>> = combine(
        _reports,
        _currentUser,
        _scopeFilter,
        _quickStatusFilter
    ) { list, user, scope, quickStatus ->
        list.filter { report ->
            val matchesScope = scope != "mine" || (user != null && report.reporterId == user.id)
            val matchesStatus = quickStatus == "all" || report.status.lowercase() == quickStatus
            matchesScope && matchesStatus
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val scopedReports: StateFlow<List<Report>> = combine(
        _reports,
        _currentUser,
        _scopeFilter
    ) { list, user, scope ->
        if (scope == "mine" && user != null) {
            list.filter { it.reporterId == user.id }
        } else {
            list
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val totalCount: StateFlow<Int> = scopedReports.map { it.size }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val criticalCount: StateFlow<Int> = scopedReports.map { list -> list.count { it.severity.lowercase() == "critical" } }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val resolvedCount: StateFlow<Int> = scopedReports.map { list -> list.count { it.status.lowercase() == "resolved" } }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val pendingCount: StateFlow<Int> = scopedReports.map { list -> list.count { it.status.lowercase() == "pending" } }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val myReportsCount: StateFlow<Int> = combine(_reports, _currentUser) { list, user ->
        if (user == null) 0 else list.count { it.reporterId == user.id }
    }.stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val awaitingVerificationCount: StateFlow<Int> = combine(_reports, _currentUser) { list, user ->
        if (user == null) 0
        else list.count {
            it.reporterId == user.id &&
                (it.status.lowercase() == "awaiting_approval" ||
                    (it.status.lowercase() == "resolved" && !it.verifiedByReporter))
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, 0)

    private var lastDocument: DocumentSnapshot? = null
    private var hasMoreData = true
    private val pageSize = 500L

    init {
        loadCurrentUser()
        loadReports(reset = true)
    }

    private fun loadCurrentUser() {
        viewModelScope.launch {
            _currentUser.value = authRepository.getCurrentUser().getOrNull()
        }
    }

    fun setScopeFilter(scope: String) {
        _scopeFilter.value = scope
    }

    fun setQuickStatusFilter(status: String) {
        _quickStatusFilter.value = status
    }

    fun applyFilters(newFilters: FilterState) {
        _filters.value = newFilters
        loadReports(reset = true)
    }

    fun loadMore() {
        if (!hasMoreData || _isLoading.value) return
        loadReports(reset = false)
    }

    private fun loadReports(reset: Boolean) {
        if (reset) {
            _reports.value = emptyList()
            lastDocument = null
            hasMoreData = true
        }

        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.getReports(_filters.value, pageSize, lastDocument)

            if (result.isSuccess) {
                val (newReports, nextDoc) = result.getOrNull()!!
                _reports.value = if (reset) newReports else _reports.value + newReports
                lastDocument = nextDoc
                hasMoreData = newReports.size.toLong() == pageSize
            } else {
                hasMoreData = false
            }
            _isLoading.value = false
        }
    }

    fun upvoteReport(reportId: String) {
        viewModelScope.launch {
            repository.upvoteReport(reportId)
            val updatedList = _reports.value.map {
                if (it.id == reportId) it.copy(upvotes = it.upvotes + 1) else it
            }
            _reports.value = updatedList
        }
    }

    fun verifyResolution(reportId: String) {
        viewModelScope.launch {
            val userName = _currentUser.value?.name ?: "Reporter"
            val result = repository.verifyResolution(reportId, userName)
            if (result.isSuccess) {
                val updated = result.getOrNull()
                if (updated != null) {
                    _reports.value = _reports.value.map { if (it.id == reportId) updated else it }
                }
                _snackbarMessage.value = "Repair approved! Report is now marked Resolved."
            } else {
                _snackbarMessage.value = result.exceptionOrNull()?.message ?: "Could not approve repair"
            }
        }
    }

    fun reopenReport(reportId: String, reason: String) {
        viewModelScope.launch {
            val userName = _currentUser.value?.name ?: "Reporter"
            val result = repository.reopenReport(reportId, reason, userName)
            if (result.isSuccess) {
                val updated = result.getOrNull()
                if (updated != null) {
                    _reports.value = _reports.value.map { if (it.id == reportId) updated else it }
                }
                _snackbarMessage.value = "Fix rejected. Report returned to Pending."
            } else {
                _snackbarMessage.value = result.exceptionOrNull()?.message ?: "Could not reopen report"
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }
}
