import { Box, Card, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, Typography, Button, CircularProgress } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import type { RootState } from '../../../store';
import { useSelector } from 'react-redux';

export const TransactionHistory = () => {
  const auth = useSelector((state: RootState) => state.auth);

  const { isLoading } = useQuery({
    queryKey: ['transactions', auth.groupId],
    queryFn: () => Promise.resolve([]),
  });

  if (isLoading) return <CircularProgress />;

  return (
    <Box sx={{ padding: 2 }}>
      <Typography variant="h3" sx={{ marginBottom: 2 }}>Transaction History</Typography>

      <TableContainer component={Card}>
        <Table>
          <TableHead sx={{ backgroundColor: '#f5f5f5' }}>
            <TableRow>
              <TableCell>Date</TableCell>
              <TableCell>Type</TableCell>
              <TableCell align="right">Amount</TableCell>
              <TableCell align="right">Balance</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            <TableRow>
              <TableCell colSpan={4} align="center">No transactions</TableCell>
            </TableRow>
          </TableBody>
        </Table>
      </TableContainer>

      <Button variant="contained" sx={{ marginTop: 2 }}>Export CSV</Button>
    </Box>
  );
};
