/** "2026-12-20T15:00:24.608792" → "15:00 20/12/2026". Máy chủ gửi giờ Việt Nam, nên chỉ sắp lại chữ chứ không đổi múi giờ. */
export function hienThoiDiem(s) {
  const m = /^(\d{4})-(\d{2})-(\d{2})(?:T(\d{2}:\d{2}))?/.exec(s || '');
  if (!m) return s || '—';
  return `${m[4] ? `${m[4]} ` : ''}${m[3]}/${m[2]}/${m[1]}`;
}

/** Ngày không kèm giờ: "2026-12-20" → "20/12/2026". */
export const hienNgay = hienThoiDiem;

/** "5/12/2026" → "2026-12-05"; không phải ngày có thật thì null. */
export const docNgay = (chu) => {
  const [, ngay, thang, nam] = (chu || '').trim().match(/^(\d{1,2})\/(\d{1,2})\/(\d{4})$/) || [];
  if (!ngay) return null;
  const iso = `${nam}-${thang.padStart(2, '0')}-${ngay.padStart(2, '0')}`;
  const d = new Date(`${iso}T00:00:00Z`);
  return !Number.isNaN(d.getTime()) && d.toISOString().slice(0, 10) === iso ? iso : null;
};
