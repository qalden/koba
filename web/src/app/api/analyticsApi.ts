import { axiosInstance } from './axiosInstance';

export interface LoanFunnelResponse {
  requestedCount: number;
  requestedAmount: number;
  approvedCount: number;
  approvedAmount: number;
  disbursedCount: number;
  disbursedAmount: number;
  pendingApprovalCount: number;
  pendingApprovalAmount: number;
  declinedCount: number;
  declinedAmount: number;
}

export interface ArrearsResponse {
  totalOverdueLoans: number;
  totalOverdueAmount: number;
  memberArrears: Array<{
    memberId: string;
    memberName: string;
    overdueLoansCount: number;
    overdueAmount: number;
    daysOverdue: number;
    lastActivityDate: string;
  }>;
  averageDaysOverdue: number;
  oldest30Days: number;
  oldest60Days: number;
  oldest90Days: number;
}

export interface AttributionResponse {
  groupId: string;
  groupName: string;
  memberAttributions: Array<{
    memberId: string;
    memberName: string;
    totalContributed: number;
    totalBorrowed: number;
    totalRepaid: number;
    interestEarned: number;
    penaltiesPaid: number;
    currentBalance: number;
    balanceDirection: 'POSITIVE' | 'NEGATIVE';
  }>;
}

export interface ProjectionResponse {
  currentPoolBalance: number;
  memberProjections: Array<{
    memberId: string;
    memberName: string;
    totalContributed: number;
    contributionPercentage: number;
    projectedShare: number;
  }>;
}

export const analyticsApi = {
  getFunnel: async (groupId: string): Promise<LoanFunnelResponse> => {
    const { data } = await axiosInstance.get(`/api/analytics/groups/${groupId}/funnel`);
    return data;
  },

  getArrears: async (groupId: string, memberId?: string): Promise<ArrearsResponse> => {
    const params = memberId ? { memberId } : {};
    const { data } = await axiosInstance.get(`/api/analytics/groups/${groupId}/arrears`, { params });
    return data;
  },

  getAttribution: async (groupId: string, memberId?: string): Promise<AttributionResponse> => {
    const params = memberId ? { memberId } : {};
    const { data } = await axiosInstance.get(`/api/analytics/groups/${groupId}/attribution`, { params });
    return data;
  },

  getProjection: async (groupId: string, memberId?: string): Promise<ProjectionResponse> => {
    const params = memberId ? { memberId } : {};
    const { data } = await axiosInstance.get(`/api/analytics/groups/${groupId}/projection`, { params });
    return data;
  },
};
