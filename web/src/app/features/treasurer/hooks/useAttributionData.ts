import { useQuery } from '@tanstack/react-query';
import { analyticsApi } from '../../../api/analyticsApi';

export const useAttributionData = (groupId: string, memberId?: string) => {
  return useQuery({
    queryKey: ['attribution', groupId, memberId],
    queryFn: () => analyticsApi.getAttribution(groupId, memberId),
    staleTime: 5 * 60 * 1000,
  });
};
