import { useQuery } from '@tanstack/react-query';
import { analyticsApi } from '../../../api/analyticsApi';

export const useFunnelData = (groupId: string) => {
  return useQuery({
    queryKey: ['funnel', groupId],
    queryFn: () => analyticsApi.getFunnel(groupId),
    staleTime: 5 * 60 * 1000, // 5-min cache
  });
};
