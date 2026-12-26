import React from 'react';
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ChiaTrang, useDanhSach, PhanTrang } from '../PhanTrang.jsx';
import HoDetailPage from '../pages/HoDetailPage.jsx';
import { apiFetch } from '../api.js';

vi.mock('../api.js', async (goc) => ({ ...(await goc()), apiFetch: vi.fn() }));

const Bang = ({ ds }) => <ChiaTrang ds={ds}>{(dong) => <ul>{dong.map(x => <li key={x}>{x}</li>)}</ul>}</ChiaTrang>;
const day = (n) => Array.from({ length: n }, (_, i) => `dòng ${i + 1}`);
const hien = () => screen.queryAllByRole('listitem').map(e => e.textContent);
const nut = (t) => screen.queryByRole('button', { name: t });

describe('Chia trang bảng đã tải đủ', () => {
  it.each([0, 1, 19, 20, 21, 40, 41, 57])('đi hết các trang thì thấy đủ %i dòng, mỗi dòng đúng một lần', async (n) => {
    render(<Bang ds={day(n)} />);
    const thay = [...hien()];
    while (nut('Trang sau') && !nut('Trang sau').disabled) {
      expect(hien().length).toBe(20);
      fireEvent.click(nut('Trang sau'));
      thay.push(...hien());
    }
    expect(thay).toEqual(day(n));
    expect(!!nut('Trang trước')).toBe(n > 20);
  });

  it('danh sách ngắn đi khi đang ở trang cuối: không rơi vào trang trắng', async () => {
    const { rerender } = render(<Bang ds={day(41)} />);
    fireEvent.click(nut('Trang sau'));
    fireEvent.click(nut('Trang sau'));
    expect(hien()).toEqual(['dòng 41']);
    rerender(<Bang ds={day(25)} />);
    expect(hien()).toEqual(day(25).slice(20));
    rerender(<Bang ds={day(3)} />);
    expect(hien()).toEqual(day(3));
    expect(nut('Trang trước')).toBeNull();
  });
});

describe('Phân trang từ máy chủ', () => {
  it('mỗi trang hỏi đúng phần của mình, đi hết thì đủ dòng', async () => {
    const tatCa = day(45);
    apiFetch.mockImplementation(async (url) => {
      const q = new URL(url, 'http://x').searchParams;
      const p = Number(q.get('page')), s = Number(q.get('size'));
      return tatCa.slice(p * s, (p + 1) * s);
    });
    const loi = vi.fn();
    const Trang = () => {
      const d = useDanhSach('/api/ho', 0, loi);
      return <><ul>{d.list.map(x => <li key={x}>{x}</li>)}</ul><PhanTrang data={d} /></>;
    };
    render(<Trang />);
    await waitFor(() => expect(hien()).toEqual(tatCa.slice(0, 20)));
    fireEvent.click(nut('Trang sau'));
    await waitFor(() => expect(hien()).toEqual(tatCa.slice(20, 40)));
    fireEvent.click(nut('Trang sau'));
    await waitFor(() => expect(hien()).toEqual(tatCa.slice(40)));
    expect(nut('Trang sau').disabled).toBe(true);
    expect(loi).not.toHaveBeenCalledWith(expect.stringMatching(/./));
  });
});

describe('Form của hộ đông người', () => {
  const nguoi = Array.from({ length: 45 }, (_, i) => ({
    id: i + 1, maNhanKhau: `NK${String(i + 1).padStart(3, '0')}`, hoTen: `Người ${i + 1}`, ngaySinh: '1990-01-01', tenGioiTinh: 'Nam', gioiTinh: 'NAM', phienBan: 0,
  }));
  beforeEach(() => apiFetch.mockImplementation(async (url) => {
    if (/^\/api\/ho\/1$/.test(url)) return { ho: { id: 1, maHo: 'H001', maCanHo: 'A1', chuHoId: 1, ngayLap: '2026-01-01', phienBan: 0 }, dangO: nguoi, lichSu: [] };
    return [];
  }));

  it('mọi form mở phía trên bảng, mỗi lúc một form, dòng đang làm được tô', async () => {
    render(<MemoryRouter initialEntries={['/ho/1']}><Routes><Route path="/ho/:id" element={
      <HoDetailPage coQuyenSua coQuyenTamTruDoc coQuyenTamTruGhi liveTick={0} />} /></Routes></MemoryRouter>);
    const bang = () => screen.getAllByRole('table')[0];
    await waitFor(() => expect(within(bang()).getAllByRole('row')).toHaveLength(21));
    const truocBang = (ten) => {
      const h = screen.getByRole('heading', { name: ten });
      expect(h.compareDocumentPosition(bang()) & Node.DOCUMENT_POSITION_FOLLOWING, ten).toBeTruthy();
      expect(document.querySelectorAll('.khung-nhap')).toHaveLength(1);
    };
    fireEvent.click(screen.getByRole('button', { name: 'Ghi chuyển đến' }));
    truocBang('Người chuyển đến');
    fireEvent.click(screen.getByRole('button', { name: 'Thêm nhân khẩu' }));
    truocBang('Nhân khẩu mới');
    fireEvent.click(nut('Trang sau'));
    fireEvent.click(nut('Trang sau'));
    const cuoi = within(bang()).getByText('NK045').closest('tr');
    fireEvent.click(within(cuoi).getByRole('button', { name: 'Chuyển đi' }));
    truocBang('Ghi chuyển đi: Người 45');
    expect(cuoi.className).toBe('dang-chon');
    fireEvent.click(within(cuoi).getByRole('button', { name: 'Sửa' }));
    truocBang(/NK045|Người 45/);
  });
});
