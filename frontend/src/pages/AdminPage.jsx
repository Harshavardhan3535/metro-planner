import { useEffect, useState } from 'react';
import {
  Box, Typography, Drawer, List, ListItemButton, ListItemText, ListItemIcon,
  Card, CardContent, Grid, Button, TextField, Table, TableBody, TableCell,
  TableContainer, TableHead, TableRow, Chip, Dialog, DialogTitle,
  DialogContent, DialogActions, Snackbar, Alert, Select, MenuItem,
  FormControl, InputLabel, List as MuiList
} from '@mui/material';
import DashboardIcon from '@mui/icons-material/Dashboard';
import TimelineIcon from '@mui/icons-material/Timeline';
import PlaceIcon from '@mui/icons-material/Place';
import AltRouteIcon from '@mui/icons-material/AltRoute';
import HistoryIcon from '@mui/icons-material/History';
import api from '../api/axios';

const DRAWER_WIDTH = 220;

export default function AdminPage() {
  const [tab, setTab] = useState('overview');
  const [versions, setVersions] = useState([]);
  const [cityId, setCityId] = useState(null);
  const [selectedVersion, setSelectedVersion] = useState(null);
  const [toast, setToast] = useState({ open: false, msg: '', severity: 'success' });

  function notify(msg, severity = 'success') {
    setToast({ open: true, msg, severity });
  }

  function loadVersions() {
    api.get('/api/cities').then((r) => {
      if (r.data.length) {
        const cid = r.data[0].id;
        setCityId(cid);
        api.get(`/api/cities/${cid}/versions`).then((v) => {
          setVersions(v.data);
          if (!selectedVersion && v.data.length) {
            setSelectedVersion(v.data.find((x) => x.status === 'PUBLISHED') || v.data[0]);
          }
        });
      }
    });
  }

  useEffect(loadVersions, []);

  const tabs = [
    { key: 'overview', label: 'Overview', icon: <DashboardIcon /> },
    { key: 'versions', label: 'Versions', icon: <TimelineIcon /> },
    { key: 'stations', label: 'Stations', icon: <PlaceIcon /> },
    { key: 'lines', label: 'Lines', icon: <AltRouteIcon /> },
    { key: 'audit', label: 'Audit', icon: <HistoryIcon /> },
  ];

  return (
    <Box sx={{ display: 'flex' }}>
      <Drawer variant="permanent"
              sx={{ width: DRAWER_WIDTH, flexShrink: 0,
                    '& .MuiDrawer-paper': { width: DRAWER_WIDTH, boxSizing: 'border-box', mt: 8 } }}>
        <List>
          {tabs.map((t) => (
            <ListItemButton key={t.key} selected={tab === t.key} onClick={() => setTab(t.key)}>
              <ListItemIcon>{t.icon}</ListItemIcon>
              <ListItemText primary={t.label} />
            </ListItemButton>
          ))}
        </List>
      </Drawer>

      <Box sx={{ flexGrow: 1, p: 3 }}>
        {tab === 'overview' && <Overview versions={versions} onRefresh={loadVersions} />}
        {tab === 'versions' && (
          <VersionsTab versions={versions} onRefresh={loadVersions} notify={notify}
                       cityId={cityId} setSelectedVersion={setSelectedVersion} />
        )}
        {tab === 'stations' && (
          <StationsTab versions={versions} selectedVersion={selectedVersion}
                       setSelectedVersion={setSelectedVersion} notify={notify} />
        )}
        {tab === 'lines' && (
          <LinesTab versions={versions} selectedVersion={selectedVersion}
                    setSelectedVersion={setSelectedVersion} notify={notify} />
        )}
        {tab === 'audit' && (
          <AuditTab versions={versions} selectedVersion={selectedVersion}
                    setSelectedVersion={setSelectedVersion} />
        )}
      </Box>

      <Snackbar open={toast.open} autoHideDuration={3000}
                onClose={() => setToast({ ...toast, open: false })}
                anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }}>
        <Alert severity={toast.severity}>{toast.msg}</Alert>
      </Snackbar>
    </Box>
  );
}

function Overview({ versions, onRefresh }) {
  const published = versions.filter((v) => v.status === 'PUBLISHED').length;
  const drafts = versions.filter((v) => v.status === 'DRAFT').length;
  const lastPublished = versions
    .filter((v) => v.status === 'PUBLISHED')
    .map((v) => v.capturedOn)
    .sort()
    .reverse()[0] || '—';

  return (
    <Box>
      <Typography variant="h5" gutterBottom>Overview</Typography>
      <Grid container spacing={2} sx={{ mb: 3 }}>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <Card variant="outlined">
            <CardContent>
              <Typography sx={{ fontSize: 12, color: 'text.secondary' }}>Total versions</Typography>
              <Typography variant="h4">{versions.length}</Typography>
            </CardContent>
          </Card>
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <Card variant="outlined">
            <CardContent>
              <Typography sx={{ fontSize: 12, color: 'text.secondary' }}>Published</Typography>
              <Typography variant="h4" color="success.main">{published}</Typography>
            </CardContent>
          </Card>
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <Card variant="outlined">
            <CardContent>
              <Typography sx={{ fontSize: 12, color: 'text.secondary' }}>Drafts</Typography>
              <Typography variant="h4" color="warning.main">{drafts}</Typography>
            </CardContent>
          </Card>
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <Card variant="outlined">
            <CardContent>
              <Typography sx={{ fontSize: 12, color: 'text.secondary' }}>Last published date</Typography>
              <Typography variant="h4" sx={{ fontSize: 20 }}>{lastPublished}</Typography>
            </CardContent>
          </Card>
        </Grid>
      </Grid>
      <Button onClick={onRefresh} variant="outlined">Refresh</Button>
    </Box>
  );
}

function VersionsTab({ versions, onRefresh, notify, cityId, setSelectedVersion }) {
  const [newLabel, setNewLabel] = useState('');
  const [sourceId, setSourceId] = useState('');

  const published = versions.filter((v) => v.status === 'PUBLISHED');
  const sources = published.length ? published : versions;

  async function cloneVersion() {
    if (!newLabel || !sourceId) {
      notify('Select source and enter new label', 'warning');
      return;
    }
    try {
      await api.post(`/api/admin/versions/${sourceId}/clone`, null, { params: { newLabel } });
      notify(`Cloned version as "${newLabel}"`);
      setNewLabel('');
      onRefresh();
    } catch (err) {
      notify(err?.response?.data?.message || 'Clone failed', 'error');
    }
  }

  async function publishVersion(id) {
    try {
      await api.post(`/api/admin/versions/${id}/publish`);
      notify('Published');
      onRefresh();
    } catch (err) {
      notify(err?.response?.data?.message || 'Publish failed', 'error');
    }
  }

  return (
    <Box>
      <Typography variant="h5" gutterBottom>Versions</Typography>

      <Card variant="outlined" sx={{ mb: 3 }}>
        <CardContent>
          <Typography variant="h5" sx={{ fontSize: 16, mb: 2 }}>Clone a version</Typography>
          <Box sx={{ display: 'flex', gap: 2, flexWrap: 'wrap' }}>
            <FormControl sx={{ minWidth: 220 }}>
              <InputLabel>Source</InputLabel>
              <Select value={sourceId} label="Source" onChange={(e) => setSourceId(e.target.value)}>
                {sources.map((v) => (
                  <MenuItem key={v.id} value={v.id}>{v.label} — {v.status}</MenuItem>
                ))}
              </Select>
            </FormControl>
            <TextField label="New label" value={newLabel}
                       onChange={(e) => setNewLabel(e.target.value)} />
            <Button variant="contained" onClick={cloneVersion}>Clone as draft</Button>
          </Box>
        </CardContent>
      </Card>

      <TableContainer component={Card} variant="outlined">
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>ID</TableCell>
              <TableCell>Label</TableCell>
              <TableCell>Status</TableCell>
              <TableCell>Origin</TableCell>
              <TableCell>Captured</TableCell>
              <TableCell>Actions</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {versions.map((v) => (
              <TableRow key={v.id}>
                <TableCell>{v.id}</TableCell>
                <TableCell>{v.label}</TableCell>
                <TableCell>
                  <Chip size="small" label={v.status}
                        color={v.status === 'PUBLISHED' ? 'success' : 'warning'} />
                </TableCell>
                <TableCell>{v.origin}</TableCell>
                <TableCell>{v.capturedOn}</TableCell>
                <TableCell>
                  {v.status === 'DRAFT' && (
                    <Button size="small" onClick={() => publishVersion(v.id)}>Publish</Button>
                  )}
                  <Button size="small" onClick={() => setSelectedVersion(v)}>Select</Button>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </TableContainer>
    </Box>
  );
}

function StationsTab({ versions, selectedVersion, setSelectedVersion, notify }) {
  const [stations, setStations] = useState([]);
  const [newName, setNewName] = useState('');
  const [editing, setEditing] = useState(null);
  const [editName, setEditName] = useState('');

  function load() {
    if (!selectedVersion) return;
    if (selectedVersion.status !== 'DRAFT') {
      setStations([]);
      return;
    }
    api.get(`/api/versions/${selectedVersion.id}/stations`, { params: { page: 0, size: 100 } })
      .then((r) => setStations(r.data.content || []))
      .catch(() => setStations([]));
  }

  useEffect(load, [selectedVersion]);

  async function addStation() {
    if (!newName) return;
    try {
      await api.post(`/api/admin/versions/${selectedVersion.id}/stations`, { canonicalName: newName });
      notify(`Added "${newName}"`);
      setNewName('');
      load();
    } catch (err) {
      notify(err?.response?.data?.message || 'Add failed', 'error');
    }
  }

  async function renameStation(s) {
    if (!editName) return;
    try {
      await api.put(`/api/admin/versions/${selectedVersion.id}/stations/${s.id}`, { canonicalName: editName });
      notify(`Renamed to "${editName}"`);
      setEditing(null);
      setEditName('');
      load();
    } catch (err) {
      notify(err?.response?.data?.message || 'Rename failed', 'error');
    }
  }

  async function deleteStation(s) {
    try {
      await api.delete(`/api/admin/versions/${selectedVersion.id}/stations/${s.id}`);
      notify(`Deleted "${s.canonicalName}"`);
      load();
    } catch (err) {
      notify(err?.response?.data?.message || 'Delete failed', 'error');
    }
  }

  return (
    <Box>
      <Typography variant="h5" gutterBottom>Stations</Typography>

      <FormControl sx={{ minWidth: 300, mb: 2 }}>
        <InputLabel>Version</InputLabel>
        <Select value={selectedVersion?.id || ''} label="Version"
                onChange={(e) => setSelectedVersion(versions.find((v) => v.id === e.target.value))}>
          {versions.map((v) => (
            <MenuItem key={v.id} value={v.id}>{v.label} — {v.status}</MenuItem>
          ))}
        </Select>
      </FormControl>

      {selectedVersion?.status === 'PUBLISHED' && (
        <Alert severity="info" sx={{ mb: 2 }}>
          Selected version is PUBLISHED (immutable). Station edits are blocked; clone to a draft to edit.
        </Alert>
      )}

      {selectedVersion?.status === 'DRAFT' && (
        <Card variant="outlined" sx={{ mb: 2 }}>
          <CardContent>
            <Typography variant="h5" sx={{ fontSize: 16, mb: 1 }}>Add station</Typography>
            <Box sx={{ display: 'flex', gap: 2 }}>
              <TextField label="Station name" value={newName}
                         onChange={(e) => setNewName(e.target.value)} fullWidth />
              <Button variant="contained" onClick={addStation}>Add</Button>
            </Box>
          </CardContent>
        </Card>
      )}

      <TableContainer component={Card} variant="outlined">
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>ID</TableCell>
              <TableCell>Name</TableCell>
              <TableCell>Normalized</TableCell>
              <TableCell>Actions</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {stations.map((s) => (
              <TableRow key={s.id}>
                <TableCell>{s.id}</TableCell>
                <TableCell>
                  {editing === s.id
                    ? <TextField size="small" value={editName} onChange={(e) => setEditName(e.target.value)} />
                    : s.canonicalName}
                </TableCell>
                <TableCell>{s.normalizedName}</TableCell>
                <TableCell>
                  {editing === s.id ? (
                    <>
                      <Button size="small" onClick={() => renameStation(s)}>Save</Button>
                      <Button size="small" onClick={() => setEditing(null)}>Cancel</Button>
                    </>
                  ) : (
                    <>
                      <Button size="small" onClick={() => { setEditing(s.id); setEditName(s.canonicalName); }}>Rename</Button>
                      <Button size="small" color="error" onClick={() => deleteStation(s)}>Delete</Button>
                    </>
                  )}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </TableContainer>
    </Box>
  );
}

function LinesTab({ versions, selectedVersion, setSelectedVersion, notify }) {
  const [lines, setLines] = useState([]);
  const [stops, setStops] = useState([]);
  const [currentLine, setCurrentLine] = useState(null);
  const [newCode, setNewCode] = useState('');
  const [newName, setNewName] = useState('');
  const [newLen, setNewLen] = useState('');
  const [availableStations, setAvailableStations] = useState([]);
  const [selectedStationIds, setSelectedStationIds] = useState([]);

  function loadLines() {
    if (!selectedVersion) return;
    api.get(`/api/versions/${selectedVersion.id}/lines`)
      .then((r) => setLines(r.data))
      .catch(() => setLines([]));
  }

  function loadStops(line) {
    if (!line || !selectedVersion) return;
    setCurrentLine(line);
    api.get(`/api/versions/${selectedVersion.id}/lines/${line.id}/stations`)
      .then((r) => {
        setStops(r.data);
        setSelectedStationIds(r.data.map((s) => s.stationId));
      })
      .catch(() => setStops([]));
  }

  function loadStations() {
    if (!selectedVersion) return;
    api.get(`/api/versions/${selectedVersion.id}/stations`, { params: { page: 0, size: 100 } })
      .then((r) => setAvailableStations(r.data.content || []))
      .catch(() => setAvailableStations([]));
  }

  useEffect(() => {
    loadLines();
    setCurrentLine(null);
    setStops([]);
    loadStations();
  }, [selectedVersion]);

  async function createLine() {
    if (!newCode || !newName) return;
    try {
      await api.post(`/api/admin/versions/${selectedVersion.id}/lines`, {
        code: newCode, name: newName, lengthKm: newLen ? parseFloat(newLen) : null,
      });
      notify(`Created line ${newCode}`);
      setNewCode(''); setNewName(''); setNewLen('');
      loadLines();
    } catch (err) {
      notify(err?.response?.data?.message || 'Create failed', 'error');
    }
  }

  async function deleteLine(l) {
    try {
      await api.delete(`/api/admin/versions/${selectedVersion.id}/lines/${l.id}`);
      notify(`Deleted line ${l.code}`);
      loadLines();
      setCurrentLine(null);
    } catch (err) {
      notify(err?.response?.data?.message || 'Delete failed', 'error');
    }
  }

  async function saveReorder() {
    if (!currentLine) return;
    try {
      await api.put(`/api/admin/versions/${selectedVersion.id}/lines/${currentLine.id}/stations`,
                    { stationIds: selectedStationIds });
      notify('Stations reordered');
      loadStops(currentLine);
    } catch (err) {
      notify(err?.response?.data?.message || 'Reorder failed', 'error');
    }
  }

  function addToSelection(stationId) {
    if (!selectedStationIds.includes(stationId)) {
      setSelectedStationIds([...selectedStationIds, stationId]);
    }
  }

  function removeFromSelection(stationId) {
    setSelectedStationIds(selectedStationIds.filter((id) => id !== stationId));
  }

  function moveUp(index) {
    if (index === 0) return;
    const copy = [...selectedStationIds];
    [copy[index - 1], copy[index]] = [copy[index], copy[index - 1]];
    setSelectedStationIds(copy);
  }

  function moveDown(index) {
    if (index === selectedStationIds.length - 1) return;
    const copy = [...selectedStationIds];
    [copy[index + 1], copy[index]] = [copy[index], copy[index + 1]];
    setSelectedStationIds(copy);
  }

  if (!selectedVersion) return <Typography>Select a version first.</Typography>;

  const isDraft = selectedVersion.status === 'DRAFT';

  return (
    <Box>
      <Typography variant="h5" gutterBottom>Lines</Typography>

      <FormControl sx={{ minWidth: 300, mb: 2 }}>
        <InputLabel>Version</InputLabel>
        <Select value={selectedVersion.id} label="Version"
                onChange={(e) => setSelectedVersion(versions.find((v) => v.id === e.target.value))}>
          {versions.map((v) => (
            <MenuItem key={v.id} value={v.id}>{v.label} — {v.status}</MenuItem>
          ))}
        </Select>
      </FormControl>

      {!isDraft && (
        <Alert severity="info" sx={{ mb: 2 }}>
          This version is PUBLISHED (immutable). Clone it to a draft to edit lines.
        </Alert>
      )}

      {isDraft && (
        <Card variant="outlined" sx={{ mb: 2 }}>
          <CardContent>
            <Typography variant="h5" sx={{ fontSize: 16, mb: 1 }}>New line</Typography>
            <Box sx={{ display: 'flex', gap: 2, flexWrap: 'wrap' }}>
              <TextField label="Code" value={newCode} onChange={(e) => setNewCode(e.target.value)} sx={{ width: 120 }} />
              <TextField label="Name" value={newName} onChange={(e) => setNewName(e.target.value)} fullWidth sx={{ maxWidth: 300 }} />
              <TextField label="Length km" value={newLen} onChange={(e) => setNewLen(e.target.value)} sx={{ width: 130 }} />
              <Button variant="contained" onClick={createLine}>Add line</Button>
            </Box>
          </CardContent>
        </Card>
      )}

      <Grid container spacing={2}>
        <Grid size={{ xs: 12, md: 5 }}>
          <Card variant="outlined">
            <CardContent>
              <Typography variant="h5" sx={{ fontSize: 16, mb: 1 }}>Lines in this version</Typography>
              <MuiList>
                {lines.map((l) => (
                  <ListItemButton key={l.id} selected={currentLine?.id === l.id}
                                  onClick={() => loadStops(l)}>
                    <ListItemText
                      primary={`${l.code} — ${l.name}`}
                      secondary={l.lengthKm ? `${l.lengthKm} km` : null}
                    />
                    {isDraft && (
                      <Button size="small" color="error"
                              onClick={(e) => { e.stopPropagation(); deleteLine(l); }}>
                        Delete
                      </Button>
                    )}
                  </ListItemButton>
                ))}
              </MuiList>
            </CardContent>
          </Card>
        </Grid>

        <Grid size={{ xs: 12, md: 7 }}>
          {currentLine && (
            <Card variant="outlined">
              <CardContent>
                <Typography variant="h5" sx={{ fontSize: 16, mb: 1 }}>
                  {currentLine.code} — stations ({selectedStationIds.length})
                </Typography>
                <MuiList>
                  {selectedStationIds.map((sid, idx) => {
                    const station = availableStations.find((x) => x.id === sid)
                      || stops.find((x) => x.stationId === sid);
                    const name = station?.canonicalName || station?.stationName || `#${sid}`;
                    return (
                      <ListItemButton key={sid}>
                        <ListItemText primary={`${idx + 1}. ${name}`} />
                        {isDraft && (
                          <>
                            <Button size="small" onClick={() => moveUp(idx)}>↑</Button>
                            <Button size="small" onClick={() => moveDown(idx)}>↓</Button>
                            <Button size="small" color="error" onClick={() => removeFromSelection(sid)}>×</Button>
                          </>
                        )}
                      </ListItemButton>
                    );
                  })}
                </MuiList>

                {isDraft && (
                  <>
                    <FormControl fullWidth sx={{ mt: 2 }}>
                      <InputLabel>Add station</InputLabel>
                      <Select value="" label="Add station"
                              onChange={(e) => addToSelection(e.target.value)}>
                        {availableStations
                          .filter((s) => !selectedStationIds.includes(s.id))
                          .map((s) => (
                            <MenuItem key={s.id} value={s.id}>{s.canonicalName}</MenuItem>
                          ))}
                      </Select>
                    </FormControl>
                    <Button sx={{ mt: 2 }} variant="contained" onClick={saveReorder}
                            disabled={selectedStationIds.length < 2}>
                      Save order
                    </Button>
                  </>
                )}
              </CardContent>
            </Card>
          )}
        </Grid>
      </Grid>
    </Box>
  );
}

function AuditTab({ versions, selectedVersion, setSelectedVersion }) {
  const [audit, setAudit] = useState({ content: [], page: {} });
  const [page, setPage] = useState(0);

  useEffect(() => {
    api.get('/api/admin/audit', { params: { versionId: selectedVersion?.id, page, size: 10 } })
      .then((r) => setAudit(r.data))
      .catch(() => setAudit({ content: [], page: {} }));
  }, [selectedVersion, page]);

  return (
    <Box>
      <Typography variant="h5" gutterBottom>Audit log</Typography>

      <FormControl sx={{ minWidth: 300, mb: 2 }}>
        <InputLabel>Version filter</InputLabel>
        <Select value={selectedVersion?.id || ''} label="Version filter"
                onChange={(e) => { setSelectedVersion(versions.find((v) => v.id === e.target.value)); setPage(0); }}>
          <MenuItem value="">All versions</MenuItem>
          {versions.map((v) => (
            <MenuItem key={v.id} value={v.id}>{v.label}</MenuItem>
          ))}
        </Select>
      </FormControl>

      <TableContainer component={Card} variant="outlined">
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>When</TableCell>
              <TableCell>User</TableCell>
              <TableCell>Action</TableCell>
              <TableCell>Entity</TableCell>
              <TableCell>Version</TableCell>
              <TableCell>Details</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {audit.content?.map((a) => (
              <TableRow key={a.id}>
                <TableCell sx={{ fontSize: 12 }}>{a.createdAt?.slice(0, 19).replace('T', ' ')}</TableCell>
                <TableCell>{a.userEmail || '—'}</TableCell>
                <TableCell>{a.action}</TableCell>
                <TableCell>{a.entityType}#{a.entityId}</TableCell>
                <TableCell>{a.versionId || '—'}</TableCell>
                <TableCell sx={{ fontSize: 12 }}>{a.details}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </TableContainer>

      <Box sx={{ mt: 2, display: 'flex', gap: 1 }}>
        <Button disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</Button>
        <Typography sx={{ alignSelf: 'center' }}>Page {page + 1} / {audit.page?.totalPages || 1}</Typography>
        <Button disabled={page >= (audit.page?.totalPages || 1) - 1} onClick={() => setPage(page + 1)}>Next</Button>
      </Box>
    </Box>
  );
}
