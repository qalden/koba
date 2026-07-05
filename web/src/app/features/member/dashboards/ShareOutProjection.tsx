import { Box, Card, CardContent, Typography, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, CircularProgress } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import type { RootState } from '../../../store';
import { useSelector } from 'react-redux';

export const ShareOutProjection = () => {
  const auth = useSelector((state: RootState) => state.auth);

  const { isLoading } = useQuery({
    queryKey: ['projection', auth.groupId],
    queryFn: () => Promise.resolve({}),
  });

  if (isLoading) return <CircularProgress />;

  return (
    <Box sx={{ padding: 2 }}>
      <Typography variant="h3" sx={{ marginBottom: 2 }}>Share-Out Projection</Typography>

      <Box sx={{
        display: 'grid',
        gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' },
        gap: 2,
        marginBottom: 3
      }}>
        <Card>
          <CardContent>
            <Typography color="textSecondary">Current Pool Balance</Typography>
            <Typography variant="h5">TZS 2,500,000</Typography>
          </CardContent>
        </Card>
        <Card>
          <CardContent>
            <Typography color="textSecondary">Your Projected Share</Typography>
            <Typography variant="h5">TZS 208,333</Typography>
          </CardContent>
        </Card>
      </Box>

      <Typography variant="h6" sx={{ marginBottom: 1 }}>Projection Breakdown</Typography>
      <TableContainer component={Card}>
        <Table>
          <TableHead sx={{ backgroundColor: '#f5f5f5' }}>
            <TableRow>
              <TableCell>Metric</TableCell>
              <TableCell align="right">Value</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            <TableRow>
              <TableCell>Total Members</TableCell>
              <TableCell align="right">12</TableCell>
            </TableRow>
            <TableRow>
              <TableCell>Pool Balance</TableCell>
              <TableCell align="right">TZS 2,500,000</TableCell>
            </TableRow>
            <TableRow>
              <TableCell>Share Per Member</TableCell>
              <TableCell align="right">TZS 208,333</TableCell>
            </TableRow>
          </TableBody>
        </Table>
      </TableContainer>
    </Box>
  );
};
