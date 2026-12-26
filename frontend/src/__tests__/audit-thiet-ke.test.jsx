import React from 'react';
import { act, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, expect, it, vi } from 'vitest';
import CongNoPage from '../pages/CongNoPage';
import NopTienPage from '../pages/NopTienPage';
import { usePhieuXacNhan } from '../PhieuXacNhan';

const json = (x, status = 200) => new Response(JSON.stringify(x), { status });
const nut = (name) => screen.findByRole('button', { name });
afterEach(() => {
  vi.unstubAllGlobals();
  localStorage.clear();
});

it.each(['', '{}', 'null', 'trả lời dở'])(
  'US-011: phản hồi 201 thiếu phiếu (%j) phải giữ mã để gửi lại sau F5',
  async text => {
    const key = 'bluemoon_cho_ket_qua:an';
    const muc = { path: '/api/nop-tien', moTa: 'H1',
      body: { maPhien: 'audit-01', hoId: 1, khoanPhaiThuId: 10, soTien: '100000' } };
    localStorage.setItem(key, JSON.stringify([muc]));
    const daGui = [];
    vi.stubGlobal('fetch', async (_, opts) => {
      if (opts.method !== 'POST') return json([]);
      daGui.push(JSON.parse(opts.body));
      return new Response(text, { status: 201 });
    });
    const trang = <NopTienPage nguoiDung="an" coQuyenGhi liveTick={0} hoTick={0} dotTick={0} />;
    const lanDau = render(trang);
    fireEvent.click(await nut('Gửi lại'));
    await screen.findByText(/Chưa rõ giao dịch đã lưu chưa/);
    expect(daGui).toEqual([muc.body]);
    lanDau.unmount();
    await act(async () => { render(trang); });
    expect(JSON.parse(localStorage.getItem(key))).toEqual([muc]);
    expect(await nut('Gửi lại')).toBeEnabled();
  }
);

it.each([false, true])('US-014: đổi kỳ phải bỏ phiếu kỳ trước, phản hồi chậm = %s', async cham => {
  const now = new Date();
  const kyCu = now.getMonth() + 1;
  const kyMoi = kyCu === 12 ? 1 : kyCu + 1;
  let traPhieu;
  const phieu = new Promise(resolve => { traPhieu = () => resolve(json({
    hoId: kyCu, thang: kyCu, nam: now.getFullYear(), maHo: 'H1', maCanHo: 'A1', chuHo: 'An',
    khoanBatBuoc: [], dotTuNguyen: [], noKyTruoc: [], tongCanNop: 100000, tongConThieu: 100000,
  })); });
  vi.stubGlobal('fetch', async path => {
    if (path.startsWith('/api/thong-bao-phi/')) return phieu;
    if (!path.startsWith('/api/cong-no?')) return json([]);
    const i = Number(new URL(path, 'http://localhost').searchParams.get('thang'));
    return json({ thang: i, nam: now.getFullYear(), soHo: 1, coKy: true, tongConThieu: 100000,
      ds: [{ id: i, hoId: i, maHo: 'H' + i, maCanHo: 'A' + i, tenKhoanThu: 'Phí',
        soPhaiThu: 100000, soDaThu: 0, soConThieu: 100000 }] });
  });
  render(<CongNoPage liveTick={0} khoanThuTick={0} />);
  fireEvent.click(await nut('Thông báo phí'));
  if (!cham) {
    await act(async () => traPhieu());
    expect(screen.getByText(/Phiếu thông báo phí kỳ/)).toBeVisible();
  }
  fireEvent.change(screen.getAllByRole('spinbutton')[0], { target: { value: String(kyMoi) } });
  fireEvent.click(await nut('Lọc hộ còn thiếu'));
  await screen.findByText('Kỳ ' + kyMoi + '/' + now.getFullYear());
  if (cham) await act(async () => traPhieu());
  expect(screen.queryByText(/Phiếu thông báo phí kỳ/)).toBeNull();
});

function XemPhieu({ coQuyenIn = true }) {
  const p = usePhieuXacNhan({ coQuyenIn, onError: () => {} });
  return <><button onClick={() => p.mo('nop-tien', 7)}>Mở</button>{p.khung}</>;
}

it('US-013: mất phản hồi lần in thứ hai không được in thêm bản gốc', async () => {
  let soLanIn = 0;
  const banIn = [];
  vi.stubGlobal('print', () => banIn.push(document.body.textContent.includes('BẢN SAO')));
  vi.stubGlobal('fetch', async path => {
    if (!path.endsWith('/in')) return json({ maPhieu: 'PT7', trangThai: 'HOP_LE', soLanIn: 0, laBanSao: false, soTien: 100000 });
    soLanIn++;
    if (soLanIn === 2) throw new TypeError('Mất phản hồi sau commit');
    return json({ maPhieu: 'PT7', trangThai: 'HOP_LE', soTien: 100000, soLanIn, laBanSao: soLanIn > 1 });
  });
  render(<XemPhieu />);
  fireEvent.click(await nut('Mở'));
  const inPhieu = await nut('In phiếu');
  await act(async () => fireEvent.click(inPhieu));
  expect(banIn).toEqual([false]);
  await act(async () => fireEvent.click(inPhieu));
  expect(soLanIn).toBe(2);
  expect(banIn).toEqual([false]);
  expect(screen.queryByRole('button', { name: 'In phiếu' })).toBeNull();
  fireEvent.click(await nut('Mở'));
  fireEvent.click(await nut('In phiếu'));
  await act(async () => {});
  expect(banIn).toEqual([false, true]);
});

it('US-013: chỉ xem thì chỉ in bản sao và không tăng lượt in', async () => {
  const goi = vi.fn(async () => json({ maPhieu: 'PT7', trangThai: 'HOP_LE', soLanIn: 0, laBanSao: false, soTien: 100000 }));
  vi.stubGlobal('fetch', goi);
  const inSao = vi.fn(() => document.body.textContent.includes('BẢN SAO'));
  vi.stubGlobal('print', inSao);
  render(<XemPhieu coQuyenIn={false} />);
  fireEvent.click(await nut('Mở'));
  const nutIn = await nut('In phiếu');
  await act(async () => { fireEvent.click(nutIn); });
  expect(inSao).toHaveReturnedWith(true);
  expect(goi).toHaveBeenCalledTimes(2);
  expect(goi.mock.calls.every(([url, opt]) => !url.endsWith('/in') && opt?.method !== 'POST')).toBe(true);
});

it.each([
  ['nop-tien', 'lanNop', { khoanPhaiThuId: 10 }, { khoanPhaiThuId: 11 }],
  ['dong-gop', 'dongGop', { dotId: 5, hoId: 1 }, { dotId: 5, hoId: 2 }],
])('US-011: %s giữ mã khi sai phiếu, xóa khi đối soát đúng', async (loai, ten, dung, sai) => {
  const key = 'bluemoon_cho_ket_qua:an';
  const muc = { path: '/api/' + loai, moTa: 'H1',
    body: { maPhien: 'audit-02', hoId: 1, ...dung, soTien: '100.000 đ' } };
  localStorage.setItem(key, JSON.stringify([muc]));
  const daGui = [];
  vi.stubGlobal('fetch', async (_, opts) => {
    if (opts.method !== 'POST') return json([]);
    daGui.push(JSON.parse(opts.body));
    return json({ ghiTrung: true, [ten]: { id: 7, soTien: 100000, ...(daGui.length === 1 ? sai : dung) } }, 201);
  });
  render(<NopTienPage nguoiDung="an" coQuyenGhi coQuyenDongGop liveTick={0} hoTick={0} dotTick={0} />);
  fireEvent.click(await nut('Gửi lại'));
  await screen.findByText(/Chưa rõ giao dịch đã lưu chưa/);
  expect(JSON.parse(localStorage.getItem(key))).toEqual([muc]);
  fireEvent.click(await nut('Gửi lại'));
  await screen.findByText(/đã được ghi nhận trước đó/);
  expect(daGui).toEqual([muc.body, muc.body]);
  expect(localStorage.getItem(key)).toBeNull();
});
