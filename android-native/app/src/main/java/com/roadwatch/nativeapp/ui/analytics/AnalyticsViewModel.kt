package com.roadwatch.nativeapp.ui.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roadwatch.nativeapp.data.model.SpendingRecord
import com.roadwatch.nativeapp.data.repository.ReportRepository
import com.roadwatch.nativeapp.data.repository.SpendingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class AnalyticsData(
    val totalReports: Int = 0,
    val resolvedReports: Int = 0,
    val pendingIssues: Int = 0,
    val avgResolutionDays: Int = 18, // Mocked 18 days for now
    val budgetUtilizedPercent: Int = 0,
    val activeContractors: Int = 0,
    val resolutionRate: Map<String, Int> = emptyMap(),
    val areaDamage: Map<String, Int> = emptyMap(),
    val budgetData: List<SpendingRecord> = emptyList(),
    val complaintTrendReported: Map<String, Int> = emptyMap(),
    val complaintTrendResolved: Map<String, Int> = emptyMap()
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val reportRepository: ReportRepository,
    private val spendingRepository: SpendingRepository
) : ViewModel() {

    private val _analyticsData = MutableStateFlow(AnalyticsData())
    val analyticsData: StateFlow<AnalyticsData> = _analyticsData.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            _isLoading.value = true
            val reportsResult = reportRepository.getAllReportsForAnalytics()
            val spendingResult = spendingRepository.getAllSpending()

            if (reportsResult.isSuccess && spendingResult.isSuccess) {
                val reports = reportsResult.getOrNull() ?: emptyList()
                val spending = spendingResult.getOrNull() ?: emptyList()

                val resolved = reports.count { it.status.lowercase() == "resolved" }
                val pending = reports.count { it.status.lowercase() == "pending" }
                
                val resolutionRate = reports.groupingBy { it.status.lowercase() }.eachCount()
                val areaDamage = reports.groupingBy { it.area }.eachCount()
                
                // Active contractors
                val contractors = spending.map { it.contractor }.filter { it.isNotBlank() }.distinct().size
                
                // Budget calculation
                val totalAllocated = spending.sumOf { it.allocated }
                val totalSpent = spending.sumOf { it.spent }
                val budgetPercent = if (totalAllocated > 0) ((totalSpent / totalAllocated) * 100).toInt() else 0
                
                // Group by month for complaint trend
                val parseFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
                val displayFormat = SimpleDateFormat("MMM", Locale.getDefault())
                
                val trendReported = mutableMapOf<String, Int>()
                val trendResolved = mutableMapOf<String, Int>()
                
                reports.forEach { report ->
                    try {
                        val date = parseFormat.parse(report.createdAt) ?: Date()
                        val month = displayFormat.format(date)
                        trendReported[month] = trendReported.getOrDefault(month, 0) + 1
                        
                        if (report.status.lowercase() == "resolved") {
                            trendResolved[month] = trendResolved.getOrDefault(month, 0) + 1
                        }
                    } catch (e: Exception) {
                        // ignore
                    }
                }

                _analyticsData.value = AnalyticsData(
                    totalReports = reports.size,
                    resolvedReports = resolved,
                    pendingIssues = pending,
                    avgResolutionDays = 18, // Mock as per web
                    budgetUtilizedPercent = budgetPercent,
                    activeContractors = contractors,
                    resolutionRate = resolutionRate,
                    areaDamage = areaDamage.entries.sortedByDescending { it.value }.take(5).associate { it.key to it.value },
                    budgetData = spending,
                    complaintTrendReported = trendReported,
                    complaintTrendResolved = trendResolved
                )
            }
            _isLoading.value = false
        }
    }
}
