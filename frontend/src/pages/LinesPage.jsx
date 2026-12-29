import { useEffect, useState } from 'react';
import { Box, Typography, Select, MenuItem, FormControl, InputLabel, Card, CardContent, List, ListItem } from '@mui/material';
import api from '../api/axios';

export default function LinesPage() {
  const [versions, setVersions] = useState([]);
  const [versionId, setVersionId] = useState('');
  const [lines, setLines] = useState([]);
  const [lineId, setLineId] = useState('');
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
    setLineId('');
    setStops([]);
    api.get(`/api/versions/${versionId}/lines`).then((r) => {
      setLines(r.data);
      if (r.data.length) setLineId(r.data[0].id);
    });
  }, [versionId]);

  useEffect(() => {
    if (!versionId || !lineId) return;
    if (!lines.some((l) => l.id === lineId)) return;
    api.get(`/api/versions/${versionId}/lines/${lineId}/stations`)
      .then((r) => setStops(r.data))
      .catch(() => setStops([]));
  }, [versionId, lineId, lines]);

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
        <Select value={lineId} label="Line" onChange={(e) => setLineId(e.target.value)}>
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
