import { Box, Card, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, Typography, Button, CircularProgress, Chip } from '@mui/material';
import { useAttributionData } from '../hooks/useAttributionData';

interface AttributionDashboardProps {
  groupId: string;
  memberId?: string;
}

export const AttributionDashboard = ({ groupId, memberId }: AttributionDashboardProps) => {
  const { data, isLoading, error } = useAttributionData(groupId, memberId);

  if (isLoading) return <CircularProgress />;
  if (error) return <Typography color="error">Error loading attribution data</Typography>;
  if (!data) return <Typography>No data available</Typography>;

  return (
    <Box sx={{ padding: 2 }}>
      <Typography variant="h2" sx={{ marginBottom: 2 }}>
        Member Attribution & Balance
      </Typography>

      <Typography variant="subtitle1" sx={{ marginBottom: 3 }}>
        Group: {data.groupName}
      </Typography>

      <TableContainer component={Card}>
        <Table>
          <TableHead sx={{ backgroundColor: '#f5f5f5' }}>
            <TableRow>
              <TableCell>Member</TableCell>
              <TableCell align="right">Contributed</TableCell>
              <TableCell align="right">Borrowed</TableCell>
              <TableCell align="right">Repaid</TableCell>
              <TableCell align="right">Interest</TableCell>
              <TableCell align="right">Penalties</TableCell>
              <TableCell align="right">Balance</TableCell>
              <TableCell>Status</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {data.memberAttributions.map((member) => (
              <TableRow key={member.memberId}>
                <TableCell>{member.memberName}</TableCell>
                <TableCell align="right">TZS {(member.totalContributed / 1000).toFixed(0)}K</TableCell>
                <TableCell align="right">TZS {(member.totalBorrowed / 1000).toFixed(0)}K</TableCell>
                <TableCell align="right">TZS {(member.totalRepaid / 1000).toFixed(0)}K</TableCell>
                <TableCell align="right">TZS {(member.interestEarned / 1000).toFixed(0)}K</TableCell>
                <TableCell align="right">TZS {(member.penaltiesPaid / 1000).toFixed(0)}K</TableCell>
                <TableCell align="right" sx={{ fontWeight: 'bold' }}>
                  TZS {(member.currentBalance / 1000).toFixed(0)}K
                </TableCell>
                <TableCell>
                  <Chip
                    label={member.balanceDirection}
                    color={member.balanceDirection === 'POSITIVE' ? 'success' : 'error'}
                    size="small"
                  />
                </TableCell>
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
