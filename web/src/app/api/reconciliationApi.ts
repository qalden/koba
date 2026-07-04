import { axiosInstance } from './axiosInstance';

export interface ReconciliationStatusResponse {
  status: 'PARSING' | 'MATCHING' | 'VARIANCE_RESOLUTION' | 'AUDIT_LOG';
  progress: number;
  matchedCount: number;
  unmatchedExcel: Array<{ rowId: string; member: string; amount: number; type: string; date: string }>;
  unmatchedSystem: Array<{ txnId: string; member: string; amount: number; type: string; date: string }>;
  variance: number;
  interestDiscrepancy: number;
}

export const reconciliationApi = {
  uploadExcel: async (file: File, groupId: string): Promise<{ reconciliationId: string; status: string }> => {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('groupId', groupId);
    const { data } = await axiosInstance.post('/api/reconcile/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return data;
  },

  getStatus: async (reconciliationId: string): Promise<ReconciliationStatusResponse> => {
    const { data } = await axiosInstance.get(`/api/reconcile/status/${reconciliationId}`);
    return data;
  },

  resolve: async (reconciliationId: string, resolutions: any[]): Promise<{ finalVariance: number; auditTrailId: string }> => {
    const { data } = await axiosInstance.post(`/api/reconcile/resolve/${reconciliationId}`, { resolutions });
    return data;
  },

  getAudit: async (reconciliationId: string): Promise<any> => {
    const { data } = await axiosInstance.get(`/api/reconcile/audit/${reconciliationId}`);
    return data;
  },
};
