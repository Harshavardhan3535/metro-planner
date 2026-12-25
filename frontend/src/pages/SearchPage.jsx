import { useEffect, useState } from 'react';
import {
  Box, Card, CardContent, Typography, TextField, Autocomplete, Button,
  Select, MenuItem, FormControl, InputLabel
} from '@mui/material';
import { useNavigate } from 'react-router-dom';
import api from '../api/axios';

export default function SearchPage() {
  const [cities, setCities] = useState([]);
  const [cityId, setCityId] = useState('');
  const [versions, setVersions] = useState([]);
  const [versionId, setVersionId] = useState('');
  const [fromStation, setFromStation] = useState(null);
  const [toStation, setToStation] = useState(null);
  const [fromOptions, setFromOptions] = useState([]);
  const [toOptions, setToOptions] = useState([]);
  const [mode, setMode] = useState('FEWEST_STOPS');
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();

  useEffect(() => {
    api.get('/api/cities').then((res) => {
      setCities(res.data);
      if (res.data.length && !cityId) setCityId(res.data[0].id);
    });
  }, []);

  useEffect(() => {
    if (!cityId) return;
    api.get(`/api/cities/${cityId}/versions`).then((res) => {
      const published = res.data.filter((v) => v.status === 'PUBLISHED');
      setVersions(published);
      if (published.length && !versionId) setVersionId(published[0].id);
    });
  }, [cityId]);

  function searchStations(q, setOptions) {
    if (!versionId) return;
    setLoading(true);
    api.get(`/api/versions/${versionId}/stations`, { params: { q, page: 0, size: 20 } })
      .then((res) => setOptions(res.data.content || []))
      .finally(() => setLoading(false));
  }

  function handleSubmit(e) {
    e.preventDefault();
    if (!versionId || !fromStation || !toStation) return;
    navigate(`/result?versionId=${versionId}&from=${fromStation.id}&to=${toStation.id}&mode=${mode}`);
  }

  return (
    <Box sx={{ maxWidth: 800, mx: 'auto', mt: 4 }}>
      <Card variant="outlined">
        <CardContent>
          <Typography variant="h5" gutterBottom>Find a route</Typography>
          <form onSubmit={handleSubmit}>
            <FormControl fullWidth margin="normal">
              <InputLabel>City</InputLabel>
              <Select value={cityId} label="City" onChange={(e) => setCityId(e.target.value)}>
                {cities.map((c) => <MenuItem key={c.id} value={c.id}>{c.name}</MenuItem>)}
              </Select>
            </FormControl>

            <FormControl fullWidth margin="normal">
              <InputLabel>Plan version</InputLabel>
              <Select value={versionId} label="Plan version" onChange={(e) => setVersionId(e.target.value)}>
                {versions.map((v) => <MenuItem key={v.id} value={v.id}>{v.label} ({v.origin})</MenuItem>)}
              </Select>
            </FormControl>

            <Autocomplete
              sx={{ mt: 2 }}
              options={fromOptions}
              getOptionLabel={(o) => o.canonicalName}
              value={fromStation}
              onChange={(_, val) => setFromStation(val)}
              onInputChange={(_, val) => searchStations(val, setFromOptions)}
              loading={loading}
              renderInput={(params) => <TextField {...params} label="From station" />}
            />

            <Autocomplete
              sx={{ mt: 2 }}
              options={toOptions}
              getOptionLabel={(o) => o.canonicalName}
              value={toStation}
              onChange={(_, val) => setToStation(val)}
              onInputChange={(_, val) => searchStations(val, setToOptions)}
              loading={loading}
              renderInput={(params) => <TextField {...params} label="To station" />}
            />

            <FormControl fullWidth margin="normal">
              <InputLabel>Mode</InputLabel>
              <Select value={mode} label="Mode" onChange={(e) => setMode(e.target.value)}>
                <MenuItem value="FEWEST_STOPS">Fewest stops</MenuItem>
                <MenuItem value="FEWEST_TRANSFERS">Fewest transfers</MenuItem>
              </Select>
            </FormControl>

            <Button type="submit" variant="contained" fullWidth sx={{ mt: 2 }}>Find route</Button>
          </form>
        </CardContent>
      </Card>
    </Box>
  );
}
