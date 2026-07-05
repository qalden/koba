import { Box, Card, CardContent, Typography, Button, CircularProgress } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { analyticsApi } from '../../../api/analyticsApi';
import type { RootState } from '../../../store';
import { useSelector } from 'react-redux';

export const PortfolioDashboard = () => {
  const auth = useSelector((state: RootState) => state.auth);
  const groupId = auth.groupId;

  const { data, isLoading } = useQuery({
    queryKey: ['portfolio', groupId, auth.userRole],
    queryFn: () => groupId ? analyticsApi.getAttribution(groupId, auth.userRole) : Promise.reject('No group'),
  });

  if (isLoading) return <CircularProgress />;
  if (!data?.memberAttributions?.length) return <Typography>No portfolio data</Typography>;

  const member = data.memberAttributions[0];

  return (
    <Box sx={{ padding: 2 }}>
      <Typography variant="h2" sx={{ marginBottom: 2 }}>
        My Portfolio
      </Typography>

      <Typography variant="h6" sx={{ marginBottom: 3 }}>
        Hi, {member.memberName} • {data.groupName}
      </Typography>

      <Box sx={{
        display: 'grid',
        gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', md: 'repeat(4, 1fr)' },
        gap: 2,
        marginBottom: 3
      }}>
        <Card sx={{ backgroundColor: member.balanceDirection === 'POSITIVE' ? '#e8f5e9' : '#ffebee' }}>
          <CardContent>
            <Typography color="textSecondary">My Balance</Typography>
            <Typography variant="h5">TZS {(member.currentBalance / 1000).toFixed(0)}K</Typography>
            <Typography variant="body2">{member.balanceDirection === 'POSITIVE' ? '✓ Positive' : '✗ Negative'}</Typography>
          </CardContent>
        </Card>

        <Card>
          <CardContent>
            <Typography color="textSecondary">Contributed</Typography>
            <Typography variant="h5">TZS {(member.totalContributed / 1000).toFixed(0)}K</Typography>
          </CardContent>
        </Card>

        <Card>
          <CardContent>
            <Typography color="textSecondary">Borrowed</Typography>
            <Typography variant="h5">TZS {(member.totalBorrowed / 1000).toFixed(0)}K</Typography>
          </CardContent>
        </Card>

        <Card>
          <CardContent>
            <Typography color="textSecondary">Interest Earned</Typography>
            <Typography variant="h5">TZS {(member.interestEarned / 1000).toFixed(0)}K</Typography>
          </CardContent>
        </Card>
      </Box>

      <Card>
        <CardContent>
          <Typography variant="h6">Recent Activity</Typography>
          <Button variant="contained" sx={{ marginTop: 2 }}>
            View Details
          </Button>
        </CardContent>
      </Card>
    </Box>
  );
};
