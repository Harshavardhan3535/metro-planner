import { createTheme } from '@mui/material/styles';

export const theme = createTheme({
  palette: {
    primary: { main: '#1976d2' },
    background: { default: '#fafafa' },
  },
  spacing: 8,
  typography: {
    fontFamily: 'Inter, system-ui, sans-serif',
    h5: { fontSize: 22 },
    body1: { fontSize: 14 },
    caption: { fontSize: 12 },
  },
});
