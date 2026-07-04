import { Box, Card, CardContent, Typography, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, Chip, Button, CircularProgress } from '@mui/material';
import { useArrearsData } from '../hooks/useArrearsData';

interface ArrearsDashboardProps {
  groupId: string;
  memberId?: string;
}

export const ArrearsDashboard = ({ groupId, memberId }: ArrearsDashboardProps) => {
  const { data, isLoading, error } = useArrearsData(groupId, memberId);

  if (isLoading) return <CircularProgress />;
  if (error) return <Typography color="error">Error loading arrears data</Typography>;
  if (!data) return <Typography>No data available</Typography>;

  const getUrgencyColor = (daysOverdue: number): 'success' | 'warning' | 'error' => {
    if (daysOverdue < 30) return 'success';
    if (daysOverdue < 60) return 'warning';
    return 'error';
  };

  return (
    <Box sx={{ padding: 2 }}>
      <Typography variant="h2" sx={{ marginBottom: 2 }}>
        Arrears Analysis
      </Typography>

      <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(250px, 1fr))', gap: 2, marginBottom: 3 }}>
        <Card>
          <CardContent>
            <Typography color="textSecondary">Total Overdue</Typography>
            <Typography variant="h5">{data.totalOverdueLoans} loans</Typography>
            <Typography variant="body2">TZS {(data.totalOverdueAmount / 1000000).toFixed(1)}M</Typography>
          </CardContent>
        </Card>

        <Card>
          <CardContent>
            <Typography color="textSecondary">Avg Days Overdue</Typography>
            <Typography variant="h5">{data.averageDaysOverdue} days</Typography>
          </CardContent>
        </Card>

        <Card>
          <CardContent>
            <Typography color="textSecondary">30-60 Days</Typography>
            <Typography variant="h5">{data.oldest30Days} loans</Typography>
          </CardContent>
        </Card>

        <Card>
          <CardContent>
            <Typography color="textSecondary">60+ Days</Typography>
            <Typography variant="h5">{data.oldest60Days} loans</Typography>
          </CardContent>
        </Card>
      </Box>

      <TableContainer component={Card}>
        <Table>
          <TableHead sx={{ backgroundColor: '#f5f5f5' }}>
            <TableRow>
              <TableCell>Member</TableCell>
              <TableCell align="right">Loans</TableCell>
              <TableCell align="right">Amount</TableCell>
              <TableCell align="right">Days OD</TableCell>
              <TableCell>Status</TableCell>
              <TableCell>Last Activity</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {data.memberArrears.map((arrear) => (
              <TableRow key={arrear.memberId}>
                <TableCell>{arrear.memberName}</TableCell>
                <TableCell align="right">{arrear.overdueLoansCount}</TableCell>
                <TableCell align="right">TZS {(arrear.overdueAmount / 1000).toFixed(0)}K</TableCell>
                <TableCell align="right">{arrear.daysOverdue}</TableCell>
                <TableCell>
                  <Chip
                    label={arrear.daysOverdue < 30 ? 'At Risk' : arrear.daysOverdue < 60 ? 'Warning' : 'Critical'}
                    color={getUrgencyColor(arrear.daysOverdue)}
                    size="small"
                  />
                </TableCell>
                <TableCell>{arrear.lastActivityDate}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </TableContainer>

      <Button variant="contained" sx={{ marginTop: 2 }}>
        Export CSV
      </Button>
    </Box>
  );
};
