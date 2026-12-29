import { useState } from 'react';
import { Box, Card, CardContent, TextField, Button, Typography, Alert, Divider } from '@mui/material';
import { useNavigate, Link as RouterLink } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function LoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const { login } = useAuth();
  const navigate = useNavigate();

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    try {
      await login(email, password);
      navigate('/');
    } catch (err) {
      setError(err?.response?.data?.message || 'Login failed');
    }
  }

  return (
    <Box sx={{ display: 'flex', justifyContent: 'center', mt: 8 }}>
      <Card sx={{ width: 420 }} variant="outlined">
        <CardContent>
          <Typography variant="h5" gutterBottom>Sign in</Typography>
          {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
          <form onSubmit={handleSubmit}>
            <TextField label="Email" type="email" fullWidth margin="normal" value={email}
              onChange={(e) => setEmail(e.target.value)} required />
            <TextField label="Password" type="password" fullWidth margin="normal" value={password}
              onChange={(e) => setPassword(e.target.value)} required />
            <Button type="submit" variant="contained" fullWidth sx={{ mt: 2 }}>Login</Button>
          </form>
          <Typography sx={{ mt: 2, fontSize: 14 }}>
            Don't have an account? <RouterLink to="/register">Register</RouterLink>
          </Typography>
          <Divider sx={{ my: 2 }}>Try a demo account</Divider>
          <Typography sx={{ fontSize: 13, color: 'text.secondary' }}>
            <strong>Passenger:</strong> test@example.com / secret123<br />
            <strong>Admin:</strong> admin@metro.local / &lt;admin password&gt;
          </Typography>
        </CardContent>
      </Card>
    </Box>
  );
}
