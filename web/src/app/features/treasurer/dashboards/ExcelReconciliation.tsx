import {
  Box,
  Card,
  CardContent,
  Typography,
  Button,
  LinearProgress,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Alert,
  CircularProgress,
} from '@mui/material';
import { useState } from 'react';
import { useReconciliation } from '../hooks/useReconciliation';

interface ExcelReconciliationProps {
  groupId: string;
}

export const ExcelReconciliation = ({ groupId }: ExcelReconciliationProps) => {
  const { uploadExcel, pollStatus, resolve, reconciliationId } = useReconciliation(groupId);
  const [selectedFile, setSelectedFile] = useState<File | null>(null);

  const handleFileSelect = (event: React.ChangeEvent<HTMLInputElement>) => {
    if (event.target.files?.[0]) {
      setSelectedFile(event.target.files[0]);
    }
  };

  const handleUpload = async () => {
    if (!selectedFile) return;
    try {
      await uploadExcel(selectedFile);
    } catch (error) {
      console.error('Upload failed:', error);
    }
  };

  const statusData = pollStatus.data;

  return (
    <Box sx={{ padding: 2 }}>
      <Typography variant="h2" sx={{ marginBottom: 2 }}>
        Excel Reconciliation Console
      </Typography>

      {!reconciliationId ? (
        <Card sx={{ marginBottom: 3 }}>
          <CardContent>
            <Typography variant="h6" sx={{ marginBottom: 2 }}>
              Step 1: Upload Excel File
            </Typography>
            <input
              type="file"
              accept=".xlsx,.xls"
              onChange={handleFileSelect}
              style={{ marginBottom: '1rem' }}
            />
            <Button variant="contained" onClick={handleUpload} disabled={!selectedFile}>
              Upload
            </Button>
          </CardContent>
        </Card>
      ) : (
        <>
          <Card sx={{ marginBottom: 3 }}>
            <CardContent>
              <Typography variant="h6" sx={{ marginBottom: 2 }}>
                Step 2: Reconciliation Progress
              </Typography>
              <LinearProgress variant="determinate" value={statusData?.progress || 0} sx={{ marginBottom: 1 }} />
              <Typography variant="body2">Status: {statusData?.status || 'Loading...'}</Typography>
              {statusData && (
                <>
                  <Typography variant="body2">Matched: {statusData.matchedCount} transactions</Typography>
                  <Typography variant="body2">Variance: TZS {(statusData.variance / 1000).toFixed(0)}K</Typography>
                </>
              )}
            </CardContent>
          </Card>

          {statusData?.status === 'MATCHING' && (
            <Card sx={{ marginBottom: 3 }}>
              <CardContent>
                <Typography variant="h6" sx={{ marginBottom: 2 }}>
                  Step 3: Reconciliation Results
                </Typography>
                <Alert severity="info" sx={{ marginBottom: 2 }}>
                  Matched: {statusData.matchedCount} | Unmatched (Excel): {statusData.unmatchedExcel.length} | Unmatched
                  (System): {statusData.unmatchedSystem.length}
                </Alert>

                {statusData.unmatchedExcel.length > 0 && (
                  <Box sx={{ marginBottom: 2 }}>
                    <Typography variant="subtitle2">Unmatched from Excel:</Typography>
                    <TableContainer>
                      <Table size="small">
                        <TableHead>
                          <TableRow>
                            <TableCell>Member</TableCell>
                            <TableCell align="right">Amount</TableCell>
                            <TableCell>Type</TableCell>
                            <TableCell>Date</TableCell>
                          </TableRow>
                        </TableHead>
                        <TableBody>
                          {statusData.unmatchedExcel.slice(0, 5).map((row, i) => (
                            <TableRow key={i}>
                              <TableCell>{row.member}</TableCell>
                              <TableCell align="right">TZS {(row.amount / 1000).toFixed(0)}K</TableCell>
                              <TableCell>{row.type}</TableCell>
                              <TableCell>{row.date}</TableCell>
                            </TableRow>
                          ))}
                        </TableBody>
                      </Table>
                    </TableContainer>
                  </Box>
                )}

                <Button
                  variant="contained"
                  color="success"
                  onClick={() => resolve([])}
                  disabled={pollStatus.isLoading}
                >
                  Approve &amp; Resolve
                </Button>
              </CardContent>
            </Card>
          )}

          {pollStatus.isLoading && <CircularProgress />}
        </>
      )}
    </Box>
  );
};
