import { Box, Card, CardContent, Typography, Button, CircularProgress } from '@mui/material';
import { useFunnelData } from '../hooks/useFunnelData';

interface FunnelDashboardProps {
  groupId: string;
}

export const FunnelDashboard = ({ groupId }: FunnelDashboardProps) => {
  const { data, isLoading, error } = useFunnelData(groupId);

  if (isLoading) return <CircularProgress />;
  if (error) return <Typography color="error">Error loading funnel data</Typography>;
  if (!data) return <Typography>No data available</Typography>;

  return (
    <Box sx={{ padding: 2 }}>
      <Typography variant="h2" sx={{ marginBottom: 2 }}>
        Loan Funnel Analysis
      </Typography>

      <Box sx={{
        display: 'grid',
        gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', md: 'repeat(4, 1fr)' },
        gap: 2,
        marginBottom: 3
      }}>
        <Card>
          <CardContent>
            <Typography color="textSecondary">REQUESTED</Typography>
            <Typography variant="h5">{data.requestedCount} loans</Typography>
            <Typography variant="body2">TZS {(data.requestedAmount / 1000000).toFixed(1)}M</Typography>
          </CardContent>
        </Card>

        <Card>
          <CardContent>
            <Typography color="textSecondary">APPROVED</Typography>
            <Typography variant="h5">{data.approvedCount} loans</Typography>
            <Typography variant="body2">TZS {(data.approvedAmount / 1000000).toFixed(1)}M</Typography>
          </CardContent>
        </Card>

        <Card>
          <CardContent>
            <Typography color="textSecondary">DISBURSED</Typography>
            <Typography variant="h5">{data.disbursedCount} loans</Typography>
            <Typography variant="body2">TZS {(data.disbursedAmount / 1000000).toFixed(1)}M</Typography>
          </CardContent>
        </Card>

        <Card>
          <CardContent>
            <Typography color="textSecondary">PENDING APPROVAL</Typography>
            <Typography variant="h5">{data.pendingApprovalCount} loans</Typography>
            <Typography variant="body2">TZS {(data.pendingApprovalAmount / 1000000).toFixed(1)}M</Typography>
          </CardContent>
        </Card>
      </Box>

      <Card>
        <CardContent>
          <Typography variant="h6" sx={{ marginBottom: 2 }}>
            Summary
          </Typography>
          <Typography variant="body2">
            Requested: {data.requestedCount} → Approved: {data.approvedCount} ({Math.round((data.approvedCount / data.requestedCount) * 100)}%)
          </Typography>
          <Typography variant="body2">
            Approved: {data.approvedCount} → Disbursed: {data.disbursedCount} ({Math.round((data.disbursedCount / data.approvedCount) * 100)}%)
          </Typography>
          <Button variant="contained" sx={{ marginTop: 2 }}>
            Export CSV
          </Button>
        </CardContent>
      </Card>
    </Box>
  );
};
