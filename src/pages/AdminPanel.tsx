import React, { useEffect, useMemo, useState } from 'react';
import { motion } from 'framer-motion';
import { Shield, ChevronDown, ChevronUp, Search, Eye, ShieldCheck, Camera, ChevronLeft, ChevronRight } from 'lucide-react';
import toast from 'react-hot-toast';

import { useAppDispatch, useAppSelector } from '../store/hooks';
import { fetchReportsThunk, updateStatusThunk } from '../store/slices/reportSlice';
import { useDebounce } from '../hooks/useDebounce';
import { pageVariants } from '../utils/animations';
import { Report } from '../types';
import { formatDate } from '../utils/formatters';

import Card from '../components/ui/Card';
import Badge from '../components/ui/Badge';
import Button from '../components/ui/Button';
import SkeletonLoader from '../components/ui/SkeletonLoader';
import EmptyState from '../components/ui/EmptyState';
import StatusUpdateModal from '../components/admin/StatusUpdateModal';
import ReportDetailModal from '../components/ReportDetailModal';

interface SortIconProps {
  field: keyof Report;
  sortField: keyof Report;
  sortDirection: 'asc' | 'desc';
}

const ADMIN_PAGE_SIZE = 10;

const SortIcon = ({ field, sortField, sortDirection }: SortIconProps) => {
  if (sortField !== field) return null;
  return sortDirection === 'asc' ? <ChevronUp size={16} className="ml-1 inline" /> : <ChevronDown size={16} className="ml-1 inline" />;
};

export const AdminPanel = () => {
  const dispatch = useAppDispatch();
  const { reports, isLoading } = useAppSelector(state => state.reports);
  const { user } = useAppSelector(state => state.auth);

  const [sortField, setSortField] = useState<keyof Report>('createdAt');
  const [sortDirection, setSortDirection] = useState<'asc' | 'desc'>('desc');
  const [searchQuery, setSearchQuery] = useState('');
  const debouncedSearch = useDebounce(searchQuery, 200);
  const [statusFilter, setStatusFilter] = useState<'all' | Report['status']>('all');
  const [severityFilter, setSeverityFilter] = useState<'all' | Report['severity']>('all');
  const [currentPage, setCurrentPage] = useState(1);

  const [pendingUpdate, setPendingUpdate] = useState<{ report: Report; targetStatus: Report['status'] } | null>(null);
  const [isUpdating, setIsUpdating] = useState(false);
  const [inspectReportId, setInspectReportId] = useState<string | null>(null);

  useEffect(() => {
    dispatch(fetchReportsThunk({ limit: 500 }));
  }, [dispatch]);

  const counts = useMemo(() => {
    return {
      all: reports.length,
      pending: reports.filter(r => r.status === 'pending').length,
      in_progress: reports.filter(r => r.status === 'in_progress').length,
      awaiting_approval: reports.filter(r => r.status === 'awaiting_approval').length,
      resolved: reports.filter(r => r.status === 'resolved').length,
    };
  }, [reports]);

  const handleSort = (field: keyof Report) => {
    if (field === sortField) {
      setSortDirection(prev => prev === 'asc' ? 'desc' : 'asc');
    } else {
      setSortField(field);
      setSortDirection('desc');
    }
  };

  const handleStatusSelect = (report: Report, newStatus: Report['status']) => {
    if (newStatus === report.status) return;
    setPendingUpdate({ report, targetStatus: newStatus });
  };

  const handleConfirmStatusUpdate = async (data: {
    status: Report['status'];
    note: string;
    assignedTo: string;
    resolutionImage: File | null;
  }) => {
    if (!pendingUpdate) return;
    setIsUpdating(true);
    try {
      await dispatch(
        updateStatusThunk({
          id: pendingUpdate.report.id,
          status: data.status,
          note: data.note,
          assignedTo: data.assignedTo,
          resolutionImage: data.resolutionImage,
          updatedBy: user?.name || 'Municipal Admin',
        })
      ).unwrap();
      toast.success(
        data.status === 'awaiting_approval'
          ? `Report #${pendingUpdate.report.id.substring(0, 8)} submitted for ${pendingUpdate.report.reporter}'s approval`
          : `Report #${pendingUpdate.report.id.substring(0, 8)} marked as ${data.status.replace(/_/g, ' ')}`
      );
      setPendingUpdate(null);
    } catch (err) {
      toast.error(typeof err === 'string' ? err : 'Failed to update status');
    } finally {
      setIsUpdating(false);
    }
  };

  const filteredAndSortedReports = useMemo(() => {
    const q = debouncedSearch.trim().toLowerCase();

    const filtered = reports.filter((r) => {
      if (statusFilter !== 'all' && r.status !== statusFilter) return false;
      if (severityFilter !== 'all' && r.severity !== severityFilter) return false;
      if (q) {
        const haystack = [r.id, r.title, r.area, r.city, r.reporter, r.assignedTo || '']
          .join(' ')
          .toLowerCase();
        if (!haystack.includes(q)) return false;
      }
      return true;
    });

    return filtered.sort((a, b) => {
      const valA = a[sortField] ?? '';
      const valB = b[sortField] ?? '';

      if (typeof valA === 'string' && typeof valB === 'string') {
        return sortDirection === 'asc' ? valA.localeCompare(valB) : valB.localeCompare(valA);
      }
      if (valA < valB) return sortDirection === 'asc' ? -1 : 1;
      if (valA > valB) return sortDirection === 'asc' ? 1 : -1;
      return 0;
    });
  }, [reports, debouncedSearch, statusFilter, severityFilter, sortField, sortDirection]);

  const totalPages = Math.max(1, Math.ceil(filteredAndSortedReports.length / ADMIN_PAGE_SIZE));
  const safePage = Math.min(currentPage, totalPages);
  const paginatedReports = filteredAndSortedReports.slice(
    (safePage - 1) * ADMIN_PAGE_SIZE,
    safePage * ADMIN_PAGE_SIZE
  );

  const inspectedReport = inspectReportId
    ? reports.find((r) => r.id === inspectReportId) || null
    : null;

  return (
    <motion.div
      variants={pageVariants}
      initial="hidden"
      animate="visible"
      exit="exit"
      className="space-y-6 pb-10"
    >
      <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center space-y-4 sm:space-y-0">
        <div className="flex items-center">
          <div className="p-2 bg-primary/10 text-primary rounded-lg mr-3 border border-primary/20">
            <Shield size={24} />
          </div>
          <div>
            <h1 className="text-2xl font-bold text-text-primary">Admin Control Panel</h1>
            <p className="text-text-secondary">Manage, assign, and resolve civic reports with proof</p>
          </div>
        </div>
      </div>

      {/* Status Filter Summary Pills */}
      <div className="flex flex-wrap gap-2">
        {(
          [
            { key: 'all', label: 'All Reports', count: counts.all },
            { key: 'pending', label: 'Pending', count: counts.pending },
            { key: 'in_progress', label: 'In Progress', count: counts.in_progress },
            { key: 'awaiting_approval', label: 'Awaiting Approval', count: counts.awaiting_approval },
            { key: 'resolved', label: 'Resolved', count: counts.resolved },
          ] as const
        ).map((tab) => (
          <button
            key={tab.key}
            type="button"
            onClick={() => {
              setStatusFilter(tab.key);
              setCurrentPage(1);
            }}
            className={`px-3.5 py-2 rounded-xl text-sm font-medium border transition-colors flex items-center gap-2 ${
              statusFilter === tab.key
                ? 'bg-primary/15 text-primary border-primary/30'
                : 'bg-surface text-text-secondary border-border hover:bg-elevated hover:text-text-primary'
            }`}
          >
            <span>{tab.label}</span>
            <span className="text-xs px-2 py-0.5 rounded-full bg-elevated text-text-primary">
              {tab.count}
            </span>
          </button>
        ))}
      </div>

      <Card className="overflow-hidden">
        <div className="p-4 border-b border-border flex flex-col sm:flex-row sm:items-center justify-between gap-3 bg-surface">
          <div className="relative w-full sm:max-w-sm">
            <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-text-muted" size={18} />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => {
                setSearchQuery(e.target.value);
                setCurrentPage(1);
              }}
              placeholder="Search title, area, reporter, ID..."
              aria-label="Search reports"
              className="w-full pl-10 pr-4 py-2 bg-elevated border border-border rounded-lg text-sm text-text-primary placeholder:text-text-muted focus:outline-none focus:ring-2 focus:ring-primary"
            />
          </div>
          <div className="flex items-center gap-3">
            <select
              value={severityFilter}
              onChange={(e) => {
                setSeverityFilter(e.target.value as 'all' | Report['severity']);
                setCurrentPage(1);
              }}
              aria-label="Filter by severity"
              className="text-sm font-medium text-text-primary bg-elevated border border-border rounded-lg px-3 py-2 focus:outline-none focus:ring-2 focus:ring-primary cursor-pointer"
            >
              <option value="all">All Severities</option>
              <option value="critical">Critical</option>
              <option value="moderate">Moderate</option>
              <option value="low">Low</option>
            </select>
            {(searchQuery || statusFilter !== 'all' || severityFilter !== 'all') && (
              <Button
                type="button"
                variant="ghost"
                size="sm"
                onClick={() => {
                  setSearchQuery('');
                  setStatusFilter('all');
                  setSeverityFilter('all');
                  setCurrentPage(1);
                }}
              >
                Reset
              </Button>
            )}
          </div>
        </div>

        <div className="overflow-x-auto custom-scrollbar">
          {isLoading ? (
            <div className="p-4"><SkeletonLoader variant="table" /></div>
          ) : paginatedReports.length === 0 ? (
            <EmptyState
              icon={Shield}
              title="No reports found"
              description={
                reports.length === 0
                  ? 'There are currently no active reports in the system.'
                  : 'No reports match your current search or filter criteria.'
              }
            />
          ) : (
            <table className="w-full text-left text-sm" role="table">
              <thead className="bg-elevated/50 text-text-secondary uppercase text-xs border-b border-border">
                <tr>
                  <th scope="col" className="px-6 py-4 font-medium cursor-pointer hover:text-text-primary transition-colors" onClick={() => handleSort('id')} aria-sort={sortField === 'id' ? (sortDirection === 'asc' ? 'ascending' : 'descending') : 'none'}>
                    ID <SortIcon field="id" sortField={sortField} sortDirection={sortDirection} />
                  </th>
                  <th scope="col" className="px-6 py-4 font-medium cursor-pointer hover:text-text-primary transition-colors" onClick={() => handleSort('title')} aria-sort={sortField === 'title' ? (sortDirection === 'asc' ? 'ascending' : 'descending') : 'none'}>
                    Report Details <SortIcon field="title" sortField={sortField} sortDirection={sortDirection} />
                  </th>
                  <th scope="col" className="px-6 py-4 font-medium cursor-pointer hover:text-text-primary transition-colors" onClick={() => handleSort('area')} aria-sort={sortField === 'area' ? (sortDirection === 'asc' ? 'ascending' : 'descending') : 'none'}>
                    Location <SortIcon field="area" sortField={sortField} sortDirection={sortDirection} />
                  </th>
                  <th scope="col" className="px-6 py-4 font-medium cursor-pointer hover:text-text-primary transition-colors" onClick={() => handleSort('createdAt')} aria-sort={sortField === 'createdAt' ? (sortDirection === 'asc' ? 'ascending' : 'descending') : 'none'}>
                    Date <SortIcon field="createdAt" sortField={sortField} sortDirection={sortDirection} />
                  </th>
                  <th scope="col" className="px-6 py-4 font-medium cursor-pointer hover:text-text-primary transition-colors" onClick={() => handleSort('severity')} aria-sort={sortField === 'severity' ? (sortDirection === 'asc' ? 'ascending' : 'descending') : 'none'}>
                    Severity <SortIcon field="severity" sortField={sortField} sortDirection={sortDirection} />
                  </th>
                  <th scope="col" className="px-6 py-4 font-medium">
                    Status Action
                  </th>
                  <th scope="col" className="px-6 py-4 font-medium text-right">
                    Inspect
                  </th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {paginatedReports.map((report) => (
                  <tr key={report.id} className="hover:bg-elevated/30 transition-colors">
                    <td className="px-6 py-4 font-mono text-xs text-text-muted">
                      {report.id.substring(0, 8)}
                    </td>
                    <td className="px-6 py-4">
                      <div className="font-medium text-text-primary line-clamp-1 max-w-[220px]">{report.title}</div>
                      <div className="text-text-muted text-xs mt-1 flex flex-wrap items-center gap-2">
                        <span>by {report.reporter}</span>
                        {report.assignedTo && (
                          <span className="text-primary font-medium">• {report.assignedTo}</span>
                        )}
                        {report.resolutionImage && (
                          <span className="inline-flex items-center gap-0.5 text-success" title="Repair proof attached">
                            <Camera size={12} /> Proof
                          </span>
                        )}
                        {report.status === 'awaiting_approval' && (
                          <span className="text-info font-medium">• Waiting for {report.reporter}</span>
                        )}
                        {report.verifiedByReporter && (
                          <span className="inline-flex items-center gap-0.5 text-success" title="Verified fixed by reporter">
                            <ShieldCheck size={12} /> Verified
                          </span>
                        )}
                      </div>
                    </td>
                    <td className="px-6 py-4">
                      <div className="text-text-primary">{report.area || report.city}</div>
                      <div className="text-text-muted text-xs mt-1">{report.city}, {report.state}</div>
                    </td>
                    <td className="px-6 py-4 whitespace-nowrap text-text-secondary">
                      {formatDate(report.createdAt)}
                    </td>
                    <td className="px-6 py-4">
                      <Badge variant={report.severity}>{report.severity}</Badge>
                    </td>
                    <td className="px-6 py-4">
                      <select
                        value={report.status}
                        onChange={(e) => handleStatusSelect(report, e.target.value as Report['status'])}
                        disabled={isUpdating && pendingUpdate?.report.id === report.id}
                        className={`text-xs font-medium rounded-lg px-3 py-1.5 border focus:outline-none focus:ring-2 focus:ring-primary appearance-none cursor-pointer ${
                          report.status === 'resolved' ? 'bg-success/10 text-success border-success/20' :
                          report.status === 'awaiting_approval' ? 'bg-info/10 text-info border-info/20' :
                          report.status === 'in_progress' ? 'bg-warning/10 text-warning border-warning/20' :
                          'bg-danger/10 text-danger border-danger/20'
                        }`}
                        aria-label={`Change status for report ${report.id}`}
                      >
                        <option value="pending" className="text-text-primary bg-surface">Pending</option>
                        <option value="in_progress" className="text-text-primary bg-surface">In Progress</option>
                        <option value="awaiting_approval" className="text-text-primary bg-surface">Resolve (Needs Approval)</option>
                        {report.status === 'resolved' && (
                          <option value="resolved" disabled className="text-text-primary bg-surface">Resolved (Approved)</option>
                        )}
                      </select>
                    </td>
                    <td className="px-6 py-4 text-right">
                      <button
                        type="button"
                        onClick={() => setInspectReportId(report.id)}
                        className="p-2 rounded-lg text-text-secondary hover:text-primary hover:bg-elevated transition-colors"
                        aria-label={`Inspect report ${report.title}`}
                      >
                        <Eye size={18} />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>

        {/* Pagination Footer */}
        {!isLoading && filteredAndSortedReports.length > 0 && (
          <div className="px-6 py-3 border-t border-border bg-surface flex flex-col sm:flex-row items-center justify-between gap-3 text-xs text-text-secondary">
            <span>
              Showing {(safePage - 1) * ADMIN_PAGE_SIZE + 1}–
              {Math.min(safePage * ADMIN_PAGE_SIZE, filteredAndSortedReports.length)} of{' '}
              {filteredAndSortedReports.length} reports
            </span>
            <div className="flex items-center gap-2">
              <Button
                type="button"
                variant="outline"
                size="sm"
                disabled={safePage <= 1}
                onClick={() => setCurrentPage((p) => Math.max(1, p - 1))}
                leftIcon={<ChevronLeft size={14} />}
              >
                Prev
              </Button>
              <span className="px-2 font-medium text-text-primary">
                Page {safePage} / {totalPages}
              </span>
              <Button
                type="button"
                variant="outline"
                size="sm"
                disabled={safePage >= totalPages}
                onClick={() => setCurrentPage((p) => Math.min(totalPages, p + 1))}
                rightIcon={<ChevronRight size={14} />}
              >
                Next
              </Button>
            </div>
          </div>
        )}
      </Card>

      <StatusUpdateModal
        isOpen={Boolean(pendingUpdate)}
        report={pendingUpdate?.report || null}
        targetStatus={pendingUpdate?.targetStatus || null}
        isSubmitting={isUpdating}
        onClose={() => setPendingUpdate(null)}
        onConfirm={handleConfirmStatusUpdate}
      />

      <ReportDetailModal
        isOpen={Boolean(inspectedReport)}
        report={inspectedReport}
        onClose={() => setInspectReportId(null)}
        currentUser={user}
      />
    </motion.div>
  );
};

export default AdminPanel;
