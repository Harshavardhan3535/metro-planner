import { useEffect, useState } from 'react';
import { Box, Typography, Button, TextField, Card, CardContent, Table, TableBody, TableCell, TableRow } from '@mui/material';
import api from '../api/axios';

export default function AdminPage() {
  const [versions, setVersions] = useState([]);
  const [newLabel, setNewLabel] = useState('');

  function load() {
    api.get('/api/cities').then((r) => {
      if (r.data.length) {
        api.get(`/api/cities/${r.data[0].id}/versions`).then((v) => setVersions(v.data));
      }
    });
  }
  useEffect(load, []);

  async function cloneVersion(sourceId) {
    if (!newLabel) return;
    await api.post(`/api/admin/versions/${sourceId}/clone`, null, { params: { newLabel } });
    setNewLabel('');
    load();
  }

  async function publish(id) {
    await api.post(`/api/admin/versions/${id}/publish`);
    load();
  }

  return (
    <Box sx={{ maxWidth: 900, mx: 'auto', mt: 4 }}>
      <Typography variant="h5" gutterBottom>Admin — Versions</Typography>
      <TextField label="New label" value={newLabel} onChange={(e) => setNewLabel(e.target.value)} sx={{ mr: 2 }} />
      <Card variant="outlined" sx={{ mt: 2 }}>
        <CardContent>
          <Table size="small">
            <TableBody>
              {versions.map((v) => (
                <TableRow key={v.id}>
                  <TableCell>{v.id}</TableCell>
                  <TableCell>{v.label}</TableCell>
                  <TableCell>{v.status}</TableCell>
                  <TableCell>{v.origin}</TableCell>
                  <TableCell>
                    {v.status === 'DRAFT'
                      ? <Button onClick={() => publish(v.id)}>Publish</Button>
                      : <Button onClick={() => cloneVersion(v.id)}>Clone as {newLabel || '...'}</Button>}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>
    </Box>
  );
}
