import React from 'react';
import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { beforeEach, expect, it, vi } from 'vitest';

const may = vi.hoisted(() => ({ apiFetch: vi.fn() }));
vi.mock('../api.js', async (goc) => ({ ...(await goc()), apiFetch: may.apiFetch }));
import KhoanThuPage from '../pages/KhoanThuPage.jsx';

const kt = (id, loai) => ({ id, maKhoanThu: `K${id}`, tenKhoanThu: `Khoản ${id}`, loai, tenLoai: loai, donGia: 1000, phienBan: 0 });
const ds = [kt(1, 'BAT_BUOC'), kt(2, 'BAT_BUOC'), kt(3, 'TU_NGUYEN'), kt(4, 'TU_NGUYEN')];
const ky = (id) => ({ id, thang: 5, nam: 2026, donGia: 1000, nguoiLap: 'a', daChot: false, tenKhoanThu: 'Khoản' });
let ghi;

beforeEach(() => {
  ghi = [];
  may.apiFetch.mockReset().mockImplementation(async (url, o = {}) => {
    if (o.method === 'POST') { ghi.push(url); return new Promise(() => {}); }
    if (url === '/api/khoan-thu') return ds;
    if (url.includes('xem-truoc')) return { thang: 7, nam: 2026, donGia: 1, soHoLapDuoc: 3, tongDuKien: 3, soHoThieuDienTich: 0, canThieuDienTich: [] };
    if (url.startsWith('/api/ky-thu/')) return { kyThu: ky(10), dsPhaiThu: [{ id: 9, maHo: 'H9', soPhaiThu: 100, soDaThu: 0, soConThieu: 100, trangThai: 'DA_LAP', phienBan: 0 }] };
    const id = Number(url.split('/').pop());
    return { khoanThu: ds[id - 1], bangGia: [], dsKy: [ky(id * 10)], dsDot: [] };
  });
});

const chon = async (ma) => {
  fireEvent.click(within((await screen.findByText(ma)).closest('tr')).getByRole('button', { name: 'Xem kỳ / đợt' }));
  await screen.findByRole('heading', { name: new RegExp(`^${ma} —`) });
};
const o = (nhan) => screen.getByText(nhan).parentElement.querySelector('input');
const mo = () => render(<KhoanThuPage coQuyenSua coQuyenPhaiThu coQuyenDongGop liveTick={0} />);

it('đổi sang khoản khác vẫn còn tháng đang gõ, nhưng bỏ bảng dự kiến và form điều chỉnh của khoản cũ', async () => {
  mo();
  await chon('K1');
  fireEvent.change(o('Tháng *'), { target: { value: '7' } });
  fireEvent.click(screen.getByRole('button', { name: 'Xem trước' }));
  await screen.findByText(/Dự kiến tháng/);
  fireEvent.click(screen.getByRole('button', { name: 'Bảng phải thu' }));
  fireEvent.click(await screen.findByRole('button', { name: 'Điều chỉnh' }));
  await screen.findByText(/Điều chỉnh số phải thu của hộ H9/);

  await chon('K2');
  expect(o('Tháng *').value).toBe('7');
  expect(screen.queryByText(/Dự kiến tháng/)).toBeNull();
  expect(screen.queryByText(/Điều chỉnh số phải thu/)).toBeNull();
});

it('đổi sang khoản tự nguyện khác vẫn còn tên đợt đang gõ', async () => {
  mo();
  await chon('K3');
  fireEvent.change(o('Tên đợt đóng góp *'), { target: { value: 'Quỹ 2026' } });
  await chon('K4');
  expect(o('Tên đợt đóng góp *').value).toBe('Quỹ 2026');
});

it('bấm đúp chỉ mở một đợt, kể cả khi đổi sang khoản khác lúc chưa có trả lời', async () => {
  mo();
  await chon('K3');
  const form = screen.getByRole('button', { name: 'Mở đợt đóng góp' }).closest('form');
  await act(async () => { fireEvent.submit(form); fireEvent.submit(form); });
  await chon('K4');
  await waitFor(() => expect(screen.getByRole('button', { name: 'Mở đợt đóng góp' })).toBeDisabled());
  expect(ghi).toEqual(['/api/khoan-thu/3/dot']);
});

it('bỏ dự kiến cũ và phản hồi về muộn khi đổi tháng hoặc năm', async () => {
  mo();
  await chon('K1');
  fireEvent.change(o('Tháng *'), { target: { value: '7' } });
  fireEvent.click(screen.getByText('Xem trước'));
  await screen.findByText(/Dự kiến tháng/);
  fireEvent.change(o('Tháng *'), { target: { value: '8' } });
  expect(screen.queryByText(/Dự kiến tháng/)).toBeNull();
  let traLoi;
  may.apiFetch.mockReturnValueOnce(new Promise(resolve => { traLoi = resolve; }));
  fireEvent.click(screen.getByText('Xem trước'));
  const form = screen.getByText('Xem trước').closest('form');
  fireEvent.change(within(form).getByText('Năm *').parentElement.querySelector('input'), { target: { value: '2031' } });
  await act(async () => { traLoi({ thang: 8, nam: 2026, donGia: 1, soHoLapDuoc: 3, tongDuKien: 3 }); });
  expect(screen.queryByText(/Dự kiến tháng/)).toBeNull();
});
