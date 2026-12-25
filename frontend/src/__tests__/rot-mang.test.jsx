import React from 'react';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import App from '../App';
import { apiDownload, apiFetch, getToken, setToken } from '../api';

const NGUOI = { nguoiDung: { tenDangNhap: 'admin', hoTen: 'Quản trị', tenVaiTro: 'Quản trị viên', quyen: ['r', 'w', 'e'].map(c => `perm:*:${c}`) }, tongQuan: { soCanHo: 1, soHo: 1, soNhanKhau: 1 } };
/** Đúng dạng dữ liệu của từng địa chỉ; còn lại là danh sách rỗng. */
const mau = (u) => (/^\/api\/auth\/me/.test(u) ? NGUOI : /^\/api\/live\/ticket/.test(u) ? { ticket: 've-1' } : /^\/api\/thong-ke\?/.test(u) ? { batBuoc: [], tuNguyen: [], theoNguoiThu: [] } : /^\/api\/cong-no/.test(u) ? { ds: [] } : []);
const json = (x, status = 200) => new Response(JSON.stringify(x), { status });
/** Mọi kiểu hỏng do đường truyền: rớt mạng, proxy trả trang HTML, trả lời bị cắt ngang. */
const HONG = {
  'rớt mạng': async () => { throw new TypeError('Failed to fetch'); },
  'proxy trả HTML 502': async () => new Response('<html><h1>502 Bad Gateway</h1></html>', { status: 502 }),
  'HTML kèm mã 200': async () => new Response('<html></html>'),
  'cắt ngang': async () => new Response('{"ds":[1,'),
};
const TIENG_MAY = /Failed to fetch|Unexpected|JSON|token|undefined|TypeError|\[object/i;

let nguon;
beforeEach(() => {
  setToken('x');
  nguon = [];
  vi.stubGlobal('EventSource', class { constructor() { this.nghe = {}; nguon.push(this); } addEventListener(ten, f) { this.nghe[ten] = f; } close() {} });
});
afterEach(() => { cleanup(); setToken(null); vi.unstubAllGlobals(); });

describe('Đường truyền chập chờn', () => {
  for (const [ten, hong] of Object.entries(HONG)) {
    it(`${ten}: lời báo bằng tiếng Việt, không lộ chữ của máy`, async () => {
      vi.stubGlobal('fetch', hong);
      const loi = await apiFetch('/api/ho').then(() => null, e => e);
      expect(loi).toBeInstanceOf(Error);
      expect(loi.message).not.toMatch(TIENG_MAY);
      if (ten !== 'HTML kèm mã 200' && ten !== 'cắt ngang') {
        await expect(apiDownload('/api/x')).rejects.toThrow(expect.objectContaining({ message: expect.not.stringMatching(TIENG_MAY) }));
      }
      expect(getToken()).toBe('x');
    });

    it(`${ten}: đang làm việc thì không bị đẩy ra trang đăng nhập, ở trang nào cũng vậy`, async () => {
      let rot = false;
      vi.stubGlobal('fetch', vi.fn(async (u) => (rot ? hong() : json(mau(String(u))))));
      for (const trang of ['/', '/can-ho', '/ho', '/tra-cuu', '/nop-tien', '/cong-no', '/thong-ke', '/tai-khoan', '/nhat-ky', '/khoan-thu', '/ca-nhan']) {
        rot = false;
        render(<MemoryRouter initialEntries={[trang]}><App /></MemoryRouter>);
        await screen.findByText('Đăng xuất');
        await waitFor(() => expect(nguon.length).toBeGreaterThan(0));
        rot = true;
        fetch.mockClear();
        nguon.at(-1).nghe['cap-nhat']({ data: 'hỏng' }); // báo thay đổi: mọi thứ tải lại đúng lúc mạng rớt
        await waitFor(() => expect(fetch.mock.calls.some(([u]) => String(u).startsWith('/api/auth/me'))).toBe(true));
        await new Promise(x => setTimeout(x, 30));
        expect(screen.queryByText('Đăng xuất'), trang).not.toBeNull();
        expect(document.body.textContent, trang).not.toMatch(TIENG_MAY);
        cleanup();
      }
    });
  }

  it('mở trang đúng lúc rớt mạng thì được thử lại, không bắt đăng nhập lại', async () => {
    let rot = true;
    vi.stubGlobal('fetch', async (u) => (rot ? HONG['rớt mạng']() : json(mau(String(u)))));
    render(<MemoryRouter><App /></MemoryRouter>);
    fireEvent.click(await screen.findByText('Thử lại').then(n => { rot = false; return n; }));
    await screen.findByText('Đăng xuất');
  });

  it('hết phiên thật (401) thì vẫn về trang đăng nhập', async () => {
    vi.stubGlobal('fetch', async () => json({ thongBao: 'Bạn cần đăng nhập' }, 401));
    render(<MemoryRouter><App /></MemoryRouter>);
    await screen.findByText('Đăng nhập BlueMoon');
    expect(getToken()).toBeNull();
  });
});
