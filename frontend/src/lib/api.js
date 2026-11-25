const API_BASE = '/api/v1';

export function getStoredToken() {
  return localStorage.getItem('sana_token');
}

export function setStoredToken(token) {
  if (token) {
    localStorage.setItem('sana_token', token);
  } else {
    localStorage.removeItem('sana_token');
  }
}

export async function apiFetch(path, options = {}) {
  const token = getStoredToken();
  const headers = {
    ...(options.body && !(options.body instanceof FormData) ? { 'Content-Type': 'application/json' } : {}),
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...(options.headers || {}),
  };

  const res = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers,
    body: options.body && typeof options.body === 'object' && !(options.body instanceof FormData)
      ? JSON.stringify(options.body)
      : options.body,
  });

  if (res.status === 204) return null;

  const contentType = res.headers.get('content-type') || '';
  const data = contentType.includes('application/json') ? await res.json() : await res.text();

  if (!res.ok) {
    const err = new Error(data?.message || `HTTP ${res.status}`);
    err.status = res.status;
    err.code = data?.code;
    err.details = data?.details;
    err.payload = data;
    throw err;
  }
  return data;
}

export function getPdfDownloadUrl(prescriptionId) {
  const token = getStoredToken();
  return `${API_BASE}/prescriptions/${prescriptionId}/pdf${token ? `?token=${encodeURIComponent(token)}` : ''}`;
}
