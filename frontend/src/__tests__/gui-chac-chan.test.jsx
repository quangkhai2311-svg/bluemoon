import React from 'react';
import { act, cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import NopTienPage from '../pages/NopTienPage';
import { apiDownload, apiFetch, setToken } from '../api';

const nghi = (ms = 0) => act(() => new Promise(x => setTimeout(x, ms)));
const json = (x, status = 200) => new Response(JSON.stringify(x), { status });
const ngauNhien = (hat) => () => { hat = (hat * 1103515245 + 12345) % 2147483648; return hat / 2147483648; };
const rot = () => { throw new TypeError('Failed to fetch'); };

/** Máy chủ giả giữ sổ thật: mỗi mã phiên chỉ ghi một lần, không thu quá số còn thiếu. hong: null | 'di' (mất lượt gửi) | 've' (đã ghi nhưng mất trả lời) | '500' | '409'. */
function mayChu() {
  const m = { hong: null, so: new Map(), thieu: { 1: 1000, 2: 1000 }, lanGui: 0 };
  vi.stubGlobal('fetch', vi.fn(async (u, o = {}) => {
    u = String(u);
    if (o.method === 'POST') {
      m.lanGui++;
      const b = JSON.parse(o.body);
      if (m.hong === 'di') rot();
      if (m.hong === '409') return json({ thongBao: 'Đang có người khác sửa' }, 409);
      if (m.hong === '500') return json({ thongBao: 'Lỗi' }, 500);
      const ghiTrung = m.so.has(b.maPhien);
      if (!ghiTrung) {
        if (b.khoanPhaiThuId) {
          if (Number(b.soTien) > m.thieu[b.hoId]) return json({ thongBao: 'Vượt số còn thiếu' }, 400);
          m.thieu[b.hoId] -= Number(b.soTien);
        }
        m.so.set(b.maPhien, b);
      }
      if (m.hong === 've') rot();
      const phieu = { ...m.so.get(b.maPhien), id: 7, soTien: Number(m.so.get(b.maPhien).soTien) };
      return json({ ghiTrung, [b.khoanPhaiThuId ? 'lanNop' : 'dongGop']: phieu });
    }
    if (m.hong && m.hong !== '409' && m.hong !== '500') rot();
    const ho = u.match(/^\/api\/nop-tien\/ho\/(\d)/)?.[1];
    if (ho) return json({ phaiThu: [{ id: Number(ho) * 10, hoId: Number(ho), tenKhoanThu: 'Phí', thang: 12, nam: 2026, soPhaiThu: 1000, soDaThu: 1000 - m.thieu[ho], soConThieu: m.thieu[ho], coTheNop: m.thieu[ho] > 0, trangThai: 'DA_LAP', nguoiDaiDien: `Chủ ${ho}` }] });
    if (u.startsWith('/api/ho?')) return json([1, 2].map(i => ({ id: i, maHo: `H${i}`, maCanHo: `A${i}`, nguoiDaiDien: `Chủ ${i}` })));
    if (u.startsWith('/api/dong-gop/dot-dang-mo')) return json([{ id: 5, tenKhoanThu: 'Quỹ', tenDot: 'Tết', ngayKetThuc: '2026-12-31' }]);
    return json([]);
  }));
  return m;
}
const mo = (nguoi = 'an') => render(<NopTienPage nguoiDung={nguoi} coQuyenGhi coQuyenDongGop liveTick={0} hoTick={0} dotTick={0} />);
const chonHo = async (i) => { await nghi(2); fireEvent.change(screen.getAllByRole('combobox').find(s => [...s.options].some(o => o.text.startsWith('H1'))), { target: { value: String(i) } }); await nghi(2); };
const nut = (ten) => screen.queryByRole('button', { name: ten });
async function nop(ho, tien) {
  await chonHo(ho);
  fireEvent.click(nut('Ghi nộp'));
  fireEvent.change(screen.getByRole('heading', { name: /^Ghi nộp / }).closest('form').querySelector('input'), { target: { value: String(tien) } });
  fireEvent.click(nut('Lưu lần nộp'));
  await nghi(2);
}

beforeEach(() => { localStorage.clear(); setToken('x'); vi.stubGlobal('confirm', () => true); });
afterEach(() => { cleanup(); localStorage.clear(); vi.unstubAllGlobals(); vi.useRealTimers(); });

describe('Mất mạng khi ghi tiền', () => {
  it('đã ghi nhưng mất trả lời, tải lại trang rồi gửi lại: chỉ có một phiếu', async () => {
    const m = mayChu(); mo();
    await chonHo(1);
    m.hong = 've';
    fireEvent.click(nut('Ghi nộp'));
    fireEvent.change(screen.getByRole('heading', { name: /^Ghi nộp / }).closest('form').querySelector('input'), { target: { value: '300' } });
    fireEvent.click(nut('Lưu lần nộp'));
    await nghi(5);
    m.hong = null;
    cleanup(); mo();
    fireEvent.click(await screen.findByRole('button', { name: 'Gửi lại' }));
    await screen.findByText(/đã được ghi nhận trước đó/);
    expect(m.so.size).toBe(1);
    expect(m.thieu[1]).toBe(700);
    expect(nut('Gửi lại')).toBeNull();
  });

  it('còn lần chưa rõ thì không ghi lần khác; người khác đăng nhập không thấy lần đó', async () => {
    const m = mayChu(); mo();
    await chonHo(1); m.hong = 'di';
    fireEvent.click(nut('Ghi nộp')); fireEvent.click(nut('Lưu lần nộp')); await nghi(5);
    m.hong = null;
    const truoc = m.lanGui;
    await nop(2, 100);
    expect(m.lanGui).toBe(truoc);
    expect(document.body.textContent).toContain('Còn lần lưu chưa rõ kết quả');
    cleanup(); mo('binh'); await nghi(5);
    expect(nut('Gửi lại')).toBeNull();
  });

  it('thao tác, hỏng mạng và tải lại trang ngẫu nhiên: sổ luôn khớp đúng những lần người dùng muốn nộp', async () => {
    for (let hat = 1; hat <= 25; hat++) {
      const r = ngauNhien(hat * 13);
      localStorage.clear();
      const m = mayChu(); mo();
      const muon = [];
      const vet = [];
      for (let b = 0; b < 10; b++) {
        await nghi(1);
        const kieu = r();
        if (nut('Gửi lại')) {
          if (kieu < 0.35) { cleanup(); mo(); vet.push('F5'); continue; }
          m.hong = r() < 0.5 ? null : ['di', 've', '500'][Math.floor(r() * 3)];
          vet.push(`gửi lại/${m.hong}`);
          fireEvent.click(nut('Gửi lại')); await nghi(2);
        } else {
          const ho = 1 + Math.floor(r() * 2);
          const tien = 10 + Math.floor(r() * 90);
          m.hong = null;
          await chonHo(ho);
          if (!nut('Ghi nộp')) continue;
          fireEvent.click(nut('Ghi nộp'));
          fireEvent.change(screen.getByRole('heading', { name: /^Ghi nộp / }).closest('form').querySelector('input'), { target: { value: String(tien) } });
          m.hong = kieu < 0.4 ? null : ['di', 've', '500', '409'][Math.floor(r() * 4)];
          vet.push(`nộp ${ho}:${tien}/${m.hong}`);
          fireEvent.click(nut('Lưu lần nộp')); await nghi(2);
          if (m.hong !== '409') muon.push(`${ho}:${tien}`);
        }
        m.hong = null;
      }
      await nghi(1);
      if (nut('Gửi lại')) { fireEvent.click(nut('Gửi lại')); await nghi(3); }
      expect([...m.so.values()].map(x => `${x.hoId}:${x.soTien}`), `hạt ${hat}: ${vet.join(' → ')}`).toEqual(muon);
      expect(nut('Gửi lại')).toBeNull();
      expect(Object.keys(localStorage).filter(k => k.startsWith('bluemoon_cho'))).toEqual([]);
      cleanup();
    }
  }, 60000);

  it('chỉ có quyền đóng góp: vẫn gửi lại được và không ghi trùng', async () => {
    const m = mayChu();
    const trang = () => render(<NopTienPage nguoiDung="an" coQuyenDongGop liveTick={0} hoTick={0} dotTick={0} />);
    trang(); await nghi(3);
    fireEvent.click(await screen.findByRole('tab', { name: 'Đóng góp tự nguyện' }));
    const chon = (chu, v) => fireEvent.change(screen.getAllByRole('combobox').filter(s => [...s.options].some(o => o.text.startsWith(chu))).at(-1), { target: { value: v } });
    chon('Quỹ', '5'); chon('H1', '1');
    fireEvent.change(screen.getByPlaceholderText('VD: 200.000'), { target: { value: '200' } });
    m.hong = 've';
    fireEvent.click(nut('Lưu đóng góp')); await nghi(3);
    m.hong = null; cleanup(); trang();
    fireEvent.click(await screen.findByRole('button', { name: 'Gửi lại' })); await nghi(3);
    expect(m.so.size).toBe(1);
    expect(nut('Gửi lại')).toBeNull();
  });

  it('dữ liệu ghi nhớ bị hỏng không làm trắng trang', async () => {
    for (const x of ['{', 'null', '5', '[null,{}]', '{"a":1}', '[{"path":"/x"}]']) {
      localStorage.setItem('bluemoon_cho_ket_qua:an', x);
      mayChu(); mo(); await nghi(2);
      expect(nut('Gửi lại')).toBeNull();
      cleanup();
    }
  });
});

describe('Mạng treo', () => {
  const treo = (o) => new Promise((_, hong) => {
    const huy = () => hong(new DOMException('x', 'AbortError'));
    if (o.signal.aborted) huy();
    o.signal.addEventListener('abort', huy);
  });

  it('quá lâu không trả lời thì báo lỗi; tệp Excel được chờ lâu hơn', async () => {
    vi.useFakeTimers();
    vi.stubGlobal('fetch', (u, o) => treo(o));
    const kq = {};
    apiFetch('/api/x').catch(e => { kq.goi = e.message; });
    apiDownload('/api/x').catch(e => { kq.tep = e.message; });
    await vi.advanceTimersByTimeAsync(29_000);
    expect(kq).toEqual({});
    await vi.advanceTimersByTimeAsync(2_000);
    expect(kq).toEqual({ goi: expect.stringContaining('quá lâu') });
    await vi.advanceTimersByTimeAsync(300_000);
    expect(kq.tep).toContain('quá lâu');
  });

  it('trả lời về giữa chừng rồi treo cũng báo lỗi, trang tự hủy thì không báo', async () => {
    vi.useFakeTimers();
    vi.stubGlobal('fetch', async (u, o) => ({ ok: true, status: 200, text: () => treo(o) }));
    let loi;
    apiFetch('/api/x').catch(e => { loi = e; });
    await vi.advanceTimersByTimeAsync(31_000);
    expect(loi.message).toContain('quá lâu');
    const ctrl = new AbortController();
    apiFetch('/api/x', { signal: ctrl.signal }).catch(e => { loi = e; });
    ctrl.abort();
    await vi.advanceTimersByTimeAsync(1);
    expect(loi.name).toBe('AbortError');
    expect(vi.getTimerCount()).toBe(0);
  });
});
