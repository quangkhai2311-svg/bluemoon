/** "2026-12-20T15:00:24.608792" → "15:00 20/12/2026". Máy chủ gửi giờ Việt Nam, nên chỉ sắp lại chữ chứ không đổi múi giờ. */
export function hienThoiDiem(s) {
  const m = /^(\d{4})-(\d{2})-(\d{2})(?:T(\d{2}:\d{2}))?/.exec(s || '');
  if (!m) return s || '—';
  return `${m[4] ? `${m[4]} ` : ''}${m[3]}/${m[2]}/${m[1]}`;
}
