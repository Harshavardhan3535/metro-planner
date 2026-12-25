import { useEffect, useState } from 'react';
import { Box, Typography, Select, MenuItem, FormControl, InputLabel, Card, CardContent } from '@mui/material';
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

  return (
    <Box sx={{ maxWidth: 900, mx: 'auto', mt: 4 }}>
      <Typography variant="h5" gutterBottom>Compare plan versions</Typography>
      <Box sx={{ display: 'flex', gap: 2 }}>
        <FormControl fullWidth margin="normal">
          <InputLabel>Base</InputLabel>
          <Select value={baseId} label="Base" onChange={(e) => setBaseId(e.target.value)}>
            {versions.map((v) => <MenuItem key={v.id} value={v.id}>{v.label}</MenuItem>)}
          </Select>
        </FormControl>
        <FormControl fullWidth margin="normal">
          <InputLabel>Target</InputLabel>
          <Select value={targetId} label="Target" onChange={(e) => setTargetId(e.target.value)}>
            {versions.map((v) => <MenuItem key={v.id} value={v.id}>{v.label}</MenuItem>)}
          </Select>
        </FormControl>
      </Box>
      {error && <Typography color="error">{error}</Typography>}
      {diff && (
        <Card variant="outlined" sx={{ mt: 2 }}>
          <CardContent>
            <Typography variant="h5">Lines added ({diff.linesAdded.length})</Typography>
            <ul>
              {diff.linesAdded.map((l) => (
                <li key={l.code}>Line {l.code} — {l.name}</li>
              ))}
            </ul>
            <Typography variant="h5">Lines removed ({diff.linesRemoved.length})</Typography>
            <ul>
              {diff.linesRemoved.map((l) => (
                <li key={l.code}>Line {l.code} — {l.name}</li>
              ))}
            </ul>
            <Typography variant="h5">Stations added ({diff.stationsAdded.length})</Typography>
            <ul>
              {diff.stationsAdded.map((s) => (
                <li key={s.normalizedName}>{s.canonicalName} (on lines: {s.onLines?.join(', ')})</li>
              ))}
            </ul>
            <Typography variant="h5">Stations removed ({diff.stationsRemoved.length})</Typography>
            <ul>
              {diff.stationsRemoved.map((s) => (
                <li key={s.normalizedName}>{s.canonicalName}</li>
              ))}
            </ul>
            <Typography variant="h5">Stations moved ({diff.stationsMoved.length})</Typography>
            <ul>
              {diff.stationsMoved.map((m) => (
                <li key={`${m.lineCode}-${m.stationId}-${m.targetSequence}`}>
                  Line {m.lineCode}: {m.canonicalName} ({m.baseSequence} → {m.targetSequence})
                </li>
              ))}
            </ul>
          </CardContent>
        </Card>
      )}
    </Box>
  );
}
