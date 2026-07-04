import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { reconciliationApi } from '../../../api/reconciliationApi';

export const useReconciliation = (groupId: string) => {
  const [reconciliationId, setReconciliationId] = useState<string | null>(null);

  const uploadExcel = async (file: File) => {
    const result = await reconciliationApi.uploadExcel(file, groupId);
    setReconciliationId(result.reconciliationId);
    return result;
  };

  const pollStatus = useQuery({
    queryKey: ['reconciliation', reconciliationId],
    queryFn: () => reconciliationApi.getStatus(reconciliationId!),
    enabled: !!reconciliationId,
    refetchInterval: 1000,
  });

  const resolve = async (resolutions: any[]) => {
    if (!reconciliationId) throw new Error('No reconciliation in progress');
    return reconciliationApi.resolve(reconciliationId, resolutions);
  };

  const getAudit = async () => {
    if (!reconciliationId) throw new Error('No reconciliation in progress');
    return reconciliationApi.getAudit(reconciliationId);
  };

  return { uploadExcel, pollStatus, resolve, getAudit, reconciliationId };
};
