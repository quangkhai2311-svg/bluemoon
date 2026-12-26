import React, { useState } from 'react';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import ChonCanHo from '../ChonCanHo.jsx';
import ChonHo from '../ChonHo.jsx';
import HoListPage from '../pages/HoListPage.jsx';
import CanHoPage from '../pages/CanHoPage.jsx';
import KhoanThuPage from '../pages/KhoanThuPage.jsx';
import TaiKhoanPage from '../pages/TaiKhoanPage.jsx';
import { apiFetch } from '../api.js';

vi.mock('../api.js', async (goc) => ({ ...(await goc()), apiFetch: vi.fn() }));

const CAN = ['A201', 'A202', 'A2020', 'B101'].map((ma, i) => ({ id: i + 1, maCanHo: ma, dienTich: 50 }));
const HO = [{ id: 7, maHo: 'H007', maCanHo: 'A201', nguoiDaiDien: 'An' }];
const daHoi = [];
beforeEach(() => {
  daHoi.length = 0;
  apiFetch.mockImplementation(async (url, o) => {
    const u = new URL(url, 'http://x');
    daHoi.push(url);
    if (o?.method === 'POST') return { id: 9, ...JSON.parse(o.body) };
    const q = (u.searchParams.get('q') || '').toLowerCase();
    if (u.pathname === '/api/can-ho') return CAN.filter(c => c.maCanHo.toLowerCase().includes(q));
    if (u.pathname === '/api/ho') return HO.filter(h => JSON.stringify(h).toLowerCase().includes(q));
    return [];
  });
});

const Khung = ({ Chon, bao }) => {
  const [v, setV] = useState('');
  return <form onSubmit={e => { e.preventDefault(); bao?.(); }}><Chon nhan="Mục" value={v} liveTick={0} onError={() => {}} onChange={setV} /><output>{v}</output></form>;
};
const go = (ten, chu) => fireEvent.change(screen.getByRole('textbox', { name: ten }), { target: { value: chu } });
const chon = () => screen.getByRole('status').textContent;

describe('Ô chọn có tìm kiếm', () => {
  it('gõ trọn mã căn hộ, chữ thường cũng được, thì chọn luôn', async () => {
    render(<Khung Chon={ChonCanHo} />);
    go('Tìm căn hộ', 'b101');
    await waitFor(() => expect(chon()).toBe('4'));
    expect(daHoi.every(u => u.includes('trong=true'))).toBe(true);
  });

  it('gõ một phần thì không đoán hộ, chỉ thu gọn danh sách', async () => {
    render(<Khung Chon={ChonCanHo} />);
    go('Tìm căn hộ', 'A20');
    await waitFor(() => expect(screen.getByRole('combobox')).toHaveTextContent('Chọn căn hộA201, 50 m²A202, 50 m²A2020, 50 m²'));
    expect(chon()).toBe('');
    go('Tìm căn hộ', 'A202');
    await waitFor(() => expect(chon()).toBe('2'));
  });

  it('đã tự chọn mà người dùng bỏ chọn thì để yên', async () => {
    render(<Khung Chon={ChonCanHo} />);
    go('Tìm căn hộ', 'B101');
    await waitFor(() => expect(chon()).toBe('4'));
    fireEvent.change(screen.getByRole('combobox'), { target: { value: '' } });
    await new Promise(r => setTimeout(r, 50));
    expect(chon()).toBe('');
  });

  it('không có căn nào khớp thì nói rõ; Enter lúc đang tìm không gửi form', async () => {
    const bao = vi.fn();
    render(<Khung Chon={ChonCanHo} bao={bao} />);
    go('Tìm căn hộ', 'zzz');
    await waitFor(() => expect(screen.getByRole('combobox')).toHaveTextContent('Không có mục nào khớp'));
    expect(fireEvent.keyDown(screen.getByRole('textbox'), { key: 'Enter' })).toBe(false);
  });

  it('chọn lại đúng mục đang chọn thì trang không bị báo đổi', async () => {
    const doi = vi.fn();
    render(<ChonHo value="7" liveTick={0} onError={() => {}} onChange={doi} />);
    const o = await screen.findByRole('combobox');
    await waitFor(() => expect(o).toHaveValue('7'));
    fireEvent.change(o, { target: { value: '' } });
    fireEvent.change(o, { target: { value: '7' } });
    expect(doi.mock.calls).toEqual([['']]);
  });

  it('chọn hộ theo mã hộ hoặc mã căn', async () => {
    render(<Khung Chon={ChonHo} />);
    go('Tìm hộ', 'H007');
    await waitFor(() => expect(chon()).toBe('7'));
    go('Tìm hộ', 'A201');
    expect(chon()).toBe('');
    await waitFor(() => expect(chon()).toBe('7'));
  });
});

describe('Nút "Thêm…"', () => {
  const trang = [
    ['Thêm hộ', <HoListPage coQuyenSua liveTick={0} />], ['Thêm căn hộ', <CanHoPage coQuyenSua liveTick={0} />],
    ['Thêm khoản thu', <KhoanThuPage coQuyenSua liveTick={0} />], ['Thêm tài khoản', <TaiKhoanPage coQuyenTao coQuyenSua liveTick={0} />],
  ];
  it.each(trang)('%s: bấm đúp form vẫn mở, con trỏ ở ô đầu tiên', async (ten, trangCuaNo) => {
    render(<MemoryRouter>{trangCuaNo}</MemoryRouter>);
    const nut = await screen.findByRole('button', { name: ten });
    fireEvent.click(nut);
    const oDau = document.querySelector('.khung-nhap input');
    expect(document.activeElement).toBe(oDau);
    fireEvent.click(nut);
    expect(document.querySelector('.khung-nhap input')).toBe(oDau);
  });

  it('đang tìm dở hộ khác vẫn thêm được hộ; thêm xong ô tìm căn hộ trống lại', async () => {
    render(<MemoryRouter><HoListPage coQuyenSua liveTick={0} /></MemoryRouter>);
    fireEvent.change(await screen.findByRole('textbox', { name: 'Tìm hộ' }), { target: { value: 'H008' } });
    fireEvent.click(screen.getByRole('button', { name: 'Tìm' }));
    await screen.findByText('Không tìm thấy hộ nào.');
    fireEvent.click(screen.getByRole('button', { name: 'Thêm hộ' }));
    fireEvent.change(document.activeElement, { target: { value: 'H008' } });
    go('Tìm căn hộ', 'B101');
    await waitFor(() => expect(screen.getByRole('combobox', { name: 'Căn hộ' })).toHaveValue('4'));
    fireEvent.click(screen.getByRole('button', { name: 'Lưu hộ' }));
    await screen.findByText('Đã thêm hộ H008');
    const gui = apiFetch.mock.calls.find(([, o]) => o?.method === 'POST');
    expect(JSON.parse(gui[1].body)).toMatchObject({ maHo: 'H008', canHoId: 4 });
    expect(screen.getByRole('textbox', { name: 'Tìm căn hộ' })).toHaveValue('');
  });
});
