import { useQuery } from '@tanstack/react-query';
import { analyticsApi } from '../../../api/analyticsApi';

export const useProjectionData = (groupId: string, memberId?: string) => {
  return useQuery({
    queryKey: ['projection', groupId, memberId],
    queryFn: () => analyticsApi.getProjection(groupId, memberId),
    staleTime: 5 * 60 * 1000,
  });
};
