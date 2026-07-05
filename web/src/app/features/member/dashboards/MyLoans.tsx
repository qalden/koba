import { Box, Card, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, Typography, CircularProgress, Button, ToggleButton, ToggleButtonGroup } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import type { RootState } from '../../../store';
import { useSelector, useDispatch } from 'react-redux';
import { setMyLoanFilter } from '../../../slices/memberSlice';

export const MyLoans = () => {
  const auth = useSelector((state: RootState) => state.auth);
  const filter = useSelector((state: RootState) => state.member.myLoanFilter);
  const dispatch = useDispatch();

  const { isLoading } = useQuery({
    queryKey: ['myloans', auth.groupId],
    queryFn: () => new Promise(resolve => setTimeout(() => resolve({ loans: [] }), 100)),
  });

  if (isLoading) return <CircularProgress />;

  return (
    <Box sx={{ padding: 2 }}>
      <Typography variant="h3" sx={{ marginBottom: 2 }}>My Loans</Typography>

      <Box sx={{ marginBottom: 2 }}>
        <ToggleButtonGroup
          value={filter}
          exclusive
          onChange={(_, newFilter) => newFilter && dispatch(setMyLoanFilter(newFilter as any))}
        >
          <ToggleButton value="ACTIVE">Active Only</ToggleButton>
          <ToggleButton value="ALL">Show All</ToggleButton>
        </ToggleButtonGroup>
      </Box>

      <TableContainer component={Card}>
        <Table>
          <TableHead sx={{ backgroundColor: '#f5f5f5' }}>
            <TableRow>
              <TableCell>Loan Date</TableCell>
              <TableCell align="right">Amount</TableCell>
              <TableCell align="right">Rate</TableCell>
              <TableCell>Ends</TableCell>
              <TableCell align="right">Days OD</TableCell>
              <TableCell>Status</TableCell>
              <TableCell align="right">Paid</TableCell>
              <TableCell align="right">Due</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {/* Placeholder - integrate with loan-service API in next phase */}
            <TableRow>
              <TableCell colSpan={8} align="center">No loan data available</TableCell>
            </TableRow>
          </TableBody>
        </Table>
      </TableContainer>

      <Button variant="contained" sx={{ marginTop: 2 }}>Request New Loan</Button>
    </Box>
  );
};
