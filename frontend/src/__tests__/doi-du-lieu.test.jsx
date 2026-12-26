import React from 'react';
import { act, fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import { apiFetch, apiDownload } from '../api.js';
import TraCuuPage from '../pages/TraCuuPage.jsx';
import ThongKePage from '../pages/ThongKePage.jsx';
import NopTienPage from '../pages/NopTienPage.jsx';
import KhoanThuPage from '../pages/KhoanThuPage.jsx';

vi.mock('../api.js', async (goc) => ({ ...await goc(), apiFetch: vi.fn(), apiDownload: vi.fn() }));
beforeEach(() => vi.resetAllMocks());
afterEach(() => vi.restoreAllMocks());

it('US-007 AC2 – xóa lọc thất bại thì không xuất toàn bộ thay cho H001', async () => {
  const nguoi = { id: 1, maHo: 'H001', hoId: 1, maNhanKhau: 'NK1', hoTen: 'Cư Dân' };
  apiFetch.mockResolvedValueOnce([]).mockResolvedValueOnce([nguoi]).mockRejectedValueOnce(Error('Lỗi tải lại'));
  render(<MemoryRouter><TraCuuPage coQuyenXuat liveTick={0} /></MemoryRouter>);
  await screen.findByText(/Không tìm thấy nhân khẩu/);
  fireEvent.change(screen.getByPlaceholderText('VD: H001'), { target: { value: 'H001' } });
  fireEvent.click(screen.getByText('Lọc danh sách'));
  await screen.findByText('NK1');
  fireEvent.click(screen.getByText('Xóa lọc'));
  await screen.findByText('Lỗi tải lại');
  const nut = screen.queryByText('Xuất Excel trang này');
  expect(nut).toBeEnabled();
  await act(async () => { fireEvent.click(nut); });
  expect(apiDownload).toHaveBeenCalledTimes(1);
  expect(apiDownload.mock.calls[0][0]).toBe('/api/nhan-khau/xuat?maHo=H001&page=0&size=20');
  await act(async () => { fireEvent.click(screen.getByText('Xuất Excel tất cả')); });
  expect(apiDownload.mock.calls[1][0]).toBe('/api/nhan-khau/xuat?maHo=H001');
});

it('US-015 – đổi khoảng ngày thất bại thì không xuất khoảng mới thay cho bảng cũ', async () => {
  const cu = { tongCong: 4000, soGiaoDich: 5, batBuoc: [], tuNguyen: [] };
  apiFetch.mockImplementationOnce(async url => ({ ...cu, ...Object.fromEntries(new URL(url, 'http://localhost').searchParams) }))
    .mockRejectedValueOnce(Error('Lỗi tải lại'));
  const { container } = render(<ThongKePage coQuyenXuat liveTick={0} />);
  await screen.findByText(/5 giao dịch/);
  const loc = new URL(apiFetch.mock.calls[0][0], 'http://localhost').searchParams;
  const tu = (Number(loc.get('tu').slice(0, 4)) - 1) + '-01-01';
  fireEvent.change(container.querySelector('input'), { target: { value: tu } });
  fireEvent.click(screen.getByText('Xem thống kê'));
  await screen.findByText('Lỗi tải lại');
  const nut = screen.queryByText(/Xuất Excel/);
  expect(screen.getByText(/5 giao dịch/)).toBeInTheDocument();
  expect(nut).toBeEnabled();
  await act(async () => { fireEvent.click(nut); });
  expect(apiDownload).toHaveBeenCalledTimes(1);
  for (const [url] of apiDownload.mock.calls) {
    const xuat = new URL(url, 'http://localhost').searchParams;
    expect(xuat.get('tu')).toBe(loc.get('tu'));
    expect(xuat.get('den')).toBe(loc.get('den'));
  }
});

it('US-013 – khi nhận tin hủy từ máy khác, không in phiếu cũ dưới dạng còn hiệu lực', async () => {
  let huy = false;
  const phieu = () => ({
    id: 1, maHo: 'H001', maCanHo: 'A1', nguoiThu: 'admin', tenKhoanThu: 'Phí', thang: 12, nam: 2026,
    soTien: 100000, thoiDiem: '2026-12-01T10:00:00', trangThai: huy ? 'DA_HUY' : 'HOP_LE',
    maGiaoDich: 'NT-000001', soLanIn: 0, laBanSao: false,
  });
  apiFetch.mockImplementation(async url => {
    if (url.endsWith('/in')) return { ...phieu(), lyDoHuy: 'Ghi nhầm', soLanIn: 1, laBanSao: false };
    if (url.startsWith('/api/xac-nhan')) return phieu();
    return [phieu()];
  });
  const banIn = [];
  vi.spyOn(window, 'print').mockImplementation(() => { banIn.push(document.querySelector('.khung-in')?.textContent); });
  const trang = tick => <MemoryRouter>
    <NopTienPage nguoiDung="admin" coQuyenIn coQuyenXemHo={false} hoTick={0} liveTick={tick} />
  </MemoryRouter>;
  const view = render(trang(0));
  fireEvent.click(await screen.findByText('Phiếu thu'));
  await screen.findByText('In phiếu');
  huy = true;
  view.rerender(trang(1));
  await screen.findByText('Đã hủy');
  const nut = screen.queryByText('In phiếu');
  if (nut) await act(async () => { fireEvent.click(nut); });
  expect(banIn).toHaveLength(1);
  expect(banIn[0]).toContain('ĐÃ HỦY');
  expect(banIn[0]).toContain('Ghi nhầm');
});

it('chuyển sang tháng 6 khi phản hồi chậm, không gửi điều chỉnh cho tháng 5', async () => {
  const k = { id: 1, maKhoanThu: 'PDV', tenKhoanThu: 'Dịch vụ', loai: 'BAT_BUOC', tenLoai: 'Bắt buộc', donGia: 1000, phienBan: 0 };
  const ky = id => ({ id, thang: id, nam: 2026, donGia: 1000, tenKhoanThu: 'Dịch vụ', nguoiLap: 'admin', daChot: false });
  const bang = id => ({ kyThu: ky(id), dsPhaiThu: [{
    id: 100 + id, kyThuId: id, maHo: 'H001', soPhaiThu: 75000, soDaThu: 0, soConThieu: 75000, trangThai: 'DA_LAP', phienBan: 0,
  }] });
  let traLoi;
  const cham = new Promise(resolve => { traLoi = resolve; });
  const ghi = [];
  apiFetch.mockImplementation(async (url, opt = {}) => {
    if (opt.method === 'POST') { ghi.push(url); return null; }
    if (url === '/api/khoan-thu') return [k];
    if (url === '/api/khoan-thu/1') return { khoanThu: k, dsKy: [ky(5), ky(6)], bangGia: [], dsDot: [] };
    if (url.startsWith('/api/ky-thu/5?')) return bang(5);
    if (url.startsWith('/api/ky-thu/6?')) return cham;
    throw Error(url);
  });
  render(<KhoanThuPage coQuyenSua coQuyenPhaiThu liveTick={0} />);
  fireEvent.click(await screen.findByText(/^Xem (kỳ thu|đợt)$/));
  const nut = await screen.findAllByText('Bảng phải thu');
  fireEvent.click(nut[0]);
  await screen.findByText('Điều chỉnh');
  fireEvent.click(nut[1]);
  const sua = screen.queryByText('Điều chỉnh');
  if (sua && !sua.disabled) fireEvent.click(sua);
  await act(async () => { traLoi(bang(6)); });
  await screen.findByText(/Bảng phải thu — Dịch vụ, tháng 6\/2026/);
  if (screen.queryByText('Lưu điều chỉnh')) {
    fireEvent.change(screen.getByPlaceholderText('0 nếu miễn toàn bộ'), { target: { value: '50000' } });
    fireEvent.change(screen.getByPlaceholderText(/VD: Miễn giảm/), { target: { value: 'Miễn giảm tháng 6' } });
    await act(async () => { fireEvent.click(screen.getByText('Lưu điều chỉnh')); });
  }
  expect(ghi).toEqual([]);
  fireEvent.click(screen.getByText('Điều chỉnh'));
  fireEvent.change(screen.getByPlaceholderText('0 nếu miễn toàn bộ'), { target: { value: '50000' } });
  fireEvent.change(screen.getByPlaceholderText(/VD: Miễn giảm/), { target: { value: 'Miễn giảm tháng 6' } });
  await act(async () => { fireEvent.click(screen.getByText('Lưu điều chỉnh')); });
  expect(ghi).toEqual(['/api/phai-thu/106/dieu-chinh']);
});
