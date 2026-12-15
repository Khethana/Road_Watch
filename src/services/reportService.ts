import { db, auth } from '../config/firebase';
import { collection, query, orderBy, getDocs, addDoc, updateDoc, doc, getDoc } from 'firebase/firestore';
import { Report, FilterState, ReportFormData, PaginatedResponse, ReportStatusUpdatePayload, StatusHistoryEntry } from '../types';
import { ENV } from '../config/env';
import { compressImage } from '../utils/imageCompressor';

const getInitialHistory = (report: Partial<Report>): StatusHistoryEntry[] => {
  if (Array.isArray(report.statusHistory) && report.statusHistory.length > 0) {
    return report.statusHistory;
  }
  const base: StatusHistoryEntry[] = [];
  if (report.createdAt) {
    base.push({
      status: 'pending',
      changedAt: report.createdAt,
      changedBy: report.reporter || 'Citizen',
      note: 'Issue reported',
    });
  }
  if (report.status && report.status !== 'pending' && report.updatedAt) {
    base.push({
      status: report.status,
      changedAt: report.updatedAt,
      changedBy: report.resolvedBy || 'Municipal Admin',
    });
  }
  return base;
};

const formatFirestoreError = (error: unknown, fallback: string): Error => {
  const fbErr = error as { code?: string; message?: string };
  if (fbErr?.code === 'permission-denied') {
    return new Error('Permission denied by Firestore rules. Please check your account permissions.');
  }
  return new Error(fbErr?.message || fallback);
};

export const reportService = {
  getAll: async (filters?: Partial<FilterState>, page: number = 1, limit: number = ENV.PAGE_SIZE): Promise<PaginatedResponse<Report>> => {
    const reportsRef = collection(db, 'reports');
    const q = query(reportsRef, orderBy('createdAt', 'desc'));

    const snapshot = await getDocs(q);
    let allReports = snapshot.docs.map(d => ({ ...d.data(), id: d.id } as Report));

    // Apply filters client-side to avoid Firestore single-`in` limits and missing composite index crashes
    if (filters) {
      if (filters.severity && filters.severity.length > 0) {
        allReports = allReports.filter(r => filters.severity!.includes(r.severity));
      }
      if (filters.status && filters.status.length > 0) {
        allReports = allReports.filter(r => filters.status!.includes(r.status));
      }
      if (filters.area) {
        const areaLower = filters.area.toLowerCase();
        allReports = allReports.filter(r => r.area?.toLowerCase().includes(areaLower) || r.city?.toLowerCase().includes(areaLower));
      }
      if (filters.dateRange?.from || filters.dateRange?.to) {
        const fromTime = filters.dateRange.from ? new Date(filters.dateRange.from).getTime() : -Infinity;
        const toTime = filters.dateRange.to ? new Date(filters.dateRange.to).getTime() : Infinity;
        allReports = allReports.filter(r => {
          const t = new Date(r.createdAt).getTime();
          return t >= fromTime && t <= toTime;
        });
      }
    }

    const start = (page - 1) * limit;
    const paginatedData = allReports.slice(start, start + limit);

    return {
      data: paginatedData,
      total: allReports.length,
      page,
      limit,
      totalPages: Math.max(1, Math.ceil(allReports.length / limit))
    };
  },

  create: async (data: ReportFormData): Promise<Report> => {
    const currentUser = auth.currentUser;
    if (!currentUser) throw new Error('You must be logged in to report an issue');

    let imageUrl = '';
    if (data.image instanceof File) {
      try {
        // Compress the image to a low-res Base64 string to bypass Firebase Storage
        // and fit inside the 1MB Firestore document limit
        imageUrl = await compressImage(data.image);
      } catch (error) {
        console.error('Image compression failed', error);
        imageUrl = data.image.name;
      }
    }

    const now = new Date().toISOString();
    const reporterName = currentUser.displayName || 'Citizen';

    const reportData: Omit<Report, 'id'> = {
      title: data.title || '',
      description: data.description || '',
      severity: data.severity,
      status: 'pending',
      state: data.state || '',
      city: data.city || '',
      area: data.area || '',
      lat: data.lat ?? ENV.MAP_DEFAULT_LAT,
      lng: data.lng ?? ENV.MAP_DEFAULT_LNG,
      date: now,
      reporter: reporterName,
      reporterId: currentUser.uid,
      image: imageUrl,
      upvotes: 0,
      ward: 'Unassigned',
      createdAt: now,
      updatedAt: now,
      statusHistory: [
        {
          status: 'pending',
          changedAt: now,
          changedBy: reporterName,
          note: 'Issue reported',
        },
      ],
    };

    const docRef = await addDoc(collection(db, 'reports'), reportData as Record<string, unknown>);

    return { ...reportData, id: docRef.id } as Report;
  },

  updateStatus: async (payload: ReportStatusUpdatePayload): Promise<Report> => {
    const { id, status, note, assignedTo, resolutionImage, updatedBy } = payload;
    const reportRef = doc(db, 'reports', id);
    const existingSnap = await getDoc(reportRef);
    if (!existingSnap.exists()) {
      throw new Error('Report not found');
    }

    const existing = { ...existingSnap.data(), id: existingSnap.id } as Report;
    const now = new Date().toISOString();
    const actorName = updatedBy || auth.currentUser?.displayName || 'Municipal Admin';

    // Admin resolution requests always enter 'awaiting_approval' until the reporter approves.
    const effectiveStatus: Report['status'] =
      status === 'resolved' || status === 'awaiting_approval' ? 'awaiting_approval' : status;

    let compressedProofUrl = '';
    if (resolutionImage instanceof File) {
      compressedProofUrl = await compressImage(resolutionImage);
    }

    const history = getInitialHistory(existing);
    const trimmedNote = note?.trim();
    const trimmedTeam = assignedTo?.trim();

    const entryNote =
      trimmedNote ||
      (effectiveStatus === 'awaiting_approval' ? 'Submitted repair for reporter approval' : undefined);

    const newEntry: StatusHistoryEntry = {
      status: effectiveStatus,
      changedAt: now,
      changedBy: actorName,
      ...(entryNote ? { note: entryNote } : {}),
    };

    const updates: Record<string, unknown> = {
      status: effectiveStatus,
      updatedAt: now,
      verifiedByReporter: false,
      statusHistory: [...history, newEntry],
    };

    if (effectiveStatus === 'in_progress') {
      updates.inProgressAt = existing.inProgressAt || now;
    } else if (effectiveStatus === 'awaiting_approval') {
      updates.awaitingApprovalAt = now;
      updates.resolvedBy = actorName;
    }

    if (trimmedNote) {
      updates.resolutionNote = trimmedNote;
    }
    if (trimmedTeam) {
      updates.assignedTo = trimmedTeam;
    }
    if (compressedProofUrl) {
      updates.resolutionImage = compressedProofUrl;
    }

    try {
      await updateDoc(reportRef, updates);
    } catch (error) {
      throw formatFirestoreError(error, 'Failed to update report status');
    }

    const updatedDoc = await getDoc(reportRef);
    return { ...updatedDoc.data(), id: updatedDoc.id } as Report;
  },

  verifyResolution: async (id: string, verifiedBy: string): Promise<Report> => {
    const reportRef = doc(db, 'reports', id);
    const existingSnap = await getDoc(reportRef);
    if (!existingSnap.exists()) {
      throw new Error('Report not found');
    }

    const existing = { ...existingSnap.data(), id: existingSnap.id } as Report;
    if (existing.status !== 'awaiting_approval' && existing.status !== 'resolved') {
      throw new Error('Only reports awaiting approval or resolved can be approved');
    }

    const now = new Date().toISOString();
    const history = getInitialHistory(existing);
    const newEntry: StatusHistoryEntry = {
      status: 'resolved',
      changedAt: now,
      changedBy: verifiedBy,
      note: 'Reporter approved the repair as fixed',
    };

    try {
      await updateDoc(reportRef, {
        status: 'resolved',
        verifiedByReporter: true,
        verifiedAt: now,
        resolvedAt: existing.resolvedAt || now,
        updatedAt: now,
        statusHistory: [...history, newEntry],
      });
    } catch (error) {
      throw formatFirestoreError(error, 'Failed to approve resolution');
    }

    const updatedDoc = await getDoc(reportRef);
    return { ...updatedDoc.data(), id: updatedDoc.id } as Report;
  },

  reopenReport: async (id: string, reason: string, reopenedBy: string): Promise<Report> => {
    const reportRef = doc(db, 'reports', id);
    const existingSnap = await getDoc(reportRef);
    if (!existingSnap.exists()) {
      throw new Error('Report not found');
    }

    const existing = { ...existingSnap.data(), id: existingSnap.id } as Report;
    const now = new Date().toISOString();
    const trimmedReason = reason.trim();
    const history = getInitialHistory(existing);
    const newEntry: StatusHistoryEntry = {
      status: 'reopened',
      changedAt: now,
      changedBy: reopenedBy,
      note: trimmedReason || 'Reporter marked issue as still unresolved',
    };

    try {
      await updateDoc(reportRef, {
        status: 'pending',
        verifiedByReporter: false,
        reopenReason: trimmedReason || 'Issue still unresolved',
        updatedAt: now,
        statusHistory: [...history, newEntry],
      });
    } catch (error) {
      throw formatFirestoreError(error, 'Failed to reopen report');
    }

    const updatedDoc = await getDoc(reportRef);
    return { ...updatedDoc.data(), id: updatedDoc.id } as Report;
  },
};
