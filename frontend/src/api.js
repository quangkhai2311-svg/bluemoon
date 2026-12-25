const TOKEN_KEY = 'bluemoon_jwt';

export function getToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function setToken(token) {
  if (token) localStorage.setItem(TOKEN_KEY, token);
  else localStorage.removeItem(TOKEN_KEY);
}

// Máy chủ tự bỏ một giao dịch sau 15 giây, nên quá mức này là đường truyền treo. Tệp Excel thì phải chờ tải hết.
const CHO_TOI_DA = 30_000;
const CHO_TEP_TOI_DA = 300_000;

/** Rớt mạng thì trình duyệt chỉ báo bằng tiếng Anh, mạng treo thì không báo gì. Yêu cầu bị chính trang hủy (AbortError) thì để nguyên. */
async function goi(path, { signal, tep, ...options }) {
  const ctrl = new AbortController();
  const huy = () => ctrl.abort();
  if (signal?.aborted) huy();
  signal?.addEventListener('abort', huy);
  let quaHan = false;
  const hen = setTimeout(() => { quaHan = true; huy(); }, tep ? CHO_TEP_TOI_DA : CHO_TOI_DA);
  let res;
  try {
    res = await fetch(path, { ...options, signal: ctrl.signal });
    return tep && res.ok ? { res, blob: await res.blob() } : { res, text: await res.text() };
  } catch (e) {
    if (quaHan) throw new Error('Máy chủ trả lời quá lâu. Hãy kiểm tra mạng rồi thử lại.');
    if (e.name === 'AbortError') throw e;
    throw new Error(tep && res?.ok ? 'Mất kết nối khi đang tải tệp. Hãy thử lại.' : 'Không kết nối được máy chủ. Hãy kiểm tra mạng rồi thử lại.');
  } finally {
    clearTimeout(hen);
    signal?.removeEventListener('abort', huy);
  }
}

/** Máy chủ đang khởi động lại thì proxy trả trang HTML, không phải JSON. */
function docJson(text) {
  try {
    return text ? JSON.parse(text) : null;
  } catch {
    return undefined;
  }
}

function loiTu(res, data) {
  const err = new Error(data?.thongBao || (res.status >= 502 && res.status <= 504
    ? 'Máy chủ đang bận hoặc đang khởi động lại. Hãy thử lại sau ít phút.' : `Lỗi máy chủ (${res.status})`));
  err.status = res.status;
  err.loi = data?.loi || {};
  return err;
}

export async function apiFetch(path, options = {}) {
  const token = getToken();
  const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
  if (token) headers.Authorization = `Bearer ${token}`;

  const { res, text } = await goi(path, { ...options, headers });
  const data = docJson(text);

  if (!res.ok) {
    if (res.status === 401 && path !== '/api/auth/login') {
      setToken(null);
      window.dispatchEvent(new Event('bluemoon:unauthorized'));
    }
    throw loiTu(res, data);
  }
  if (data === undefined) throw new Error('Máy chủ trả lời không đọc được. Hãy thử lại.');
  return data;
}

export async function apiDownload(path, fallbackFilename = 'export.xlsx') {
  const token = getToken();
  const headers = token ? { Authorization: `Bearer ${token}` } : {};
  const { res, text, blob } = await goi(path, { headers, tep: true });
  if (!res.ok) {
    if (res.status === 401) {
      setToken(null);
      window.dispatchEvent(new Event('bluemoon:unauthorized'));
    }
    throw loiTu(res, docJson(text));
  }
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
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export function formatTien(so) {
  if (so === null || so === undefined || so === '') return '—';
  return Number(so).toLocaleString('vi-VN') + ' đ';
}

const NOI_LAI_SAU = 5000;

/** Chỉ giữ kết nối khi tab đang hiện: trình duyệt cho tối đa 6 kết nối tới một máy chủ, tab khuất mà giữ thì tab khác treo. */
export function connectLive(onUpdate, onStatus) {
  if (!getToken()) return () => {};
  let es = null;
  let hen = null;
  let ticketCtrl = null;
  let tungNoi = false;
  let daDong = false;

  const dong = () => {
    clearTimeout(hen);
    hen = null;
    ticketCtrl?.abort();
    ticketCtrl = null;
    es?.close();
    es = null;
  };
  const henNoiLai = () => {
    if (daDong || document.hidden) return;
    clearTimeout(hen);
    hen = setTimeout(() => { mo(); onUpdate?.({ nhom: 'TAI_KHOAN' }); }, NOI_LAI_SAU);
  };
  const mo = () => {
    dong();
    if (daDong || document.hidden) return;
    const token = getToken();
    if (!token) return;
    const ctrl = new AbortController();
    ticketCtrl = ctrl;
    fetch('/api/live/ticket', {
      method: 'POST',
      headers: { Authorization: `Bearer ${token}` },
      signal: ctrl.signal,
    })
      .then(async (res) => {
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const data = await res.json();
        if (!data?.ticket) throw new Error('Thiếu vé SSE');
        return data.ticket;
      })
      .then((ticket) => {
        if (ticketCtrl === ctrl) ticketCtrl = null;
        if (ctrl.signal.aborted || daDong || document.hidden) return;
        es = new EventSource(`/api/live?ticket=${encodeURIComponent(ticket)}`);
        const nay = es;
        es.addEventListener('ket-noi', () => {
          onStatus?.(true);
          if (tungNoi) onUpdate?.({ nhom: 'ALL' }); // thay đổi trong lúc mất kết nối không được gửi bù
          tungNoi = true;
        });
        es.addEventListener('cap-nhat', (e) => {
          try {
            onUpdate?.(JSON.parse(e.data));
          } catch {
            onUpdate?.({ nhom: 'ALL' });
          }
        });
        es.onerror = () => {
          if (nay !== es) return;
          onStatus?.(false);
          tungNoi = true;
          // Vé chỉ dùng được một lần, để trình duyệt tự nối lại bằng vé cũ thì chắc chắn bị 401. Hết phiên thì lần tải tài khoản này sẽ báo.
          dong();
          henNoiLai();
        };
      })
      .catch(() => {
        if (ticketCtrl === ctrl) ticketCtrl = null;
        if (ctrl.signal.aborted || daDong || document.hidden) return;
        onStatus?.(false);
        tungNoi = true;
        henNoiLai();
      });
  };
  const doiHien = () => {
    if (document.hidden) {
      dong();
      onStatus?.(false);
    } else if (!es && !ticketCtrl) mo();
  };

  document.addEventListener('visibilitychange', doiHien);
  if (!document.hidden) mo();
  return () => {
    daDong = true;
    document.removeEventListener('visibilitychange', doiHien);
    dong();
  };
}
