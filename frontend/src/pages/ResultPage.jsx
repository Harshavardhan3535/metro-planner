import { useEffect, useState } from 'react';
import { useSearchParams, useNavigate } from 'react-router-dom';
import { Box, Card, CardContent, Typography, Chip, Button, Alert, CircularProgress } from '@mui/material';
import api from '../api/axios';

const LINE_COLORS = {
  I: '#1976d2',
  II: '#388e3c',
  III: '#d32f2f',
  IV: '#7b1fa2',
  default: '#616161',
};

export default function ResultPage() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const versionId = params.get('versionId');
  const from = params.get('from');
  const to = params.get('to');
  const mode = params.get('mode') || 'FEWEST_STOPS';
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    api.get(`/api/versions/${versionId}/route`, { params: { from, to, mode } })
      .then((res) => setResult(res.data))
      .catch((err) => setError(err?.response?.data?.message || 'Route failed'));
  }, [versionId, from, to, mode]);

  if (error) return <Alert severity="error" sx={{ m: 4 }}>{error}</Alert>;
  if (!result) return <Box sx={{ p: 4 }}><CircularProgress /></Box>;
  if (!result.legs || result.legs.length === 0) return <Alert severity="info" sx={{ m: 4 }}>No route found.</Alert>;

  return (
    <Box sx={{ maxWidth: 700, mx: 'auto', mt: 4 }}>
      <Card variant="outlined">
        <CardContent>
          <Typography variant="h5" gutterBottom>
            Route — {mode === 'FEWEST_STOPS' ? 'Fewest stops' : 'Fewest transfers'}
          </Typography>
          <Box sx={{ display: 'flex', gap: 1, mb: 2 }}>
            <Chip label={`${result.totalStops} stops`} />
            <Chip label={`${result.totalTransfers} transfers`} />
          </Box>

          {result.legs.map((leg, li) => (
            <Box key={li} sx={{ mt: 3 }}>
              <Typography variant="h5" sx={{ color: LINE_COLORS[leg.lineCode] || LINE_COLORS.default }}>
                Line {leg.lineCode}
              </Typography>
              <Box sx={{ position: 'relative', pl: 4 }}>
                <Box sx={{ position: 'absolute', left: 11, top: 0, bottom: 0, width: 3,
                           bgcolor: LINE_COLORS[leg.lineCode] || LINE_COLORS.default }} />
                {leg.stations.map((s) => (
                  <Box key={`${leg.lineCode}-${s.sequence}`} sx={{ display: 'flex', alignItems: 'center', my: 2 }}>
                    <Box sx={{ width: 24, height: 24, borderRadius: '50%',
                               bgcolor: LINE_COLORS[leg.lineCode] || LINE_COLORS.default,
                               position: 'relative', left: -12 }} />
                    <Typography sx={{ ml: 1, fontSize: 14 }}>{s.stationName}</Typography>
                  </Box>
                ))}
              </Box>
            </Box>
          ))}

          {result.transferPoints?.length > 0 && (
            <Box sx={{ mt: 2 }}>
              <Typography variant="caption">Transfers at: {result.transferPoints.join(', ')}</Typography>
            </Box>
          )}

          <Box sx={{ mt: 3, display: 'flex', gap: 2 }}>
            <Card variant="outlined" sx={{ flex: 1 }}>
              <CardContent>
                <Typography variant="caption">Estimated fare (assumption)</Typography>
                <Typography variant="h5">{result.estimatedFare?.value} {result.estimatedFare?.currency}</Typography>
                <Typography variant="caption" color="text.secondary">{result.estimatedFare?.note}</Typography>
              </CardContent>
            </Card>
            <Card variant="outlined" sx={{ flex: 1 }}>
              <CardContent>
                <Typography variant="caption">Estimated travel time</Typography>
                <Typography variant="h5">{result.estimatedTravelTime?.value} {result.estimatedTravelTime?.currency}</Typography>
                <Typography variant="caption" color="text.secondary">{result.estimatedTravelTime?.note}</Typography>
              </CardContent>
            </Card>
          </Box>

          <Button sx={{ mt: 3 }} onClick={() => navigate(-1)}>Back</Button>
        </CardContent>
      </Card>
    </Box>
  );
}
