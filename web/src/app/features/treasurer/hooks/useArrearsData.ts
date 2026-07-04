import { useQuery } from '@tanstack/react-query';
import { analyticsApi } from '../../../api/analyticsApi';

export const useArrearsData = (groupId: string, memberId?: string) => {
  return useQuery({
    queryKey: ['arrears', groupId, memberId],
    queryFn: () => analyticsApi.getArrears(groupId, memberId),
    staleTime: 5 * 60 * 1000,
  });
};
