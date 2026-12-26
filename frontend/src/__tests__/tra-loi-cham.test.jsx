import React from 'react';
import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { Link, MemoryRouter, Route, Routes } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import App from '../App';
import CongNoPage from '../pages/CongNoPage';
import HoDetailPage from '../pages/HoDetailPage';
import NopTienPage from '../pages/NopTienPage';
import { getToken, setToken } from '../api';

const json = (x, status = 200) => new Response(JSON.stringify(x), { status });
const NGUOI = { nguoiDung: { tenDangNhap: 'a', hoTen: 'An', tenVaiTro: 'QT', quyen: ['r', 'w', 'e'].map(c => `perm:*:${c}`) }, tongQuan: { soCanHo: 1, soHo: 1, soNhanKhau: 1 } };
const chu = () => document.body.textContent;
const nghi = (ms = 0) => act(() => new Promise(x => setTimeout(x, ms)));
/** Dãy ngẫu nhiên lặp lại được: hỏng thì chạy lại đúng hạt đó. */
const ngauNhien = (hat) => () => { hat = (hat * 1103515245 + 12345) % 2147483648; return hat / 2147483648; };

/** Mọi yêu cầu khớp mẫu bị giữ lại tới khi test cho trả lời, theo thứ tự tùy ý. */
function giu(mau, conLai) {
  const cho = [];
  vi.stubGlobal('fetch', vi.fn((u, o) => (mau.test(u) && (!o?.method || o.method === 'GET')
    ? new Promise((duoc, hong) => cho.push({ u, duoc: x => duoc(json(x)), hong: () => hong(new TypeError('Failed to fetch')) }))
    : Promise.resolve(json(conLai(String(u)))))));
  return cho;
}

beforeEach(() => {
  setToken('x');
  vi.stubGlobal('EventSource', class { addEventListener() {} close() {} });
});
afterEach(() => { cleanup(); setToken(null); vi.unstubAllGlobals(); });

const thongBao = (u) => { const i = u.match(/ho\/(\d+)/)[1]; return { hoId: +i, maHo: `H${i}`, maCanHo: `A${i}`, chuHo: 'An', thang: 12, nam: 2026, khoanBatBuoc: [], dotTuNguyen: [], noKyTruoc: [], tongConThieu: 0 }; };
const congNo = { thang: 12, nam: 2026, coKy: true, soHo: 3, tongConThieu: 3, soChuaLapDuoc: 0, coTrangSau: false, soHoQuaHan: 0, ds: [1, 2, 3].map(i => ({ id: i, hoId: i, maHo: `H${i}`, maCanHo: `A${i}`, tenKhoanThu: 'P', soPhaiThu: 1, soDaThu: 0, soConThieu: 1 })) };
const phieuThu = (u) => { const i = u.match(/(\d+)$/)[1]; return { maGiaoDich: `GD${i}`, maHo: `H${i}`, maCanHo: `A${i}`, chuHo: 'An', noiDung: 'P', soTien: 1, soTienBangChu: 'một', trangThai: 'HIEU_LUC', soLanIn: 0 }; };
const lichSu = [1, 2, 3].map(i => ({ id: i, maGiaoDich: `GD${i}`, maHo: `H${i}`, soTien: 1, trangThai: 'HIEU_LUC', coTheSuaHuy: true }));

const PHIEU = {
  'thông báo phí': {
    mo: () => { const cho = giu(/thong-bao-phi/, u => (u.startsWith('/api/cong-no') ? congNo : [])); render(<MemoryRouter><CongNoPage liveTick={0} khoanThuTick={0} /></MemoryRouter>); return cho; },
    nut: () => screen.findAllByRole('button', { name: 'Thông báo phí' }), tra: thongBao, dangHien: () => chu().match(/Phiếu thông báo phí kỳ 12\/2026.*?Hộ(H\d)/)?.[1],
  },
  'giấy xác nhận thu tiền': {
    mo: () => { const cho = giu(/xac-nhan/, u => (u.startsWith('/api/nop-tien?') ? lichSu : [])); render(<MemoryRouter><NopTienPage coQuyenGhi coQuyenIn coQuyenDongGop liveTick={0} hoTick={0} dotTick={0} /></MemoryRouter>); return cho; },
    nut: async () => { fireEvent.click(await screen.findByRole('tab', { name: 'Lịch sử nộp' })); return screen.findAllByRole('button', { name: 'Phiếu thu' }); }, tra: phieuThu, dangHien: () => chu().match(/thu tiền GD(\d)/)?.[1].replace(/^/, 'H'),
  },
};

describe('Trả lời về không đúng thứ tự bấm', () => {
  for (const [ten, p] of Object.entries(PHIEU)) {
    it(`${ten}: chọn H1 rồi H2, H1 về sau cùng thì vẫn là H2`, async () => {
      const cho = p.mo();
      const nut = await p.nut();
      fireEvent.click(nut[0]);
      fireEvent.click(nut[1]);
      cho[1].duoc(p.tra(cho[1].u));
      await nghi();
      cho[0].duoc(p.tra(cho[0].u));
      await nghi();
      expect(p.dangHien()).toBe('H2');
    });

    it(`${ten}: bấm ngẫu nhiên, trả lời lộn xộn, có lần rớt mạng: không bao giờ hiện phiếu khác phiếu vừa chọn`, async () => {
      for (let hat = 1; hat <= 12; hat++) {
        const r = ngauNhien(hat);
        const cho = p.mo();
        let chon = null;
        let cuoi = null;
        for (let b = 0; b < 14; b++) {
          if (r() < 0.45 || !cho.length) {
            const i = Math.floor(r() * 3);
            fireEvent.click((await p.nut())[i]);
            chon = `H${i + 1}`;
            cuoi = cho.at(-1);
          } else {
            const [x] = cho.splice(Math.floor(r() * cho.length), 1);
            if (r() < 0.25) { x.hong(); if (x === cuoi) cuoi = 'hỏng'; } else { x.duoc(p.tra(x.u)); if (x === cuoi) cuoi = 'xong'; }
          }
          await nghi();
          expect([undefined, chon], `hạt ${hat}, bước ${b}`).toContain(p.dangHien());
          if (cuoi === 'xong') expect(p.dangHien(), `hạt ${hat}, bước ${b}`).toBe(chon);
        }
        cleanup();
      }
    });
  }

  it('bấm Thông báo phí ngay khoảnh khắc bảng vừa hiện: phiếu vẫn mở', async () => {
    for (let lan = 0; lan < 20; lan++) {
      vi.stubGlobal('fetch', vi.fn(async u => json(/thong-bao-phi/.test(u) ? thongBao(String(u)) : String(u).startsWith('/api/cong-no') ? congNo : [])));
      let daBam = false;
      const canh = new MutationObserver(() => {
        const nut = [...document.querySelectorAll('button')].find(b => b.textContent === 'Thông báo phí');
        if (nut && !daBam) { daBam = true; nut.click(); }
      });
      canh.observe(document.body, { childList: true, subtree: true });
      globalThis.IS_REACT_ACT_ENVIRONMENT = false; // act chạy hết hiệu ứng ngay, che mất khoảng hở như trên trình duyệt thật
      const { createRoot } = await import('react-dom/client');
      const goc = document.body.appendChild(document.createElement('div'));
      const cay = createRoot(goc);
      try {
        cay.render(<MemoryRouter><CongNoPage liveTick={0} khoanThuTick={0} /></MemoryRouter>);
        for (let i = 0; i < 40 && !chu().includes('Phiếu thông báo phí'); i++) await new Promise(x => setTimeout(x, 5));
        expect(daBam).toBe(true);
        expect(chu(), `lần ${lan}`).toContain('Phiếu thông báo phí');
      } finally {
        canh.disconnect(); cay.unmount(); goc.remove(); globalThis.IS_REACT_ACT_ENVIRONMENT = true;
      }
    }
  });

  it('đổi từ hộ này sang hộ khác: không hiện dữ liệu hộ cũ dưới địa chỉ hộ mới', async () => {
    const ho = (i) => ({ ho: { id: i, maHo: `HO-${i}`, maCanHo: 'A' }, dangO: [], lichSu: [] });
    const cho = giu(/^\/api\/ho\/\d+$/, () => []);
    render(<MemoryRouter initialEntries={['/ho/1']}><Link to="/ho/2">sang 2</Link><Routes><Route path="/ho/:id" element={<HoDetailPage liveTick={0} />} /></Routes></MemoryRouter>);
    fireEvent.click(screen.getByText('sang 2'));
    await waitFor(() => expect(cho).toHaveLength(2));
    cho[1].hong();
    await nghi();
    cho[0].duoc(ho(1));
    await nghi();
    expect(chu()).not.toContain('HO-1');
  });
});

describe('Rớt mạng rồi hết phiên hoặc đăng xuất', () => {
  /** Máy chủ giả: bật tắt được mạng, phiên và giữ trả lời. */
  const may = () => {
    const m = { rot: false, het: false };
    vi.stubGlobal('fetch', vi.fn(async (u) => {
      if (m.cham) await m.cham;
      if (m.rot) throw new TypeError('Failed to fetch');
      if (String(u).startsWith('/api/auth/login')) { m.het = false; return json({ token: 'y', nguoiDung: NGUOI.nguoiDung }); }
      if (m.het) return json({ thongBao: 'Bạn cần đăng nhập' }, 401);
      return json(String(u).startsWith('/api/auth/me') ? NGUOI : String(u).startsWith('/api/live/ticket') ? { ticket: 've-1' } : []);
    }));
    return m;
  };
  const mo = () => render(<MemoryRouter><App /></MemoryRouter>);
  const DANG_NHAP = 'Đăng nhập BlueMoon';

  it('mạng có lại nhưng phiên đã hết: bấm Thử lại thì về trang đăng nhập', async () => {
    const m = may(); m.rot = true; mo();
    const nut = await screen.findByText('Thử lại');
    m.rot = false; m.het = true;
    fireEvent.click(nut);
    await screen.findByText(DANG_NHAP);
  });

  it('đã từng rớt mạng rồi đăng xuất: về trang đăng nhập', async () => {
    const m = may(); mo();
    await screen.findByText('Đăng xuất');
    m.rot = true;
    fireEvent.click(screen.getByText('Căn hộ', { selector: 'nav a' }));
    await nghi(10);
    act(() => { window.dispatchEvent(new Event('thu')); });
    fireEvent.click(screen.getByText('Đăng xuất'));
    await screen.findByText(DANG_NHAP);
  });

  it('đăng xuất khi lần tải tài khoản chưa về: trả lời muộn không đăng nhập lại', async () => {
    const m = may();
    let nguon;
    vi.stubGlobal('EventSource', class { constructor() { nguon = this; this.nghe = {}; } addEventListener(t, f) { this.nghe[t] = f; } close() {} });
    mo();
    await screen.findByText('Đăng xuất');
    await waitFor(() => expect(nguon).toBeTruthy());
    let tha;
    m.cham = new Promise(x => { tha = x; });
    nguon.nghe['cap-nhat']({ data: 'hỏng' });
    await nghi(220);
    fireEvent.click(screen.getByText('Đăng xuất'));
    tha();
    await nghi(20);
    expect(screen.queryByText('Đăng xuất')).toBeNull();
    expect(screen.queryByText(DANG_NHAP)).not.toBeNull();
  });

  it('mọi thứ tự rớt mạng, hết phiên, đăng xuất, thử lại: có mạng lại thì luôn vào được một màn hình dùng được', async () => {
    for (let hat = 1; hat <= 15; hat++) {
      const r = ngauNhien(hat * 7);
      setToken('x');
      const m = may();
      let nguon;
      vi.stubGlobal('EventSource', class { constructor() { nguon = this; this.nghe = {}; } addEventListener(t, f) { this.nghe[t] = f; } close() {} });
      m.rot = r() < 0.5;
      mo();
      const vet = [m.rot ? 'rớt' : 'có mạng'];
      for (let b = 0; b < 8; b++) {
        await nghi(5);
        const viec = Math.floor(r() * 5);
        if (viec === 0) { m.rot = !m.rot; vet.push(m.rot ? 'rớt' : 'có mạng'); }
        if (viec === 1) { m.het = true; vet.push('hết phiên'); }
        if (viec === 2 && screen.queryByText('Thử lại')) { fireEvent.click(screen.getByText('Thử lại')); vet.push('thử lại'); }
        if (viec === 3 && nguon) { nguon.nghe['cap-nhat']?.({ data: 'hỏng' }); await nghi(200); vet.push('tải lại'); }
        if (viec === 4 && screen.queryByText('Đăng xuất')) { fireEvent.click(screen.getByText('Đăng xuất')); vet.push('đăng xuất'); }
      }
      m.rot = false;
      if (screen.queryByText('Thử lại')) { fireEvent.click(screen.getByText('Thử lại')); vet.push('thử lại'); }
      await nghi(20);
      const dung = getToken() ? screen.queryByText('Đăng xuất') : screen.queryByText(DANG_NHAP);
      expect(dung, `hạt ${hat}: ${vet.join(' → ')}`).not.toBeNull();
      cleanup();
    }
  }, 60000);
});
