import { createSlice, createAsyncThunk, PayloadAction } from '@reduxjs/toolkit';
import { Report, FilterState, ReportFormData, ReportStatusUpdatePayload } from '../../types';
import { reportService } from '../../services/reportService';

interface ReportState {
  reports: Report[];
  selectedReport: Report | null;
  isLoading: boolean;
  error: string | null;
  pagination: { page: number; total: number; totalPages: number };
}

const initialState: ReportState = {
  reports: [],
  selectedReport: null,
  isLoading: false,
  error: null,
  pagination: { page: 1, total: 0, totalPages: 1 },
};

export const fetchReportsThunk = createAsyncThunk(
  'reports/fetchAll',
  async ({ filters, page, limit }: { filters?: Partial<FilterState>; page?: number; limit?: number }, { rejectWithValue }) => {
    try {
      return await reportService.getAll(filters, page, limit);
    } catch (error: unknown) {
      return rejectWithValue(error instanceof Error ? error.message : 'Failed to fetch reports');
    }
  }
);

export const createReportThunk = createAsyncThunk(
  'reports/create',
  async (formData: ReportFormData, { rejectWithValue }) => {
    try {
      return await reportService.create(formData);
    } catch (error: unknown) {
      return rejectWithValue(error instanceof Error ? error.message : 'Failed to submit report');
    }
  }
);

export const updateStatusThunk = createAsyncThunk(
  'reports/updateStatus',
  async (payload: ReportStatusUpdatePayload, { rejectWithValue }) => {
    try {
      return await reportService.updateStatus(payload);
    } catch (error: unknown) {
      return rejectWithValue(error instanceof Error ? error.message : 'Failed to update status');
    }
  }
);

export const verifyResolutionThunk = createAsyncThunk(
  'reports/verifyResolution',
  async ({ id, verifiedBy }: { id: string; verifiedBy: string }, { rejectWithValue }) => {
    try {
      return await reportService.verifyResolution(id, verifiedBy);
    } catch (error: unknown) {
      return rejectWithValue(error instanceof Error ? error.message : 'Failed to verify resolution');
    }
  }
);

export const reopenReportThunk = createAsyncThunk(
  'reports/reopenReport',
  async ({ id, reason, reopenedBy }: { id: string; reason: string; reopenedBy: string }, { rejectWithValue }) => {
    try {
      return await reportService.reopenReport(id, reason, reopenedBy);
    } catch (error: unknown) {
      return rejectWithValue(error instanceof Error ? error.message : 'Failed to reopen report');
    }
  }
);

const applyUpdatedReport = (state: ReportState, updated: Report) => {
  const index = state.reports.findIndex(r => r.id === updated.id);
  if (index !== -1) {
    state.reports[index] = updated;
  }
  if (state.selectedReport?.id === updated.id) {
    state.selectedReport = updated;
  }
};

const reportSlice = createSlice({
  name: 'reports',
  initialState,
  reducers: {
    setSelectedReport: (state, action: PayloadAction<Report | null>) => {
      state.selectedReport = action.payload;
    },
    clearError: (state) => {
      state.error = null;
    }
  },
  extraReducers: (builder) => {
    builder
      .addCase(fetchReportsThunk.pending, (state) => {
        state.isLoading = true;
        state.error = null;
      })
      .addCase(fetchReportsThunk.fulfilled, (state, action) => {
        state.isLoading = false;
        state.reports = action.payload.data;
        state.pagination = {
          page: action.payload.page,
          total: action.payload.total,
          totalPages: action.payload.totalPages
        };
      })
      .addCase(fetchReportsThunk.rejected, (state, action) => {
        state.isLoading = false;
        state.error = action.payload as string;
      })
      .addCase(createReportThunk.fulfilled, (state, action) => {
        state.reports.unshift(action.payload);
        state.pagination.total += 1;
      })
      .addCase(updateStatusThunk.fulfilled, (state, action) => {
        applyUpdatedReport(state, action.payload);
      })
      .addCase(verifyResolutionThunk.fulfilled, (state, action) => {
        applyUpdatedReport(state, action.payload);
      })
      .addCase(reopenReportThunk.fulfilled, (state, action) => {
        applyUpdatedReport(state, action.payload);
      });
  },
});

export const { setSelectedReport, clearError } = reportSlice.actions;
export default reportSlice.reducer;
