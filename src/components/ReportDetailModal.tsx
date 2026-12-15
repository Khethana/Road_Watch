import React, { useState } from 'react';
import {
  AlertTriangle,
  Camera,
  CheckCircle2,
  Clock,
  Hammer,
  History,
  RotateCcw,
  ShieldCheck,
  UserCheck,
  Users,
} from 'lucide-react';
import Modal from './ui/Modal';
import Badge from './ui/Badge';
import Button from './ui/Button';
import { Report, StatusHistoryEntry, User } from '../types';
import { formatDate, formatRelativeTime } from '../utils/formatters';

interface ReportDetailModalProps {
  report: Report | null;
  isOpen: boolean;
  onClose: () => void;
  currentUser?: User | null | undefined;
  onVerify?: ((id: string) => Promise<void>) | undefined;
  onReopen?: ((id: string, reason: string) => Promise<void>) | undefined;
}

const isRenderableImage = (src?: string): src is string =>
  Boolean(src && (src.startsWith('http') || src.startsWith('data:')));

const buildTimelineHistory = (report: Report): StatusHistoryEntry[] => {
  if (report.statusHistory && report.statusHistory.length > 0) {
    return report.statusHistory;
  }
  const fallback: StatusHistoryEntry[] = [
    {
      status: 'pending',
      changedAt: report.createdAt,
      changedBy: report.reporter || 'Citizen',
      note: 'Issue reported',
    },
  ];
  if (report.status !== 'pending') {
    fallback.push({
      status: report.status,
      changedAt: report.resolvedAt || report.updatedAt,
      changedBy: report.resolvedBy || 'Municipal Admin',
      ...(report.resolutionNote ? { note: report.resolutionNote } : {}),
    });
  }
  return fallback;
};

const historyBadgeLabels: Record<StatusHistoryEntry['status'], string> = {
  pending: 'Pending',
  in_progress: 'In Progress',
  awaiting_approval: 'Awaiting Approval',
  resolved: 'Resolved',
  verified: 'Verified Fixed',
  reopened: 'Reopened',
};

const ReportDetailContent = ({
  report,
  currentUser,
  onVerify,
  onReopen,
}: {
  report: Report;
  currentUser?: User | null | undefined;
  onVerify?: ((id: string) => Promise<void>) | undefined;
  onReopen?: ((id: string, reason: string) => Promise<void>) | undefined;
}) => {
  const [showReopenForm, setShowReopenForm] = useState(false);
  const [reopenReason, setReopenReason] = useState('');
  const [isActionLoading, setIsActionLoading] = useState(false);

  const hasBeforeImage = isRenderableImage(report.image);
  const hasAfterImage = isRenderableImage(report.resolutionImage);
  const history = buildTimelineHistory(report);
  const isReporter = Boolean(currentUser && currentUser.id === report.reporterId);
  const canVerifyOrReopen =
    isReporter &&
    (report.status === 'awaiting_approval' || (report.status === 'resolved' && !report.verifiedByReporter)) &&
    Boolean(onVerify || onReopen);

  const stepIndex =
    report.status === 'resolved'
      ? 3
      : report.status === 'awaiting_approval'
      ? 2
      : report.status === 'in_progress'
      ? 1
      : 0;

  const handleVerify = async () => {
    if (!onVerify) return;
    setIsActionLoading(true);
    try {
      await onVerify(report.id);
    } finally {
      setIsActionLoading(false);
    }
  };

  const handleReopenSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!onReopen || !reopenReason.trim()) return;
    setIsActionLoading(true);
    try {
      await onReopen(report.id, reopenReason.trim());
      setShowReopenForm(false);
      setReopenReason('');
    } finally {
      setIsActionLoading(false);
    }
  };

  return (
    <div className="space-y-6">
        {/* Header */}
        <div className="flex flex-col sm:flex-row sm:justify-between sm:items-start gap-3">
          <div>
            <h3 className="text-xl font-bold text-text-primary mb-2">{report.title}</h3>
            <div className="flex flex-wrap gap-2">
              <Badge variant={report.severity}>{report.severity}</Badge>
              <Badge variant={report.status}>{report.status.replace(/_/g, ' ')}</Badge>
              {report.verifiedByReporter && (
                <span className="inline-flex items-center gap-1 px-2 py-0.5 text-xs font-medium rounded-full bg-success/15 text-success border border-success/30">
                  <ShieldCheck size={12} />
                  Verified Fixed
                </span>
              )}
            </div>
          </div>
          <div className="sm:text-right text-sm text-text-secondary shrink-0">
            <div>
              Reported by: <span className="font-medium text-text-primary">{report.reporter}</span>
            </div>
            <div>{formatDate(report.createdAt)}</div>
          </div>
        </div>

        {/* 4-Step Visual Progress Tracker */}
        <div className="bg-elevated/40 border border-border rounded-xl p-4">
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 relative">
            {[
              {
                label: 'Reported',
                sub: formatDate(report.createdAt),
                icon: Clock,
                active: stepIndex >= 0,
              },
              {
                label: 'In Progress',
                sub: report.inProgressAt
                  ? formatDate(report.inProgressAt)
                  : stepIndex >= 1
                  ? formatDate(report.updatedAt)
                  : 'Awaiting crew',
                icon: Hammer,
                active: stepIndex >= 1,
              },
              {
                label: 'Awaiting Approval',
                sub: report.awaitingApprovalAt
                  ? formatDate(report.awaitingApprovalAt)
                  : stepIndex >= 2
                  ? formatDate(report.updatedAt)
                  : 'Pending fix',
                icon: UserCheck,
                active: stepIndex >= 2,
              },
              {
                label: 'Resolved',
                sub: report.resolvedAt
                  ? formatDate(report.resolvedAt)
                  : stepIndex >= 3
                  ? formatDate(report.updatedAt)
                  : 'Needs user approval',
                icon: CheckCircle2,
                active: stepIndex >= 3,
              },
            ].map((step, idx) => {
              const Icon = step.icon;
              const activeClass = !step.active
                ? 'bg-surface border-border text-text-muted'
                : idx === 3
                ? 'bg-success/15 border-success text-success'
                : idx === 2
                ? 'bg-info/15 border-info text-info'
                : 'bg-primary/15 border-primary text-primary';
              return (
                <div key={step.label} className="flex flex-col items-center text-center relative z-10">
                  <div
                    className={`w-9 h-9 rounded-full flex items-center justify-center border mb-2 transition-colors ${activeClass}`}
                  >
                    <Icon size={16} />
                  </div>
                  <span
                    className={`text-xs font-semibold ${
                      step.active ? 'text-text-primary' : 'text-text-muted'
                    }`}
                  >
                    {step.label}
                  </span>
                  <span className="text-[11px] text-text-muted mt-0.5">{step.sub}</span>
                </div>
              );
            })}
          </div>
        </div>

        {/* Before / After Photos */}
        {hasAfterImage ? (
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div className="space-y-1.5">
              <span className="text-xs font-semibold uppercase tracking-wider text-text-muted">
                Before (Citizen Report)
              </span>
              <div className="w-full h-52 rounded-xl overflow-hidden bg-elevated border border-border flex items-center justify-center">
                {hasBeforeImage ? (
                  <img src={report.image} alt={`Before: ${report.title}`} className="w-full h-full object-cover" />
                ) : (
                  <div className="flex flex-col items-center text-text-muted text-xs p-4">
                    <Camera size={24} className="mb-1.5" />
                    <span>No original photo</span>
                  </div>
                )}
              </div>
            </div>
            <div className="space-y-1.5">
              <span className="text-xs font-semibold uppercase tracking-wider text-success">
                After (Repair Proof)
              </span>
              <div className="w-full h-52 rounded-xl overflow-hidden bg-elevated border border-success/40 flex items-center justify-center">
                <img
                  src={report.resolutionImage}
                  alt={`Repair proof for ${report.title}`}
                  className="w-full h-full object-cover"
                />
              </div>
            </div>
          </div>
        ) : (
          <div className="w-full h-64 rounded-xl overflow-hidden bg-elevated border border-border flex items-center justify-center">
            {hasBeforeImage ? (
              <img src={report.image} alt={report.title} className="w-full h-full object-cover" />
            ) : (
              <div className="flex flex-col items-center justify-center text-text-muted p-4">
                <Camera size={32} className="mb-2" />
                <span className="text-sm">{report.image ? `Attached: ${report.image}` : 'No photo provided'}</span>
              </div>
            )}
          </div>
        )}

        {/* Admin Resolution / Team Info */}
        {(report.resolutionNote || report.assignedTo || report.resolvedBy) && (
          <div className="bg-surface border border-border rounded-xl p-4 space-y-2">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h4 className="font-semibold text-sm text-text-primary flex items-center gap-2">
                <Users size={16} className="text-primary" />
                Municipal Update
              </h4>
              {report.assignedTo && (
                <span className="text-xs px-2.5 py-1 rounded-full bg-primary/10 text-primary font-medium">
                  Team: {report.assignedTo}
                </span>
              )}
            </div>
            {report.resolutionNote && (
              <p className="text-sm text-text-secondary leading-relaxed">{report.resolutionNote}</p>
            )}
            {report.resolvedBy && (
              <p className="text-xs text-text-muted">
                Updated by <span className="text-text-primary font-medium">{report.resolvedBy}</span>
                {report.resolvedAt ? ` • ${formatRelativeTime(report.resolvedAt)}` : ''}
              </p>
            )}
          </div>
        )}

        {/* Reopen Banner if reopened */}
        {report.reopenReason && report.status === 'pending' && (
          <div className="bg-warning/10 border border-warning/30 rounded-xl p-3.5 flex items-start gap-3">
            <AlertTriangle size={18} className="text-warning shrink-0 mt-0.5" />
            <div className="text-sm">
              <div className="font-semibold text-text-primary">Reopened by Reporter</div>
              <p className="text-text-secondary mt-0.5">{report.reopenReason}</p>
            </div>
          </div>
        )}

        {/* Waiting for reporter banner for non-reporters / admins */}
        {report.status === 'awaiting_approval' && !isReporter && (
          <div className="bg-info/10 border border-info/30 rounded-xl p-3.5 flex items-start gap-3">
            <UserCheck size={18} className="text-info shrink-0 mt-0.5" />
            <div className="text-sm">
              <div className="font-semibold text-text-primary">Awaiting Reporter Approval</div>
              <p className="text-text-secondary mt-0.5">
                Repair submitted by {report.resolvedBy || 'Municipal Admin'}. This ticket will become Resolved once{' '}
                <span className="font-medium text-text-primary">{report.reporter}</span> approves the fix.
              </p>
            </div>
          </div>
        )}

        {/* Citizen Verification Section */}
        {isReporter && report.status === 'resolved' && report.verifiedByReporter && (
          <div className="bg-success/10 border border-success/30 rounded-xl p-4 flex items-center gap-3">
            <ShieldCheck size={20} className="text-success shrink-0" />
            <div className="text-sm">
              <span className="font-semibold text-success">You approved this repair as Resolved</span>
              {report.verifiedAt && (
                <span className="text-text-secondary ml-1">on {formatDate(report.verifiedAt)}</span>
              )}
            </div>
          </div>
        )}

        {canVerifyOrReopen && (
          <div className="bg-info/10 border border-info/30 rounded-xl p-4 space-y-3">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
              <div>
                <h4 className="font-semibold text-sm text-text-primary">
                  Approve this repair to mark the report Resolved?
                </h4>
                <p className="text-xs text-text-secondary">
                  The municipality submitted this fix for your review. Approving marks it Resolved; rejecting returns it to Pending.
                </p>
              </div>
              <div className="flex items-center gap-2 shrink-0">
                {onVerify && (
                  <Button
                    size="sm"
                    variant="primary"
                    isLoading={isActionLoading}
                    onClick={handleVerify}
                    leftIcon={<ShieldCheck size={15} />}
                  >
                    Approve & Mark Resolved
                  </Button>
                )}
                {onReopen && (
                  <Button
                    size="sm"
                    variant="outline"
                    disabled={isActionLoading}
                    onClick={() => setShowReopenForm((prev) => !prev)}
                    leftIcon={<RotateCcw size={15} />}
                  >
                    Reject / Still Broken
                  </Button>
                )}
              </div>
            </div>

            {showReopenForm && (
              <form onSubmit={handleReopenSubmit} className="pt-2 border-t border-border space-y-2">
                <label htmlFor="reopen-reason" className="block text-xs font-medium text-text-primary">
                  Tell us what is still broken
                </label>
                <textarea
                  id="reopen-reason"
                  rows={2}
                  required
                  value={reopenReason}
                  onChange={(e) => setReopenReason(e.target.value)}
                  placeholder="e.g., Patch washed away after rain / debris still blocking lane..."
                  className="w-full bg-surface border border-border rounded-lg px-3 py-2 text-sm text-text-primary placeholder:text-text-muted focus:outline-none focus:ring-2 focus:ring-primary"
                />
                <div className="flex justify-end gap-2">
                  <Button
                    type="button"
                    size="sm"
                    variant="ghost"
                    onClick={() => setShowReopenForm(false)}
                    disabled={isActionLoading}
                  >
                    Cancel
                  </Button>
                  <Button type="submit" size="sm" variant="danger" isLoading={isActionLoading}>
                    Reopen Issue
                  </Button>
                </div>
              </form>
            )}
          </div>
        )}

        {/* Description */}
        <div>
          <h4 className="font-semibold text-text-primary mb-2">Description</h4>
          <p className="text-text-secondary leading-relaxed bg-elevated/30 p-4 rounded-lg">
            {report.description}
          </p>
        </div>

        {/* Location */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div className="bg-surface border border-border p-3 rounded-lg">
            <span className="text-sm text-text-muted block">Location</span>
            <span className="font-medium text-text-primary">
              {report.area ? `${report.area}, ` : ''}{report.city}, {report.state}
            </span>
          </div>
          <div className="bg-surface border border-border p-3 rounded-lg">
            <span className="text-sm text-text-muted block">Coordinates</span>
            <span className="font-medium text-text-primary">
              {report.lat.toFixed(4)}, {report.lng.toFixed(4)}
            </span>
          </div>
        </div>

        {/* Status History */}
        <div>
          <h4 className="font-semibold text-text-primary mb-2 flex items-center gap-2 text-sm">
            <History size={16} className="text-text-muted" />
            Activity Log
          </h4>
          <div className="space-y-2 border-l-2 border-border pl-4 ml-2">
            {history.map((entry, idx) => (
              <div key={`${entry.changedAt}-${idx}`} className="text-xs space-y-0.5">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="font-semibold text-text-primary">
                    {historyBadgeLabels[entry.status] || entry.status}
                  </span>
                  <span className="text-text-muted">by {entry.changedBy}</span>
                  <span className="text-text-muted">• {formatRelativeTime(entry.changedAt)}</span>
                </div>
                {entry.note && <p className="text-text-secondary">{entry.note}</p>}
              </div>
            ))}
          </div>
        </div>
    </div>
  );
};

export const ReportDetailModal = ({
  report,
  isOpen,
  onClose,
  currentUser,
  onVerify,
  onReopen,
}: ReportDetailModalProps) => {
  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title="Report Details"
      size="lg"
      footer={
        <div className="flex justify-end space-x-3 w-full">
          <Button variant="outline" onClick={onClose}>
            Close
          </Button>
        </div>
      }
    >
      {report ? (
        <ReportDetailContent
          key={`${report.id}-${isOpen}`}
          report={report}
          currentUser={currentUser}
          onVerify={onVerify}
          onReopen={onReopen}
        />
      ) : (
        <div />
      )}
    </Modal>
  );
};

export default ReportDetailModal;
