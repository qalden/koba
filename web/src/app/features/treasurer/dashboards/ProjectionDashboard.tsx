import { Box, Card, CardContent, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, Typography, Button, CircularProgress } from '@mui/material';
import { useProjectionData } from '../hooks/useProjectionData';

interface ProjectionDashboardProps {
  groupId: string;
  memberId?: string;
}

export const ProjectionDashboard = ({ groupId, memberId }: ProjectionDashboardProps) => {
  const { data, isLoading, error } = useProjectionData(groupId, memberId);

  if (isLoading) return <CircularProgress />;
  if (error) return <Typography color="error">Error loading projection data</Typography>;
  if (!data) return <Typography>No data available</Typography>;

  return (
    <Box sx={{ padding: 2 }}>
      <Typography variant="h2" sx={{ marginBottom: 2 }}>
        Share-Out Projections
      </Typography>

      <Card sx={{ marginBottom: 3 }}>
        <CardContent>
          <Typography variant="h6">Current Pool Balance</Typography>
          <Typography variant="h4" sx={{ fontWeight: 'bold', color: 'primary.main' }}>
            TZS {(data.currentPoolBalance / 1000000).toFixed(2)}M
          </Typography>
          <Typography variant="body2" sx={{ marginTop: 1 }}>
            Based on current contributions. Share-out happens quarterly or as decided by the group.
          </Typography>
        </CardContent>
      </Card>

      <TableContainer component={Card}>
        <Table>
          <TableHead sx={{ backgroundColor: '#f5f5f5' }}>
            <TableRow>
              <TableCell>Member</TableCell>
              <TableCell align="right">Contribution (%)</TableCell>
              <TableCell align="right">Total Contributed</TableCell>
              <TableCell align="right">Projected Share</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {data.memberProjections.map((member) => (
              <TableRow key={member.memberId}>
                <TableCell>{member.memberName}</TableCell>
                <TableCell align="right">{member.contributionPercentage.toFixed(1)}%</TableCell>
                <TableCell align="right">TZS {(member.totalContributed / 1000).toFixed(0)}K</TableCell>
                <TableCell align="right" sx={{ fontWeight: 'bold' }}>
                  TZS {(member.projectedShare / 1000).toFixed(0)}K
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </TableContainer>

      <Button variant="contained" sx={{ marginTop: 2 }}>
        Run Share-Out
      </Button>
      <Button variant="outlined" sx={{ marginTop: 2, marginLeft: 1 }}>
        Export CSV
      </Button>
    </Box>
  );
};
