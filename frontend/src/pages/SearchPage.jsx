import { useEffect, useState } from 'react';
import {
  Box, Card, CardContent, Typography, TextField, Autocomplete, Button,
  Select, MenuItem, FormControl, InputLabel, Stack, Chip, Divider
} from '@mui/material';
import SwapVertIcon from '@mui/icons-material/SwapVert';
import { useNavigate } from 'react-router-dom';
import api from '../api/axios';
import { useAuth } from '../context/AuthContext';

export default function SearchPage() {
  const { isAdmin } = useAuth();
  const [cities, setCities] = useState([]);
  const [cityId, setCityId] = useState('');
  const [versions, setVersions] = useState([]);
  const [versionId, setVersionId] = useState('');
  const [fromStation, setFromStation] = useState(null);
  const [toStation, setToStation] = useState(null);
  const [fromOptions, setFromOptions] = useState([]);
  const [toOptions, setToOptions] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const navigate = useNavigate();

  useEffect(() => {
    api.get('/api/cities').then((res) => {
      setCities(res.data);
      if (res.data.length) setCityId(res.data[0].id);
    });
  }, []);

  useEffect(() => {
    if (!cityId) return;
    api.get(`/api/cities/${cityId}/versions`).then((res) => {
      const published = res.data.filter((v) => v.status === 'PUBLISHED');
      setVersions(published);
      if (published.length) setVersionId(published[0].id);
    });
  }, [cityId]);

  useEffect(() => {
    if (!versionId) return;
    // Preload full station list once version is chosen
    setLoading(true);
    api.get(`/api/versions/${versionId}/stations`, { params: { page: 0, size: 100 } })
      .then((res) => {
        setFromOptions(res.data.content || []);
        setToOptions(res.data.content || []);
      })
      .finally(() => setLoading(false));
  }, [versionId]);

  function searchStations(q, setOptions) {
    if (!versionId) return;
    setLoading(true);
    api.get(`/api/versions/${versionId}/stations`, { params: { q, page: 0, size: 50 } })
      .then((res) => setOptions(res.data.content || []))
      .finally(() => setLoading(false));
  }

  function swap() {
    const tmp = fromStation; setFromStation(toStation); setToStation(tmp);
  }

  function handleSubmit(e) {
    e.preventDefault();
    setError('');
    if (!versionId || !fromStation || !toStation) {
      setError('Please pick both From and To stations.');
      return;
    }
    if (fromStation.id === toStation.id) {
      setError('From and To stations must be different.');
      return;
    }
    // Navigate with both modes; ResultPage fetches both
    navigate(`/result?versionId=${versionId}&from=${fromStation.id}&to=${toStation.id}`);
  }

  const currentVersion = versions.find((v) => v.id === versionId);

  return (
    <Box>
      {/* Hero */}
      <Box sx={{ textAlign: 'center', py: 6, bgcolor: 'background.paper',
                 borderBottom: 1, borderColor: 'divider', mb: 4 }}>
        <Typography variant="h4" sx={{ fontWeight: 700, mb: 1 }}>
          Plan your Visakhapatnam metro journey
        </Typography>
        <Typography sx={{ color: 'text.secondary', fontSize: 14 }}>
          Explore the planned metro network, compare plan versions, and find routes.
        </Typography>
        <Chip label="Planned network — not yet operational" size="small" sx={{ mt: 2 }} />
      </Box>

      <Box sx={{ maxWidth: 700, mx: 'auto', px: 2 }}>
        <Card variant="outlined">
          <CardContent>
            <Typography variant="h5" gutterBottom>Find a route</Typography>

            <FormControl fullWidth margin="normal">
              <InputLabel>City</InputLabel>
              <Select value={cityId} label="City" onChange={(e) => setCityId(e.target.value)}>
                {cities.map((c) => <MenuItem key={c.id} value={c.id}>{c.name}</MenuItem>)}
              </Select>
            </FormControl>

            {isAdmin && (
              <FormControl fullWidth margin="normal">
                <InputLabel>Plan version (admin)</InputLabel>
                <Select value={versionId} label="Plan version (admin)" onChange={(e) => setVersionId(e.target.value)}>
                  {versions.map((v) => (
                    <MenuItem key={v.id} value={v.id}>
                      {v.label} — {v.origin}, captured {v.capturedOn}
                    </MenuItem>
                  ))}
                </Select>
              </FormControl>
            )}

            {!isAdmin && currentVersion && (
              <Typography sx={{ fontSize: 13, color: 'text.secondary', mb: 1 }}>
                Using plan: <strong>{currentVersion.label}</strong> — {currentVersion.origin}, captured {currentVersion.capturedOn}
              </Typography>
            )}

            <Stack direction="row" spacing={1} sx={{ mt: 2, alignItems: 'center' }}>
              <Autocomplete
                fullWidth
                options={fromOptions}
                getOptionLabel={(o) => o.canonicalName}
                value={fromStation}
                onChange={(_, val) => setFromStation(val)}
                onInputChange={(_, val) => searchStations(val, setFromOptions)}
                loading={loading}
                renderInput={(params) => <TextField {...params} label="From station" />}
              />
              <Button onClick={swap} sx={{ minWidth: 'auto', p: 1 }} title="Swap From and To">
                <SwapVertIcon />
              </Button>
              <Autocomplete
                fullWidth
                options={toOptions}
                getOptionLabel={(o) => o.canonicalName}
                value={toStation}
                onChange={(_, val) => setToStation(val)}
                onInputChange={(_, val) => searchStations(val, setToOptions)}
                loading={loading}
                renderInput={(params) => <TextField {...params} label="To station" />}
              />
            </Stack>

            {error && <Typography color="error" sx={{ mt: 1, fontSize: 13 }}>{error}</Typography>}

            <Button type="submit" variant="contained" fullWidth sx={{ mt: 3, py: 1.2 }}
                    onClick={handleSubmit}>
              Find routes
            </Button>

            <Divider sx={{ my: 2 }} />
            <Typography sx={{ fontSize: 12, color: 'text.secondary' }}>
              You'll see two options: the route with the fewest stops, and the route with the fewest transfers.
            </Typography>
          </CardContent>
        </Card>
      </Box>
    </Box>
  );
}
