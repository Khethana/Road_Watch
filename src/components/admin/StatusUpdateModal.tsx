import React, { useState } from 'react';
import { ArrowRight, Camera, CheckCircle2, Upload, Users, X } from 'lucide-react';
import Modal from '../ui/Modal';
import Badge from '../ui/Badge';
import Button from '../ui/Button';
import { Report } from '../../types';
import { mockContractors } from '../../data/mockData';

interface StatusUpdateModalProps {
  isOpen: boolean;
  report: Report | null;
  targetStatus: Report['status'] | null;
  isSubmitting: boolean;
  onClose: () => void;
  onConfirm: (data: {
    status: Report['status'];
    note: string;
    assignedTo: string;
    resolutionImage: File | null;
  }) => void;
}

const statusLabels: Record<Report['status'], string> = {
  pending: 'Pending',
  in_progress: 'In Progress',
  awaiting_approval: 'Awaiting Approval',
  resolved: 'Resolved',
};

const notePlaceholders: Record<Report['status'], string> = {
  pending: 'Explain why this report is being moved back to pending...',
  in_progress: 'e.g., Dispatched Ward maintenance crew for pothole inspection and patching.',
  awaiting_approval: 'e.g., Pothole filled with hot-mix asphalt. Submitting to reporter for final approval.',
  resolved: 'e.g., Pothole filled with hot-mix asphalt and road surface leveled.',
};

const quickTeams = ['Ward Maintenance Crew', ...mockContractors.map((c) => c.name)];

const StatusUpdateForm = ({
  report,
  targetStatus,
  onConfirm,
}: {
  report: Report;
  targetStatus: Report['status'];
  onConfirm: StatusUpdateModalProps['onConfirm'];
}) => {
  const [note, setNote] = useState('');
  const [assignedTo, setAssignedTo] = useState(report.assignedTo || '');
  const [resolutionImage, setResolutionImage] = useState<File | null>(null);
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  const [isDragging, setIsDragging] = useState(false);

  const handleFile = (file?: File) => {
    if (!file || !file.type.startsWith('image/')) return;
    setResolutionImage(file);
    const reader = new FileReader();
    reader.onloadend = () => {
      setPreviewUrl(reader.result as string);
    };
    reader.readAsDataURL(file);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    onConfirm({
      status: targetStatus,
      note,
      assignedTo,
      resolutionImage,
    });
  };

  return (
    <form id="status-update-form" onSubmit={handleSubmit} className="space-y-5">
      <div className="bg-elevated/50 border border-border rounded-xl p-4 space-y-2">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="font-mono text-xs text-text-muted">#{report.id.substring(0, 8)}</span>
          <div className="flex items-center space-x-2">
            <Badge variant={report.status}>{statusLabels[report.status]}</Badge>
            <ArrowRight size={14} className="text-text-muted" />
            <Badge variant={targetStatus}>{statusLabels[targetStatus]}</Badge>
          </div>
        </div>
        <h4 className="font-semibold text-text-primary">{report.title}</h4>
        <p className="text-xs text-text-secondary">
          {report.area ? `${report.area}, ` : ''}{report.city}, {report.state} • Reported by {report.reporter}
        </p>
      </div>

      {targetStatus === 'awaiting_approval' && (
        <div className="bg-info/10 border border-info/30 rounded-xl p-3.5 text-xs text-text-primary leading-relaxed">
          <span className="font-semibold text-info">Reporter approval required:</span>{' '}
          Submitting this repair moves the ticket to <span className="font-semibold">Awaiting Approval</span>. It will only be marked <span className="font-semibold">Resolved</span> once <span className="font-semibold">{report.reporter}</span> approves the fix.
        </div>
      )}

      <div>
        <label htmlFor="assigned-to" className="block text-sm font-medium text-text-primary mb-1.5">
          Assigned Team / Contractor (Optional)
        </label>
        <div className="relative">
          <Users size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-text-muted" />
          <input
            id="assigned-to"
            type="text"
            value={assignedTo}
            onChange={(e) => setAssignedTo(e.target.value)}
            placeholder="e.g., Ward K-West Maintenance Crew or Riddhi Infra"
            className="w-full bg-surface border border-border rounded-lg pl-9 pr-4 py-2 text-sm text-text-primary placeholder:text-text-muted focus:outline-none focus:ring-2 focus:ring-primary"
          />
        </div>
        <div className="flex flex-wrap gap-1.5 mt-2">
          {quickTeams.map((team) => (
            <button
              key={team}
              type="button"
              onClick={() => setAssignedTo(team)}
              className={`text-xs px-2.5 py-1 rounded-full border transition-colors ${
                assignedTo === team
                  ? 'bg-primary/15 text-primary border-primary/40 font-medium'
                  : 'bg-elevated/60 text-text-secondary border-border hover:border-primary/30 hover:text-text-primary'
              }`}
            >
              {team}
            </button>
          ))}
        </div>
      </div>

      <div>
        <label htmlFor="resolution-note" className="block text-sm font-medium text-text-primary mb-1.5">
          {targetStatus === 'resolved' ? 'Resolution Notes' : 'Progress / Status Note'}
        </label>
        <textarea
          id="resolution-note"
          rows={3}
          value={note}
          onChange={(e) => setNote(e.target.value)}
          placeholder={notePlaceholders[targetStatus]}
          className="w-full bg-surface border border-border rounded-lg px-4 py-2 text-sm text-text-primary placeholder:text-text-muted focus:outline-none focus:ring-2 focus:ring-primary custom-scrollbar"
        />
        <p className="text-xs text-text-muted mt-1">
          Visible to citizens in the report timeline for transparency.
        </p>
      </div>

      {targetStatus !== 'pending' && (
        <div>
          <span className="block text-sm font-medium text-text-primary mb-1.5">
            Repair Proof ("After" Photo — Optional)
          </span>
          {previewUrl ? (
            <div className="relative h-48 w-full rounded-xl overflow-hidden border border-primary/40 bg-elevated">
              <img src={previewUrl} alt="Repair proof preview" className="w-full h-full object-contain" />
              <button
                type="button"
                onClick={() => {
                  setResolutionImage(null);
                  setPreviewUrl(null);
                }}
                className="absolute top-2 right-2 p-1.5 rounded-full bg-black/60 text-white hover:bg-black/80 transition-colors"
                aria-label="Remove repair proof photo"
              >
                <X size={16} />
              </button>
            </div>
          ) : (
            <label
              htmlFor="resolution-proof-upload"
              onDragOver={(e) => {
                e.preventDefault();
                setIsDragging(true);
              }}
              onDragLeave={() => setIsDragging(false)}
              onDrop={(e) => {
                e.preventDefault();
                setIsDragging(false);
                handleFile(e.dataTransfer.files?.[0]);
              }}
              className={`flex flex-col items-center justify-center w-full h-36 border-2 border-dashed rounded-xl cursor-pointer transition-colors ${
                isDragging ? 'border-primary bg-primary/5' : 'border-border hover:bg-elevated/50'
              }`}
            >
              <div className="w-10 h-10 rounded-full bg-primary/10 text-primary flex items-center justify-center mb-2">
                {isDragging ? <Upload size={20} /> : <Camera size={20} />}
              </div>
              <p className="text-sm text-text-secondary">
                <span className="font-semibold text-primary">Click to upload</span> or drag and drop proof photo
              </p>
              <p className="text-xs text-text-muted mt-0.5">Compressed automatically for fast loading</p>
              <input
                id="resolution-proof-upload"
                type="file"
                accept="image/*"
                className="hidden"
                onChange={(e) => handleFile(e.target.files?.[0])}
              />
            </label>
          )}
        </div>
      )}
    </form>
  );
};

export const StatusUpdateModal = ({
  isOpen,
  report,
  targetStatus,
  isSubmitting,
  onClose,
  onConfirm,
}: StatusUpdateModalProps) => {
  if (!report || !targetStatus) return null;

  return (
    <Modal
      isOpen={isOpen}
      onClose={isSubmitting ? () => undefined : onClose}
      title="Update Report Status"
      size="lg"
      footer={
        <div className="flex justify-end space-x-3 w-full">
          <Button type="button" variant="ghost" onClick={onClose} disabled={isSubmitting}>
            Cancel
          </Button>
          <Button
            type="submit"
            form="status-update-form"
            variant="primary"
            isLoading={isSubmitting}
            leftIcon={<CheckCircle2 size={16} />}
          >
            {targetStatus === 'awaiting_approval'
              ? 'Submit for User Approval'
              : `Confirm ${statusLabels[targetStatus]}`}
          </Button>
        </div>
      }
    >
      <StatusUpdateForm
        key={`${report.id}-${targetStatus}-${isOpen}`}
        report={report}
        targetStatus={targetStatus}
        onConfirm={onConfirm}
      />
    </Modal>
  );
};

export default StatusUpdateModal;
