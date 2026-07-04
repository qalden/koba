import { Box, Drawer, List, ListItem, ListItemButton, ListItemText, AppBar, Toolbar, Typography, Container } from '@mui/material';
import { Routes, Route, useNavigate } from 'react-router-dom';
import { useState } from 'react';
import { FunnelDashboard } from './dashboards/FunnelDashboard';
import { ArrearsDashboard } from './dashboards/ArrearsDashboard';
import { AttributionDashboard } from './dashboards/AttributionDashboard';
import { ProjectionDashboard } from './dashboards/ProjectionDashboard';
import { ExcelReconciliation } from './dashboards/ExcelReconciliation';
import { useAuth } from '../auth/AuthContext';

const DRAWER_WIDTH = 240;

const menuItems = [
  { label: 'Loan Funnel', path: '/treasurer/funnel' },
  { label: 'Arrears Analysis', path: '/treasurer/arrears' },
  { label: 'Member Attribution', path: '/treasurer/attribution' },
  { label: 'Share-Out Projection', path: '/treasurer/projection' },
  { label: 'Excel Reconciliation', path: '/treasurer/reconciliation' },
];

export const TreasurerLayout = ({ groupId }: { groupId: string }) => {
  const [mobileOpen, setMobileOpen] = useState(false);
  const navigate = useNavigate();
  const auth = useAuth();

  const drawer = (
    <Box>
      <Toolbar>
        <Typography variant="h6">Treasurer Menu</Typography>
      </Toolbar>
      <List>
        {menuItems.map((item) => (
          <ListItem key={item.path} disablePadding>
            <ListItemButton
              onClick={() => {
                navigate(item.path);
                setMobileOpen(false);
              }}
            >
              <ListItemText primary={item.label} />
            </ListItemButton>
          </ListItem>
        ))}
      </List>
    </Box>
  );

  return (
    <Box sx={{ display: 'flex' }}>
      <AppBar sx={{ width: { sm: `calc(100% - ${DRAWER_WIDTH}px)` }, ml: { sm: `${DRAWER_WIDTH}px` } }}>
        <Toolbar>
          <Typography variant="h6" sx={{ flexGrow: 1 }}>
            KobaTrust - Treasurer Dashboard
          </Typography>
          <Typography variant="body2">{auth.userRole}</Typography>
        </Toolbar>
      </AppBar>

      <Box
        component="nav"
        sx={{ width: { sm: DRAWER_WIDTH }, flexShrink: { sm: 0 } }}
      >
        <Drawer
          variant="temporary"
          open={mobileOpen}
          onClose={() => setMobileOpen(false)}
          ModalProps={{ keepMounted: true }}
          sx={{ display: { xs: 'block', sm: 'none' } }}
        >
          {drawer}
        </Drawer>
        <Drawer
          variant="permanent"
          sx={{ display: { xs: 'none', sm: 'block' } }}
          open
        >
          {drawer}
        </Drawer>
      </Box>

      <Box component="main" sx={{ flexGrow: 1, p: 3, width: { sm: `calc(100% - ${DRAWER_WIDTH}px)` } }}>
        <Toolbar /> {/* Add spacing for AppBar */}
        <Container maxWidth="lg">
          <Routes>
            <Route path="/funnel" element={<FunnelDashboard groupId={groupId} />} />
            <Route path="/arrears" element={<ArrearsDashboard groupId={groupId} />} />
            <Route path="/attribution" element={<AttributionDashboard groupId={groupId} />} />
            <Route path="/projection" element={<ProjectionDashboard groupId={groupId} />} />
            <Route path="/reconciliation" element={<ExcelReconciliation groupId={groupId} />} />
            <Route path="/" element={<FunnelDashboard groupId={groupId} />} />
          </Routes>
        </Container>
      </Box>
    </Box>
  );
};
