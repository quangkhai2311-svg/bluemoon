const TOKEN_KEY = 'bluemoon_jwt';

export function getToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function setToken(token) {
  if (token) localStorage.setItem(TOKEN_KEY, token);
  else localStorage.removeItem(TOKEN_KEY);
}

export async function apiFetch(path, options = {}) {
  const token = getToken();
  const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
  if (token) headers.Authorization = `Bearer ${token}`;

  const res = await fetch(path, { ...options, headers });
  const text = await res.text();
  const data = text ? JSON.parse(text) : null;

  if (!res.ok) {
    if (res.status === 401 && path !== '/api/auth/login') {
      setToken(null);
      window.dispatchEvent(new Event('bluemoon:unauthorized'));
    }
    const err = new Error(data?.thongBao || `Lỗi máy chủ (${res.status})`);
    err.status = res.status;
    err.loi = data?.loi || {};
    throw err;
  }
  return data;
}

export async function apiDownload(path, fallbackFilename = 'export.xlsx') {
  const token = getToken();
  const headers = token ? { Authorization: `Bearer ${token}` } : {};
  const res = await fetch(path, { headers });
  if (!res.ok) {
    if (res.status === 401) {
      setToken(null);
      window.dispatchEvent(new Event('bluemoon:unauthorized'));
    }
    let msg = `Không thể tải file (${res.status})`;
    try {
      const data = await res.json();
      if (data?.thongBao) msg = data.thongBao;
    } catch { /* ignore */ }
    throw new Error(msg);
  }
  const blob = await res.blob();
  const cd = res.headers.get('Content-Disposition') || '';
  const match = cd.match(/filename="?([^"]+)"?/i);
  const filename = match ? match[1] : fallbackFilename;
  // Sau khi HTTP đã gửi header, lỗi ở lô sau có thể để lại tệp dở dang dù status là 200.
  // XuatExcel tạo ZIP không có comment, nên bản ghi kết thúc luôn dài 22 byte.
  if (filename.toLowerCase().endsWith('.xlsx')) {
    const end = new DataView(await blob.slice(-22).arrayBuffer());
    if (end.byteLength !== 22 || end.getUint32(0, true) !== 0x06054b50) {
      throw new Error('Tệp Excel chưa tải đủ dữ liệu. Vui lòng thử lại.');
    }
  }
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}

export function formatTien(so) {
  if (so === null || so === undefined || so === '') return '—';
  return Number(so).toLocaleString('vi-VN') + ' đ';
}

export function connectLive(onUpdate, onStatus) {
  const token = getToken();
  if (!token) return () => {};
  const es = new EventSource(`/api/live?token=${encodeURIComponent(token)}`);
  es.addEventListener('ket-noi', () => onStatus?.(true));
  es.addEventListener('cap-nhat', (e) => {
    try {
      onUpdate?.(JSON.parse(e.data));
    } catch {
      onUpdate?.({ nhom: 'ALL' });
    }
  });
  es.onerror = () => onStatus?.(false);
  return () => es.close();
}
