import { useEffect, useState } from 'react';
import { useSearchParams, useNavigate } from 'react-router-dom';
import {
  Box, Card, CardContent, Typography, Chip, Button, Alert, CircularProgress,
  Grid, Stack, Divider, ToggleButton, ToggleButtonGroup
} from '@mui/material';
import ArrowForwardIcon from '@mui/icons-material/ArrowForward';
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
  const [stopsResult, setStopsResult] = useState(null);
  const [transfersResult, setTransfersResult] = useState(null);
  const [error, setError] = useState('');
  const [view, setView] = useState('STOPS');

  useEffect(() => {
    const q = { from, to };
    Promise.all([
      api.get(`/api/versions/${versionId}/route`, { params: { ...q, mode: 'FEWEST_STOPS' } }),
      api.get(`/api/versions/${versionId}/route`, { params: { ...q, mode: 'FEWEST_TRANSFERS' } }),
    ]).then(([s, t]) => { setStopsResult(s.data); setTransfersResult(t.data); })
      .catch((err) => setError(err?.response?.data?.message || 'Route failed'));
  }, [versionId, from, to]);

  if (error) return <Alert severity="error" sx={{ m: 4 }}>{error}</Alert>;
  if (!stopsResult || !transfersResult) return <Box sx={{ p: 4 }}><CircularProgress /></Box>;

  const sameRoute = JSON.stringify(stopsResult.legs) === JSON.stringify(transfersResult.legs);
  const active = view === 'STOPS' ? stopsResult : transfersResult;

  if (!active.legs || active.legs.length === 0) {
    return <Alert severity="info" sx={{ m: 4 }}>No route found between these stations.</Alert>;
  }

  return (
    <Box sx={{ maxWidth: 900, mx: 'auto', mt: 4, px: 2 }}>
      <Typography variant="h5" gutterBottom>Routes</Typography>

      <ToggleButtonGroup
        value={view}
        exclusive
        onChange={(_, v) => v && setView(v)}
        sx={{ mb: 2 }}
      >
        <ToggleButton value="STOPS">
          Fewest stops — {stopsResult.totalStops} stops, {stopsResult.totalTransfers} transfer{stopsResult.totalTransfers !== 1 ? 's' : ''}
        </ToggleButton>
        <ToggleButton value="TRANSFERS">
          Fewest transfers — {transfersResult.totalStops} stops, {transfersResult.totalTransfers} transfer{transfersResult.totalTransfers !== 1 ? 's' : ''}
        </ToggleButton>
      </ToggleButtonGroup>

      {sameRoute && (
        <Alert severity="info" sx={{ mb: 2 }}>
          Both modes produce the same route for this trip.
        </Alert>
      )}

      <Grid container spacing={2}>
        <Grid item xs={12} md={8}>
          <Card variant="outlined">
            <CardContent>
              <Stack direction="row" spacing={1} sx={{ mb: 2 }}>
                <Chip label={`${active.totalStops} stops`} />
                <Chip label={`${active.totalTransfers} transfer${active.totalTransfers !== 1 ? 's' : ''}`} />
                <Chip label={`${active.estimatedTravelTime?.value} min (est.)`} color="primary" variant="outlined" />
                <Chip label={`₹${active.estimatedFare?.value} (est.)`} color="primary" variant="outlined" />
              </Stack>

              {active.legs.map((leg, li) => {
                const color = LINE_COLORS[leg.lineCode] || LINE_COLORS.default;
                return (
                  <Box key={li} sx={{ mt: 3 }}>
                    <Stack direction="row" spacing={1} alignItems="center" sx={{ mb: 1 }}>
                      <Box sx={{ width: 16, height: 16, borderRadius: 1, bgcolor: color }} />
                      <Typography variant="h5" sx={{ color }}>Line {leg.lineCode}</Typography>
                    </Stack>
                    <Box sx={{ position: 'relative', pl: 4 }}>
                      <Box sx={{ position: 'absolute', left: 11, top: 8, bottom: 8, width: 3, bgcolor: color }} />
                      {leg.stations.map((s, si) => {
                        const isFirst = li === 0 && si === 0;
                        const isLast = li === active.legs.length - 1 && si === leg.stations.length - 1;
                        const isTransfer = si === leg.stations.length - 1 && li < active.legs.length - 1;
                        return (
                          <Box key={`${leg.lineCode}-${s.sequence}`}
                               sx={{ display: 'flex', alignItems: 'center', my: 1.5 }}>
                            <Box sx={{
                              width: isTransfer ? 30 : isFirst || isLast ? 26 : 18,
                              height: isTransfer ? 30 : isFirst || isLast ? 26 : 18,
                              borderRadius: '50%',
                              bgcolor: isTransfer ? '#ff9800' : color,
                              border: isFirst || isLast || isTransfer ? '3px solid #fff' : 'none',
                              boxShadow: 1,
                              position: 'relative', left: isTransfer ? -19 : (isFirst || isLast ? -17 : -13),
                              display: 'flex', alignItems: 'center', justifyContent: 'center',
                              color: '#fff', fontSize: 10, fontWeight: 700,
                            }}>
                              {isFirst ? 'F' : isLast ? 'T' : isTransfer ? '↔' : ''}
                            </Box>
                            <Typography sx={{
                              ml: 1.5, fontSize: 14,
                              fontWeight: isFirst || isLast || isTransfer ? 700 : 400,
                            }}>
                              {s.stationName}
                              {isFirst && <Chip label="FROM" size="small" color="primary" sx={{ ml: 1 }} />}
                              {isLast && <Chip label="TO" size="small" color="success" sx={{ ml: 1 }} />}
                              {isTransfer && <Chip label="CHANGE HERE" size="small" color="warning" sx={{ ml: 1 }} />}
                            </Typography>
                          </Box>
                        );
                      })}
                    </Box>
                  </Box>
                );
              })}

              <Divider sx={{ my: 2 }} />
              <Typography sx={{ fontSize: 12, color: 'text.secondary' }}>
                <strong>Estimated fare:</strong> ₹{active.estimatedFare?.value} {active.estimatedFare?.currency} — {active.estimatedFare?.note}
              </Typography>
              <Typography sx={{ fontSize: 12, color: 'text.secondary' }}>
                <strong>Estimated travel time:</strong> {active.estimatedTravelTime?.value} {active.estimatedTravelTime?.currency} — {active.estimatedTravelTime?.note}
              </Typography>
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12} md={4}>
          <Card variant="outlined">
            <CardContent>
              <Typography variant="h5" gutterBottom>How this was computed</Typography>
              <Typography sx={{ fontSize: 13, mb: 1 }}>
                <strong>Algorithm:</strong> 0-1 BFS
              </Typography>
              <Typography sx={{ fontSize: 13, mb: 1 }}>
                {view === 'STOPS'
                  ? 'FEWEST_STOPS — minimizes number of stops. Transfers cost 0 stops.'
                  : 'FEWEST_TRANSFERS — minimizes line changes. Stops cost 0 transfers.'}
              </Typography>
              <Typography sx={{ fontSize: 13, mb: 1 }}>
                <strong>Graph:</strong> station-on-line nodes, ride edges (stop=1, transfer=0) and transfer edges (stop=0, transfer=1), bidirectional.
              </Typography>
              <Typography sx={{ fontSize: 13, mb: 1 }}>
                <strong>Complexity:</strong> O(V + E) per query.
              </Typography>
              <Divider sx={{ my: 1.5 }} />
              <Typography sx={{ fontSize: 12, color: 'text.secondary' }}>
                The fare and travel time are <strong>estimated</strong> from editable assumption tables (no official fare or schedule is published for the planned network).
              </Typography>
            </CardContent>
          </Card>
        </Grid>
      </Grid>

      <Button sx={{ mt: 3 }} onClick={() => navigate(-1)}>Back to search</Button>
    </Box>
  );
}
