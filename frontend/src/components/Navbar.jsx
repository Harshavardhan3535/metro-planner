import { AppBar, Toolbar, Typography, Button, Box, Chip } from '@mui/material';
import { Link as RouterLink, useNavigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function Navbar() {
  const { user, logout, isAdmin } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  function handleLogout() {
    logout();
    navigate('/login');
  }

  function isActive(path) {
    return location.pathname === path;
  }

  return (
    <AppBar position="sticky" elevation={0}
            sx={{ borderBottom: 1, borderColor: 'divider', bgcolor: 'background.paper', color: 'text.primary' }}>
      <Toolbar>
        <Typography variant="h5" component={RouterLink} to="/"
                    sx={{ flexGrow: 1, textDecoration: 'none', color: 'primary.main', fontWeight: 700 }}>
          Metro Planner
        </Typography>
        <Box sx={{ display: 'flex', gap: 1, alignItems: 'center' }}>
          <Button component={RouterLink} to="/"
                  color={isActive('/') ? 'primary' : 'inherit'}
                  variant={isActive('/') ? 'outlined' : 'text'}>
            Search
          </Button>
          <Button component={RouterLink} to="/lines"
                  color={isActive('/lines') ? 'primary' : 'inherit'}
                  variant={isActive('/lines') ? 'outlined' : 'text'}>
            Lines
          </Button>
          <Button component={RouterLink} to="/compare"
                  color={isActive('/compare') ? 'primary' : 'inherit'}
                  variant={isActive('/compare') ? 'outlined' : 'text'}>
            Compare
          </Button>
          {isAdmin && (
            <Button component={RouterLink} to="/admin"
                    color={isActive('/admin') ? 'primary' : 'inherit'}
                    variant={isActive('/admin') ? 'outlined' : 'text'}>
              Admin
            </Button>
          )}
          {user ? (
            <>
              <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, ml: 1 }}>
                <Typography sx={{ fontSize: 14 }}>{user.email}</Typography>
                {user.role === 'ADMIN' && <Chip label="ADMIN" color="primary" size="small" />}
              </Box>
              <Button onClick={handleLogout}>Logout</Button>
            </>
          ) : (
            <>
              <Button component={RouterLink} to="/login"
                      color={isActive('/login') ? 'primary' : 'inherit'}
                      variant={isActive('/login') ? 'outlined' : 'text'}>
                Login
              </Button>
              <Button component={RouterLink} to="/register"
                      color={isActive('/register') ? 'primary' : 'inherit'}
                      variant={isActive('/register') ? 'outlined' : 'text'}>
                Register
              </Button>
            </>
          )}
        </Box>
      </Toolbar>
    </AppBar>
  );
}
