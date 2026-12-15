import React, { useEffect, useMemo, useState } from 'react';
import { motion } from 'framer-motion';
import { MapPin, AlertTriangle, CheckCircle, Clock, UserCheck, ShieldCheck } from 'lucide-react';
import toast from 'react-hot-toast';
import { useAppDispatch, useAppSelector } from '../store/hooks';
import { fetchReportsThunk, verifyResolutionThunk, reopenReportThunk } from '../store/slices/reportSlice';
import { openModal, closeModal } from '../store/slices/uiSlice';
import { pageVariants, cardVariants } from '../utils/animations';

import StatsWidget from '../components/ui/StatsWidget';
import SkeletonLoader from '../components/ui/SkeletonLoader';
import EmptyState from '../components/ui/EmptyState';
import ErrorState from '../components/ui/ErrorState';
import ReportCard from '../components/ReportCard';
import MapView from '../components/map/MapView';
import ReportDetailModal from '../components/ReportDetailModal';
import Button from '../components/ui/Button';
import { Report } from '../types';

export const Dashboard = () => {
  const dispatch = useAppDispatch();
  const { reports, isLoading, error } = useAppSelector(state => state.reports);
  const filters = useAppSelector(state => state.filters);
  const { activeModal, modalData } = useAppSelector(state => state.ui);
  const { user } = useAppSelector(state => state.auth);

  const [scopeFilter, setScopeFilter] = useState<'all' | 'mine'>('all');
  const [statusFilter, setStatusFilter] = useState<'all' | Report['status']>('all');

  useEffect(() => {
    dispatch(fetchReportsThunk({ filters, limit: 500 }));
  }, [dispatch, filters]);

  const userId = user?.id;

  const myReportsCount = useMemo(() => {
    if (!userId) return 0;
    return reports.filter(r => r.reporterId === userId).length;
  }, [reports, userId]);

  const awaitingVerificationCount = useMemo(() => {
    if (!userId) return 0;
    return reports.filter(
      r =>
        r.reporterId === userId &&
        (r.status === 'awaiting_approval' || (r.status === 'resolved' && !r.verifiedByReporter))
    ).length;
  }, [reports, userId]);

  const visibleReports = useMemo(() => {
    return reports.filter(r => {
      if (scopeFilter === 'mine' && r.reporterId !== userId) return false;
      if (statusFilter !== 'all' && r.status !== statusFilter) return false;
      return true;
    });
  }, [reports, scopeFilter, statusFilter, userId]);

  // Derived stats for current scope
  const stats = useMemo(() => {
    const base = scopeFilter === 'mine'
      ? reports.filter(r => r.reporterId === userId)
      : reports;
    if (!base.length) return null;
    const critical = base.filter(r => r.severity === 'critical').length;
    const resolved = base.filter(r => r.status === 'resolved').length;
    const pending = base.filter(r => r.status === 'pending').length;

    return {
      total: base.length,
      critical,
      resolved,
      pending
    };
  }, [reports, scopeFilter, userId]);

  const handleReportClick = (report: Report) => {
    dispatch(openModal({ name: 'reportDetails', data: report }));
  };

  const handleModalClose = () => {
    dispatch(closeModal());
  };

  const handleVerifyResolution = async (id: string) => {
    try {
      await dispatch(
        verifyResolutionThunk({ id, verifiedBy: user?.name || 'Reporter' })
      ).unwrap();
      toast.success('Repair approved! Report is now marked Resolved.');
    } catch (err) {
      toast.error(typeof err === 'string' ? err : 'Could not approve repair');
    }
  };

  const handleReopenReport = async (id: string, reason: string) => {
    try {
      await dispatch(
        reopenReportThunk({ id, reason, reopenedBy: user?.name || 'Reporter' })
      ).unwrap();
      toast.success('Fix rejected. Report returned to Pending.');
    } catch (err) {
      toast.error(typeof err === 'string' ? err : 'Could not reopen report');
    }
  };

  if (error) {
    return (
      <div className="h-full flex items-center justify-center">
        <ErrorState onRetry={() => dispatch(fetchReportsThunk({ filters, limit: 500 }))} />
      </div>
    );
  }

  const modalReport = modalData as Report | null;
  const selectedReport = modalReport
    ? reports.find(r => r.id === modalReport.id) || modalReport
    : null;

  return (
    <motion.div
      variants={pageVariants}
      initial="hidden"
      animate="visible"
      exit="exit"
      className="space-y-6"
    >
      <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4">
        <div>
          <h1 className="text-2xl font-bold text-text-primary">Dashboard</h1>
          <p className="text-text-secondary">Overview of city road conditions</p>
        </div>

        {/* All Reports / My Reports Scope Switch */}
        <div className="inline-flex rounded-xl bg-surface border border-border p-1">
          <button
            type="button"
            onClick={() => setScopeFilter('all')}
            className={`px-3.5 py-1.5 rounded-lg text-sm font-medium transition-colors ${
              scopeFilter === 'all'
                ? 'bg-primary text-white shadow-sm'
                : 'text-text-secondary hover:text-text-primary'
            }`}
          >
            All Reports ({reports.length})
          </button>
          <button
            type="button"
            onClick={() => setScopeFilter('mine')}
            className={`px-3.5 py-1.5 rounded-lg text-sm font-medium transition-colors flex items-center gap-1.5 ${
              scopeFilter === 'mine'
                ? 'bg-primary text-white shadow-sm'
                : 'text-text-secondary hover:text-text-primary'
            }`}
          >
            <UserCheck size={15} />
            My Reports ({myReportsCount})
          </button>
        </div>
      </div>

      {/* Verification Callout Banner for Citizen */}
      {awaitingVerificationCount > 0 && (
        <div className="bg-info/10 border border-info/30 rounded-xl p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex items-center gap-3">
            <div className="p-2 rounded-lg bg-info/15 text-info shrink-0">
              <ShieldCheck size={20} />
            </div>
            <div>
              <p className="text-sm font-semibold text-text-primary">
                {awaitingVerificationCount} of your reported issue{awaitingVerificationCount > 1 ? 's' : ''} awaiting your approval
              </p>
              <p className="text-xs text-text-secondary">
                Review the repair proof and approve to mark it Resolved, or reject to return it to Pending.
              </p>
            </div>
          </div>
          <Button
            type="button"
            size="sm"
            variant="outline"
            onClick={() => {
              setScopeFilter('mine');
              setStatusFilter('awaiting_approval');
            }}
          >
            Review & Approve
          </Button>
        </div>
      )}

      {/* Stats Row */}
      {isLoading && !reports.length ? (
        <SkeletonLoader variant="stat" />
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <StatsWidget 
            title={scopeFilter === 'mine' ? 'My Total Reports' : 'Total Reports'} 
            value={stats?.total || 0} 
            icon={MapPin} 
            iconColor="text-primary"
            isLoading={isLoading}
          />
          <StatsWidget 
            title="Critical Issues" 
            value={stats?.critical || 0} 
            icon={AlertTriangle} 
            iconColor="text-danger"
            isLoading={isLoading}
          />
          <StatsWidget 
            title="Resolved" 
            value={stats?.resolved || 0} 
            icon={CheckCircle} 
            iconColor="text-success"
            isLoading={isLoading}
          />
          <StatsWidget 
            title="Pending Actions" 
            value={stats?.pending || 0} 
            icon={Clock} 
            iconColor="text-warning"
            isLoading={isLoading}
          />
        </div>
      )}

      {/* Quick Status Filters */}
      <div className="flex flex-wrap items-center gap-2">
        {(
          [
            { key: 'all', label: 'All Statuses' },
            { key: 'pending', label: 'Pending' },
            { key: 'in_progress', label: 'In Progress' },
            { key: 'awaiting_approval', label: 'Awaiting Approval' },
            { key: 'resolved', label: 'Resolved' },
          ] as const
        ).map((pill) => (
          <button
            key={pill.key}
            type="button"
            onClick={() => setStatusFilter(pill.key)}
            className={`px-3 py-1.5 rounded-full text-xs font-medium border transition-colors ${
              statusFilter === pill.key
                ? 'bg-primary/15 text-primary border-primary/40'
                : 'bg-surface text-text-secondary border-border hover:bg-elevated hover:text-text-primary'
            }`}
          >
            {pill.label}
          </button>
        ))}
      </div>

      {/* Main Content Area */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Map View */}
        <div className="lg:col-span-2 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-semibold text-text-primary">Live Map</h2>
            <div className="text-sm text-text-muted" aria-live="polite">
              Showing {visibleReports.length} reports
            </div>
          </div>
          {isLoading && !reports.length ? (
            <SkeletonLoader variant="chart" />
          ) : (
            <MapView 
              reports={visibleReports} 
              height="500px" 
              onMarkerClick={handleReportClick} 
            />
          )}
        </div>

        {/* Recent Reports List */}
        <div className="space-y-4 flex flex-col h-[544px]"> {/* matching map height + header */}
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-semibold text-text-primary">
              {scopeFilter === 'mine' ? 'My Reports' : 'Recent Reports'}
            </h2>
          </div>
          
          <div className="flex-1 overflow-y-auto custom-scrollbar bg-surface border border-border rounded-xl p-4">
            {isLoading && !reports.length ? (
              <SkeletonLoader variant="list" />
            ) : visibleReports.length === 0 ? (
              <EmptyState 
                icon={MapPin} 
                title="No reports found" 
                description={
                  scopeFilter === 'mine'
                    ? 'You have not submitted any reports matching this status yet.'
                    : 'Try adjusting your filters or be the first to report in this area.'
                }
              />
            ) : (
              <div className="space-y-4" role="list">
                {visibleReports.map((report, i) => (
                  <motion.div
                    key={report.id}
                    custom={i}
                    variants={cardVariants}
                    initial="hidden"
                    animate="visible"
                    role="listitem"
                  >
                    <ReportCard 
                      report={report} 
                      onClick={handleReportClick}
                      isOwnReport={Boolean(user?.id && report.reporterId === user.id)}
                    />
                  </motion.div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Detail Modal */}
      <ReportDetailModal
        isOpen={activeModal === 'reportDetails'}
        report={selectedReport}
        onClose={handleModalClose}
        currentUser={user}
        onVerify={handleVerifyResolution}
        onReopen={handleReopenReport}
      />
    </motion.div>
  );
};

export default Dashboard;
