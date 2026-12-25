import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import Navbar from './components/Navbar';
import AdminRoute from './components/AdminRoute';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import SearchPage from './pages/SearchPage';
import ResultPage from './pages/ResultPage';
import LinesPage from './pages/LinesPage';
import ComparePage from './pages/ComparePage';
import AdminPage from './pages/AdminPage';
import { Box } from '@mui/material';

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Navbar />
        <Box sx={{ p: 2 }}>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/" element={<SearchPage />} />
            <Route path="/result" element={<ResultPage />} />
            <Route path="/lines" element={<LinesPage />} />
            <Route path="/compare" element={<ComparePage />} />
            <Route path="/admin" element={<AdminRoute><AdminPage /></AdminRoute>} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </Box>
      </BrowserRouter>
    </AuthProvider>
  );
}
