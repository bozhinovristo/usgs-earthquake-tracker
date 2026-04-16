import { useEffect, useRef, useState } from "react";
import L from "leaflet";

const API_BASE = "/api/v1/earthquakes";
const DEFAULT_VIEW = [20, 0];
const DEFAULT_ZOOM = 2;
const SINGLE_POINT_ZOOM = 5;
const FIT_BOUNDS_MAX_ZOOM = 6;

function toIsoUtc(localValue) {
  if (!localValue) return null;
  return new Date(localValue).toISOString();
}

function formatInstant(iso) {
  if (!iso) return "N/A";
  const date = new Date(iso);
  return Number.isNaN(date.getTime()) ? iso : date.toISOString();
}

function EarthquakeMap({ earthquakes }) {
  const mapElementRef = useRef(null);
  const mapRef = useRef(null);
  const layerRef = useRef(null);

  useEffect(() => {
    if (mapRef.current || !mapElementRef.current) return;

    mapRef.current = L.map(mapElementRef.current).setView(DEFAULT_VIEW, DEFAULT_ZOOM);
    L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
      maxZoom: 18,
      attribution: "&copy; OpenStreetMap contributors"
    }).addTo(mapRef.current);

    layerRef.current = L.layerGroup().addTo(mapRef.current);
  }, []);

  useEffect(() => {
    if (!mapRef.current || !layerRef.current) return;

    layerRef.current.clearLayers();
    const points = [];

    for (const eq of earthquakes) {
      const lat = Number(eq.latitude);
      const lng = Number(eq.longitude);
      if (Number.isNaN(lat) || Number.isNaN(lng)) continue;

      const popup = `
        <strong>${eq.title ?? "Earthquake"}</strong><br>
        Magnitude: ${eq.magnitude ?? "N/A"}<br>
        Place: ${eq.place ?? "N/A"}<br>
        Time: ${formatInstant(eq.time)}
      `;

      L.marker([lat, lng]).bindPopup(popup).addTo(layerRef.current);
      points.push([lat, lng]);
    }

    if (points.length > 1) {
      mapRef.current.fitBounds(points, { padding: [30, 30], maxZoom: FIT_BOUNDS_MAX_ZOOM });
    } else if (points.length === 1) {
      mapRef.current.setView(points[0], SINGLE_POINT_ZOOM);
    } else {
      mapRef.current.setView(DEFAULT_VIEW, DEFAULT_ZOOM);
    }
  }, [earthquakes]);

  return <div ref={mapElementRef} className="map-container" />;
}

export default function App() {
  const [earthquakes, setEarthquakes] = useState([]);
  const [afterValue, setAfterValue] = useState("");
  const [status, setStatus] = useState(null);
  const [busy, setBusy] = useState(false);

  const loadEarthquakes = async (afterIso = null) => {
    const url = afterIso ? `${API_BASE}?after=${encodeURIComponent(afterIso)}` : API_BASE;
    const response = await fetch(url);
    if (!response.ok) throw new Error(`Load failed (${response.status})`);
    const data = await response.json();
    setEarthquakes(data);
    setStatus({ type: "success", message: `Loaded ${data.length} earthquake record(s).` });
  };

  useEffect(() => {
    loadEarthquakes().catch((error) => {
      setStatus({ type: "danger", message: error.message });
    });
  }, []);

  const onRefresh = async () => {
    try {
      setBusy(true);
      setStatus({ type: "warning", message: "Refreshing from USGS..." });
      const response = await fetch(`${API_BASE}/refresh`, { method: "POST" });
      if (!response.ok) throw new Error(`Refresh failed (${response.status})`);
      const data = await response.json();
      setEarthquakes(data);
      setStatus({ type: "success", message: `Refresh completed. Stored ${data.length} record(s).` });
    } catch (error) {
      setStatus({ type: "danger", message: error.message });
    } finally {
      setBusy(false);
    }
  };

  const onReload = async () => {
    try {
      setBusy(true);
      await loadEarthquakes(toIsoUtc(afterValue));
    } catch (error) {
      setStatus({ type: "danger", message: error.message });
    } finally {
      setBusy(false);
    }
  };

  const onApplyFilter = async (event) => {
    event.preventDefault();
    await onReload();
  };

  const onClearFilter = async () => {
    try {
      setBusy(true);
      setAfterValue("");
      await loadEarthquakes();
    } catch (error) {
      setStatus({ type: "danger", message: error.message });
    } finally {
      setBusy(false);
    }
  };

  const onDelete = async (id) => {
    try {
      setBusy(true);
      const response = await fetch(`${API_BASE}/${id}`, { method: "DELETE" });
      if (!response.ok) throw new Error(`Delete failed (${response.status})`);
      await loadEarthquakes(toIsoUtc(afterValue));
      setStatus({ type: "success", message: `Deleted earthquake ${id}.` });
    } catch (error) {
      setStatus({ type: "danger", message: error.message });
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="container py-4">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <h1 className="h3 mb-0">Earthquake Dashboard</h1>
        <div className="d-flex gap-2">
          <button id="refreshBtn" className="btn btn-primary" onClick={onRefresh} disabled={busy}>
            Refresh from USGS
          </button>
          <button id="reloadBtn" className="btn btn-outline-secondary" onClick={onReload} disabled={busy}>
            Reload Stored Data
          </button>
        </div>
      </div>

      <div className="card shadow-sm mb-3">
        <div className="card-body">
          <form onSubmit={onApplyFilter}>
            {/* Move the label above the row */}
            <label htmlFor="afterInput" className="form-label">
              Filter after time (UTC)
            </label>

            <div className="row g-2">
              <div className="col-sm-8 col-md-6">
                <input
                  id="afterInput"
                  className="form-control"
                  type="datetime-local"
                  value={afterValue}
                  onChange={(event) => setAfterValue(event.target.value)}
                />
              </div>
              <div className="col-sm-4 col-md-3 d-grid">
                <button type="submit" className="btn btn-success" disabled={busy}>
                  Apply Filter
                </button>
              </div>
              <div className="col-sm-4 col-md-3 d-grid">
                <button type="button" className="btn btn-outline-dark" onClick={onClearFilter} disabled={busy}>
                  Clear Filter
                </button>
              </div>
            </div>

            {/* Move the help text below the row */}
            <div className="form-text mt-1">
              Leave empty to load all stored earthquakes.
            </div>
          </form>
        </div>
      </div>

      {status && (
        <div className={`alert alert-${status.type}`} role="alert">
          {status.message}
        </div>
      )}

      <div className="row g-3">
        <div className="col-lg-7">
          <div className="card shadow-sm h-100">
            <div className="card-header">Stored Earthquakes</div>
            <div className="table-responsive dashboard-table">
              <table className="table table-striped table-hover align-middle mb-0">
                <thead className="table-light">
                  <tr>
                    <th>ID</th>
                    <th>Magnitude</th>
                    <th>Place</th>
                    <th>Time (UTC)</th>
                    <th>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {earthquakes.length === 0 ? (
                    <tr>
                      <td colSpan={5} className="text-center py-4">
                        No earthquakes found.
                      </td>
                    </tr>
                  ) : (
                    earthquakes.map((eq) => (
                      <tr key={eq.id}>
                        <td>{eq.id ?? "-"}</td>
                        <td>{eq.magnitude ?? "-"}</td>
                        <td>{eq.place ?? "-"}</td>
                        <td>{formatInstant(eq.time)}</td>
                        <td>
                          <button
                            className="btn btn-sm btn-outline-danger"
                            onClick={() => onDelete(eq.id)}
                            disabled={busy}
                          >
                            Delete
                          </button>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>

        <div className="col-lg-5">
          <div className="card shadow-sm h-100">
            <div className="card-header">Locations Map</div>
            <EarthquakeMap earthquakes={earthquakes} />
          </div>
        </div>
      </div>
    </div>
  );
}
