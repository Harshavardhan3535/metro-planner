import { useEffect, useState } from 'react';
import { Box, Typography, Select, MenuItem, FormControl, InputLabel, Card, CardContent, List, ListItem } from '@mui/material';
import api from '../api/axios';

export default function LinesPage() {
  const [versions, setVersions] = useState([]);
  const [versionId, setVersionId] = useState('');
  const [lines, setLines] = useState([]);
  const [selection, setSelection] = useState({ versionId: '', lineId: '' });
  const [stops, setStops] = useState([]);

  useEffect(() => {
    api.get('/api/cities').then((r) => {
      if (r.data.length) {
        api.get(`/api/cities/${r.data[0].id}/versions`).then((v) => {
          const pub = v.data.filter((x) => x.status === 'PUBLISHED');
          setVersions(pub);
          if (pub.length) setVersionId(pub[0].id);
        });
      }
    });
  }, []);

  useEffect(() => {
    if (!versionId) return;
    setSelection({ versionId, lineId: '' });
    setStops([]);
    api.get(`/api/versions/${versionId}/lines`).then((r) => {
      setLines(r.data);
      if (r.data.length) setSelection({ versionId, lineId: r.data[0].id });
    });
  }, [versionId]);

  useEffect(() => {
    if (!selection.versionId || !selection.lineId) return;
    if (selection.versionId !== versionId) return;          // critical: only if version matches
    if (!lines.some((l) => l.id === selection.lineId)) return;
    api.get(`/api/versions/${selection.versionId}/lines/${selection.lineId}/stations`)
      .then((r) => setStops(r.data))
      .catch(() => setStops([]));
  }, [selection, lines, versionId]);

  return (
    <Box sx={{ maxWidth: 800, mx: 'auto', mt: 4 }}>
      <Typography variant="h5" gutterBottom>Lines & Stations</Typography>
      <FormControl fullWidth margin="normal">
        <InputLabel>Version</InputLabel>
        <Select value={versionId} label="Version" onChange={(e) => setVersionId(e.target.value)}>
          {versions.map((v) => <MenuItem key={v.id} value={v.id}>{v.label}</MenuItem>)}
        </Select>
      </FormControl>
      <FormControl fullWidth margin="normal">
        <InputLabel>Line</InputLabel>
        <Select
          value={selection.versionId === versionId ? selection.lineId : ''}
          label="Line"
          onChange={(e) => setSelection({ versionId, lineId: e.target.value })}
        >
          {lines.map((l) => <MenuItem key={l.id} value={l.id}>{l.code} — {l.name}</MenuItem>)}
        </Select>
      </FormControl>
      <Card variant="outlined" sx={{ mt: 2 }}>
        <CardContent>
          <List>
            {stops.map((s) => (
              <ListItem key={s.id}>{s.sequenceNo}. {s.stationName}</ListItem>
            ))}
          </List>
        </CardContent>
      </Card>
    </Box>
  );
}
