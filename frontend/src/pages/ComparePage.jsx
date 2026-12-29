import { useEffect, useState } from 'react';
import {
  Box, Typography, Select, MenuItem, FormControl, InputLabel, Card, CardContent,
  Grid, List, ListItem, ListItemText, Chip, Alert, Divider
} from '@mui/material';
import api from '../api/axios';

export default function ComparePage() {
  const [versions, setVersions] = useState([]);
  const [baseId, setBaseId] = useState('');
  const [targetId, setTargetId] = useState('');
  const [diff, setDiff] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    api.get('/api/cities').then((r) => {
      if (r.data.length) {
        api.get(`/api/cities/${r.data[0].id}/versions`).then((v) => {
          const pub = v.data.filter((x) => x.status === 'PUBLISHED');
          setVersions(pub);
          if (pub.length >= 2) { setBaseId(pub[0].id); setTargetId(pub[1].id); }
        });
      }
    });
  }, []);

  useEffect(() => {
    if (!baseId || !targetId) return;
    api.get('/api/versions/compare', { params: { base: baseId, target: targetId } })
      .then((r) => { setDiff(r.data); setError(''); })
      .catch((err) => { setDiff(null); setError(err?.response?.data?.message || 'Compare failed'); });
  }, [baseId, targetId]);

  function versionLabel(id) {
    const v = versions.find((x) => x.id === id);
    return v ? `${v.label} (${v.origin}, ${v.capturedOn})` : `v${id}`;
  }

  return (
    <Box sx={{ maxWidth: 1000, mx: 'auto', mt: 4, px: 2 }}>
      <Typography variant="h5" gutterBottom>Compare plan versions</Typography>
      <Typography sx={{ fontSize: 14, color: 'text.secondary', mb: 2 }}>
        Shows what was added, removed, or moved between two published versions.
      </Typography>

      <Grid container spacing={2} sx={{ mb: 3 }}>
        <Grid size={{ xs: 12, sm: 5 }}>
          <FormControl fullWidth>
            <InputLabel>Before</InputLabel>
            <Select value={baseId} label="Before" onChange={(e) => setBaseId(e.target.value)}>
              {versions.map((v) => (
                <MenuItem key={v.id} value={v.id}>
                  {v.label} — {v.origin}, captured {v.capturedOn}
                </MenuItem>
              ))}
            </Select>
          </FormControl>
        </Grid>
        <Grid size={{ xs: 12, sm: 2 }}>
          <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'center', height: '100%' }}>
            <Typography variant="h5">→</Typography>
          </Box>
        </Grid>
        <Grid size={{ xs: 12, sm: 5 }}>
          <FormControl fullWidth>
            <InputLabel>After</InputLabel>
            <Select value={targetId} label="After" onChange={(e) => setTargetId(e.target.value)}>
              {versions.map((v) => (
                <MenuItem key={v.id} value={v.id}>
                  {v.label} — {v.origin}, captured {v.capturedOn}
                </MenuItem>
              ))}
            </Select>
          </FormControl>
        </Grid>
      </Grid>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      {diff && (
        <Grid container spacing={2}>
          <Grid size={{ xs: 12, md: 4 }}>
            <Card variant="outlined">
              <CardContent>
                <Typography variant="h5" sx={{ mb: 1 }}>
                  Lines added <Chip label={diff.linesAdded.length} size="small" color="success" sx={{ ml: 1 }} />
                </Typography>
                {diff.linesAdded.length === 0
                  ? <Typography sx={{ fontSize: 13, color: 'text.secondary' }}>None</Typography>
                  : (
                    <List dense>
                      {diff.linesAdded.map((l) => (
                        <ListItem key={l.code} disablePadding>
                          <ListItemText
                            primary={`Line ${l.code} — ${l.name}`}
                            secondary={l.lengthKm ? `${l.lengthKm} km` : null}
                          />
                        </ListItem>
                      ))}
                    </List>
                  )}
                <Divider sx={{ my: 1.5 }} />
                <Typography variant="h5" sx={{ mb: 1 }}>
                  Lines removed <Chip label={diff.linesRemoved.length} size="small" color="error" sx={{ ml: 1 }} />
                </Typography>
                {diff.linesRemoved.length === 0
                  ? <Typography sx={{ fontSize: 13, color: 'text.secondary' }}>None</Typography>
                  : (
                    <List dense>
                      {diff.linesRemoved.map((l) => (
                        <ListItem key={l.code} disablePadding>
                          <ListItemText primary={`Line ${l.code} — ${l.name}`} />
                        </ListItem>
                      ))}
                    </List>
                  )}
              </CardContent>
            </Card>
          </Grid>

          <Grid size={{ xs: 12, md: 4 }}>
            <Card variant="outlined">
              <CardContent>
                <Typography variant="h5" sx={{ mb: 1 }}>
                  Stations added <Chip label={diff.stationsAdded.length} size="small" color="success" sx={{ ml: 1 }} />
                </Typography>
                {diff.stationsAdded.length === 0
                  ? <Typography sx={{ fontSize: 13, color: 'text.secondary' }}>None</Typography>
                  : (
                    <List dense>
                      {diff.stationsAdded.map((s) => (
                        <ListItem key={s.normalizedName} disablePadding>
                          <ListItemText
                            primary={s.canonicalName}
                            secondary={s.onLines?.length ? `On lines: ${s.onLines.join(', ')}` : null}
                          />
                        </ListItem>
                      ))}
                    </List>
                  )}
                <Divider sx={{ my: 1.5 }} />
                <Typography variant="h5" sx={{ mb: 1 }}>
                  Stations removed <Chip label={diff.stationsRemoved.length} size="small" color="error" sx={{ ml: 1 }} />
                </Typography>
                {diff.stationsRemoved.length === 0
                  ? <Typography sx={{ fontSize: 13, color: 'text.secondary' }}>None</Typography>
                  : (
                    <List dense>
                      {diff.stationsRemoved.map((s) => (
                        <ListItem key={s.normalizedName} disablePadding>
                          <ListItemText
                            primary={s.canonicalName}
                            secondary={s.onLines?.length ? `Was on lines: ${s.onLines.join(', ')}` : null}
                          />
                        </ListItem>
                      ))}
                    </List>
                  )}
              </CardContent>
            </Card>
          </Grid>

          <Grid size={{ xs: 12, md: 4 }}>
            <Card variant="outlined">
              <CardContent>
                <Typography variant="h5" sx={{ mb: 1 }}>
                  Stations moved <Chip label={diff.stationsMoved.length} size="small" color="warning" sx={{ ml: 1 }} />
                </Typography>
                {diff.stationsMoved.length === 0
                  ? <Typography sx={{ fontSize: 13, color: 'text.secondary' }}>None</Typography>
                  : (
                    <List dense>
                      {diff.stationsMoved.map((m) => (
                        <ListItem key={`${m.lineCode}-${m.stationId}`} disablePadding>
                          <ListItemText
                            primary={m.canonicalName}
                            secondary={`Line ${m.lineCode}: position ${m.baseSequence} → ${m.targetSequence}`}
                          />
                        </ListItem>
                      ))}
                    </List>
                  )}
                <Divider sx={{ my: 1.5 }} />
                <Typography sx={{ fontSize: 12, color: 'text.secondary' }}>
                  "Moved" means the station's position on a line changed. Inserting or removing a station shifts every later position.
                </Typography>
              </CardContent>
            </Card>
          </Grid>
        </Grid>
      )}

      {diff && diff.linesAdded.length === 0 && diff.linesRemoved.length === 0
        && diff.stationsAdded.length === 0 && diff.stationsRemoved.length === 0
        && diff.stationsMoved.length === 0 && (
          <Alert severity="success" sx={{ mt: 2 }}>
            No differences between {versionLabel(baseId)} and {versionLabel(targetId)}.
          </Alert>
        )}
    </Box>
  );
}
