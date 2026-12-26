import { expect, it } from 'vitest';
import { docNgay, hienNgay } from '../ngayGio.js';

it('hiện ngày rồi đọc lại ra đúng ngày đó, mọi ngày trong 8 năm kể cả năm nhuận', () => {
  for (let d = Date.UTC(2023, 0, 1); d < Date.UTC(2031, 0, 1); d += 864e5) {
    const iso = new Date(d).toISOString().slice(0, 10);
    expect(docNgay(hienNgay(iso))).toBe(iso);
  }
});

it('ngày không có thật hoặc sai dạng thì không nhận', () => {
  for (const x of ['31/02/2026', '29/02/2025', '00/01/2026', '01/13/2026', '2026-12-05', '5/12/26', 'mai', '', null, '05/12/2026x']) expect(docNgay(x), x).toBeNull();
  expect(docNgay(' 5/1/2026 ')).toBe('2026-01-05');
});
