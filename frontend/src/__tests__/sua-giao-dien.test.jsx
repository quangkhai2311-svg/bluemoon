import React from 'react';
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import App from '../App';
import { setToken } from '../api';
import { hienThoiDiem } from '../ngayGio';
import CongNoPage from '../pages/CongNoPage';
import HoDetailPage from '../pages/HoDetailPage';
import KhoanThuPage from '../pages/KhoanThuPage';
import NopTienPage from '../pages/NopTienPage';
import TinhHinhThu from '../pages/TinhHinhThu';

let goi, tra;
const json = (d, status = 200) => ({ ok: status < 400, status, headers: { get: () => null }, text: async () => JSON.stringify(d) });
const gui = (mau, kieu) => goi.filter(g => mau.test(g.u) && (!kieu || g.kieu === kieu));
beforeEach(() => {
  goi = [];
  tra = [];
  vi.stubGlobal('fetch', vi.fn(async (u, o = {}) => {
    const g = { u: String(u), kieu: o.method || 'GET', body: o.body ? JSON.parse(o.body) : null };
    goi.push(g);
    const [, f] = tra.find(([m, , k = 'GET']) => m.test(g.u) && k === g.kieu) || [];
    return f ? f(g) : json([]);
  }));
  vi.stubGlobal('print', vi.fn());
});
afterEach(() => { localStorage.clear(); vi.unstubAllGlobals(); vi.restoreAllMocks(); });

const HO = { id: 1, maHo: 'H1', canHoId: 1, maCanHo: 'A1', dienTich: 70, nguoiDaiDien: 'An', soDienThoai: '0912345678', ngayLap: '2026-12-01', phienBan: 4, chuHoId: null, ngayDong: null };
const moHo = (ho, props) => {
  tra.unshift([/^\/api\/ho\/1$/, () => json({ ho, dangO: [{ id: 5, maNhanKhau: 'NK5', hoTen: 'An', ngaySinh: '1990-01-01' }, { id: 6, maNhanKhau: 'NK6', hoTen: 'Bình', ngaySinh: '1991-01-01' }], lichSu: [] })]);
  render(<MemoryRouter initialEntries={['/ho/1']}><Routes><Route path="/ho/:id" element={<HoDetailPage liveTick={0} {...props} />} /></Routes></MemoryRouter>);
};

describe('US-003: sửa thông tin hộ trên màn hình', () => {
  it('gửi tên, điện thoại và phiên bản đang xem; bấm đúp chỉ gửi một lần', async () => {
    let xong;
    tra.push([/^\/api\/ho\/1$/, () => new Promise(r => { xong = () => r(json(HO)); }), 'PUT']);
    moHo(HO, { coQuyenSuaHo: true });
    fireEvent.click(await screen.findByRole('button', { name: 'Sửa thông tin' }));
    fireEvent.change(screen.getByLabelText('Người đại diện *'), { target: { value: 'Cúc' } });
    const luu = screen.getByRole('button', { name: 'Lưu thông tin hộ' });
    fireEvent.submit(luu.closest('form'));
    fireEvent.submit(luu.closest('form'));
    await waitFor(() => expect(gui(/ho\/1$/, 'PUT')).toHaveLength(1));
    expect(gui(/ho\/1$/, 'PUT')[0].body).toEqual({ nguoiDaiDien: 'Cúc', soDienThoai: '0912345678', phienBan: 4 });
    xong();
    await screen.findByText('Đã sửa thông tin hộ H1');
  });

  it('bị từ chối thì báo dưới ô và giữ chữ đang gõ', async () => {
    tra.push([/^\/api\/ho\/1$/, () => json({ thongBao: 'x', loi: { nguoiDaiDien: 'Chưa nhập người đại diện' } }, 400), 'PUT']);
    moHo(HO, { coQuyenSuaHo: true });
    fireEvent.click(await screen.findByRole('button', { name: 'Sửa thông tin' }));
    fireEvent.change(screen.getByLabelText('Người đại diện *'), { target: { value: ' ' } });
    fireEvent.click(screen.getByRole('button', { name: 'Lưu thông tin hộ' }));
    await screen.findByText('Chưa nhập người đại diện');
    expect(screen.getByLabelText('Người đại diện *')).toHaveValue(' ');
  });

  it('đã có chủ hộ thì không sửa tên ở đây; hộ đã đóng thì không có nút', async () => {
    moHo({ ...HO, chuHoId: 5 }, { coQuyenSuaHo: true });
    fireEvent.click(await screen.findByRole('button', { name: 'Sửa thông tin' }));
    expect(screen.getByLabelText(/Đổi chủ hộ để thay/)).toBeDisabled();
  });

  it('hộ đã đóng thì không sửa được', async () => {
    moHo({ ...HO, ngayDong: '2026-12-20' }, { coQuyenSuaHo: true, coQuyenSua: true, coQuyenTamTruGhi: true });
    await screen.findByText(/Đã đóng từ/);
    expect(screen.queryByRole('button', { name: 'Sửa thông tin' })).toBeNull();
  });
});

const KT = { id: 3, maKhoanThu: 'PDV', tenKhoanThu: 'Phí dịch vụ', loai: 'BAT_BUOC', tenLoai: 'Bắt buộc', donGia: 7000, phienBan: 0 };
const QKH = { ...KT, id: 4, maKhoanThu: 'QKH', tenKhoanThu: 'Quỹ', loai: 'TU_NGUYEN', tenLoai: 'Tự nguyện', donGia: null };
const PHIEU = { maGiaoDich: 'DG-000009', maHo: 'H1', maCanHo: 'A1', chuHo: 'An', noiDung: 'Quỹ', soTien: 50000, soTienBangChu: 'x', trangThai: 'HOP_LE', soLanIn: 0, thoiDiem: '2026-12-20T15:00:24.6', nguoiThu: 'Em' };
const moKhoanThu = (props) => {
  tra.push([/^\/api\/khoan-thu$/, () => json([KT, QKH])],
    [/^\/api\/khoan-thu\/3$/, () => json({ khoanThu: KT, dsKy: [{ id: 30, thang: 11, nam: 2026, donGia: 7000, daChot: true }, { id: 31, thang: 12, nam: 2026, donGia: 7000, daChot: false }], dsDot: [], lichSuGia: [] })],
    [/^\/api\/khoan-thu\/4$/, () => json({ khoanThu: QKH, dsKy: [], dsDot: [{ id: 40, tenDot: 'Đợt 1', ngayBatDau: 'a', ngayKetThuc: 'b' }], lichSuGia: [] })],
    [/dong-gop\/dot\/40$/, () => json({ dot: { id: 40, tenDot: 'Đợt 1' }, tong: 50000, ds: [{ id: 9, maHo: 'H1', maCanHo: 'A1', soTien: 50000, trangThai: 'HOP_LE', coTheSuaHuy: true, thoiDiem: '2026-12-20T15:00:24.6' }] })],
    [/xac-nhan\/dong-gop\/9$/, () => json(PHIEU)],
    [/xac-nhan\/dong-gop\/9\/in$/, () => json({ ...PHIEU, soLanIn: 1, laBanSao: false }), 'POST'],
    [/dong-gop\/9\/huy$/, () => json({}), 'POST'], [/mo-chot$/, () => json({}), 'POST']);
  return render(<KhoanThuPage liveTick={0} {...props} />);
};
const xem = async (ten) => fireEvent.click(within((await screen.findByText(ten)).closest('tr')).getByRole('button', { name: /^Xem (kỳ thu|đợt)$/ }));

describe('Khoản thu', () => {
  it('chỉ người có quyền mới thấy Mở chốt, chỉ ở kỳ đã chốt, và phải xác nhận', async () => {
    const hoi = vi.spyOn(window, 'confirm').mockReturnValue(false);
    const { unmount } = moKhoanThu({ coQuyenPhaiThu: true });
    await xem('PDV');
    await screen.findByText('Tháng 11/2026');
    expect(screen.queryByRole('button', { name: 'Mở chốt' })).toBeNull();
    unmount();
    moKhoanThu({ coQuyenMoChot: true });
    await xem('PDV');
    const nut = await screen.findByRole('button', { name: 'Mở chốt' });
    expect(nut.closest('tr').textContent).toContain('Tháng 11/2026');
    fireEvent.click(nut);
    expect(gui(/mo-chot/)).toHaveLength(0);
    hoi.mockReturnValue(true);
    await waitFor(() => expect(nut).toBeEnabled());
    fireEvent.click(nut);
    await screen.findByText(/Đã mở lại sổ kỳ tháng 11/);
    expect(gui(/ky-thu\/30\/mo-chot/, 'POST')).toHaveLength(1);
  });

  it('US-013: xem, in giấy xác nhận đóng góp; hủy phiếu đó thì giấy tự đóng', async () => {
    moKhoanThu({ coQuyenDongGop: true });
    await xem('QKH');
    fireEvent.click(await screen.findByRole('button', { name: 'Xem phiếu' }));
    fireEvent.click(await screen.findByRole('button', { name: 'Giấy xác nhận' }));
    const khung = (await screen.findByText(/DG-000009/)).closest('.khung-in');
    expect(khung.textContent).toContain('15:00 20/12/2026');
    fireEvent.click(screen.getByRole('button', { name: 'In phiếu' }));
    await waitFor(() => expect(window.print).toHaveBeenCalledTimes(1));
    expect(gui(/dong-gop\/9\/in$/, 'POST')).toHaveLength(1);
    vi.spyOn(window, 'prompt').mockReturnValue('nhầm');
    fireEvent.click(screen.getByRole('button', { name: 'Hủy' }));
    await waitFor(() => expect(document.querySelector('.khung-in')).toBeNull());
  });

  it('đổi sang tự nguyện thì đơn giá gõ từ trước không được gửi theo', async () => {
    moKhoanThu({ coQuyenSua: true });
    fireEvent.click(screen.getByRole('button', { name: 'Thêm khoản thu' }));
    fireEvent.change(await screen.findByPlaceholderText('VD: 7.000'), { target: { value: 'abc' } });
    const form = screen.getByRole('button', { name: 'Lưu khoản thu' }).closest('form');
    fireEvent.change(form.querySelector('select'), { target: { value: 'TU_NGUYEN' } });
    fireEvent.submit(form);
    await waitFor(() => expect(gui(/khoan-thu$/, 'POST')).toHaveLength(1));
    expect(gui(/khoan-thu$/, 'POST')[0].body).toMatchObject({ loai: 'TU_NGUYEN', donGia: null, cachTinh: null });
  });
});

describe('Công nợ', () => {
  const bang = (thang) => json({ thang, nam: 2026, ds: [], tongConThieu: 0, soHo: 0, coKy: true, soChuaLapDuoc: 0, coTrangSau: false });

  it('xóa trống được ô tháng; lọc hỏng thì vẫn xuất đúng bảng đang hiện', async () => {
    tra.push([/khoanThuId=9/, () => json({ thongBao: 'Lỗi lọc' }, 500)], [/^\/api\/cong-no\?/, () => bang(new Date().getMonth() + 1)],
      [/^\/api\/khoan-thu/, () => json([{ id: 9, maKhoanThu: 'PDV', tenKhoanThu: 'Phí', loai: 'BAT_BUOC' }])], [/cong-no\/xuat/, () => json({ thongBao: 'đủ rồi' }, 500)]);
    render(<CongNoPage coQuyenXuat liveTick={0} khoanThuTick={0} />);
    await screen.findByText(/^Kỳ /);
    const [thang] = screen.getAllByRole('spinbutton');
    fireEvent.change(thang, { target: { value: '' } });
    expect(thang).toHaveValue(null);
    fireEvent.change(thang, { target: { value: '3' } });
    fireEvent.change(await screen.findByRole('combobox'), { target: { value: '9' } });
    fireEvent.click(screen.getByRole('button', { name: 'Lọc hộ còn thiếu' }));
    await screen.findByText('Lỗi lọc');
    fireEvent.click(screen.getByRole('button', { name: /Xuất Excel/ }));
    await waitFor(() => expect(gui(/xuat/)).toHaveLength(1));
    const q = new URLSearchParams(gui(/xuat/)[0].u.split('?')[1]);
    expect(Object.fromEntries(q)).toEqual({ thang: String(new Date().getMonth() + 1), nam: String(new Date().getFullYear()) });
  });

  it('nhãn quá hạn theo ngày của máy chủ, không theo đồng hồ máy người dùng', async () => {
    const dong = (id, hanNop) => ({ id, hoId: id, maHo: `H${id}`, tenKhoanThu: 'Phí', hanNop, soPhaiThu: 5, soDaThu: 0, soConThieu: 5 });
    tra.push([/^\/api\/cong-no\?/, () => json({ thang: 1, nam: 2001, homNay: '2001-01-15', ds: [dong(1, '2001-01-14'), dong(2, '2001-01-15')], tongConThieu: 10, soHo: 2, coKy: true, soChuaLapDuoc: 0, coTrangSau: false })]);
    render(<CongNoPage liveTick={0} khoanThuTick={0} />);
    expect((await screen.findByText('H1')).closest('tr').textContent).toContain('quá hạn');
    expect(screen.getByText('H2').closest('tr').textContent).not.toMatch(/quá hạn/i);
  });

  it('Tình hình thu: gõ dở năm thì câu báo vẫn nói đúng năm của bảng', async () => {
    render(<TinhHinhThu liveTick={0} />);
    const nam = new Date().getFullYear();
    await screen.findByText(`Năm ${nam} chưa lập kỳ thu nào.`);
    fireEvent.change(screen.getByLabelText('Năm'), { target: { value: '' } });
    expect(screen.getByLabelText('Năm')).toHaveValue(null);
    expect(screen.getByText(`Năm ${nam} chưa lập kỳ thu nào.`)).toBeInTheDocument();
  });
});

it('Nộp tiền: lỗi số tiền của đóng góp không hiện ở ô nộp phí; hộ đã đóng không nhận đóng góp', async () => {
  tra.push([/^\/api\/ho\?/, () => json([HO, { ...HO, id: 2, maHo: 'H2', ngayDong: '2026-12-01' }])],
    [/dot-dang-mo/, () => json([{ id: 40, tenDot: 'Đợt 1', tenKhoanThu: 'Quỹ' }])],
    [/nop-tien\/ho\/1/, () => json({ phaiThu: [{ id: 10, hoId: 1, tenKhoanThu: 'Phí', thang: 12, nam: 2026, soPhaiThu: 5, soDaThu: 0, soConThieu: 5, coTheNop: true, trangThai: 'DA_LAP', nguoiDaiDien: 'An' }] })],
    [/^\/api\/dong-gop$/, () => json({ thongBao: 'Sai', loi: { soTien: 'Chưa nhập số tiền' } }, 400), 'POST']);
  render(<NopTienPage nguoiDung="em" coQuyenGhi coQuyenDongGop liveTick={0} hoTick={0} dotTick={0} />);
  // Hai tab đều có ô chọn hộ; tab đang ẩn vẫn được dựng nên phải đếm cả nó.
  const an = { hidden: true };
  await waitFor(() => expect(screen.getAllByRole('option', { name: /^H1/, ...an })).toHaveLength(2));
  expect(screen.getAllByRole('option', { name: /^H2/, ...an })).toHaveLength(1);
  fireEvent.change(screen.getAllByRole('option', { name: /^H1/ })[0].closest('select'), { target: { value: '1' } });
  fireEvent.click(await screen.findByRole('button', { name: 'Ghi nộp' }));
  fireEvent.click(await screen.findByRole('tab', { name: 'Đóng góp tự nguyện' }));
  fireEvent.click(screen.getByRole('button', { name: 'Lưu đóng góp' }));
  const loi = await screen.findAllByText('Chưa nhập số tiền');
  expect(loi).toHaveLength(1);
  expect(loi[0].closest('form')).toBe(screen.getByRole('button', { name: 'Lưu đóng góp' }).closest('form'));
});

it('trình duyệt không cho lưu: lần chưa rõ kết quả vẫn còn sau khi thử thêm lần nữa', async () => {
  vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => { throw new Error('đầy'); });
  const { useGuiChacChan } = await import('../choKetQua');
  let g;
  const Thu = () => { g = useGuiChacChan('em'); return <p>{g.cho.map(m => m.body.maPhien).join(',')}</p>; };
  vi.stubGlobal('fetch', vi.fn(async () => { throw new TypeError('Failed to fetch'); }));
  render(<Thu />);
  for (const m of ['a', 'b']) await g.gui('/x', { maPhien: m }, m).catch(() => {});
  await screen.findByText('a,b');
  g.boQua('a');
  await screen.findByText('b');
});

describe('Vai trò tự tạo: không hiện thứ bấm vào là bị từ chối', () => {
  const vao = async (quyen, duong) => {
    setToken('t');
    const co = quyen.flatMap(q => { const [b, h] = q.split(':'); return [...h].map(x => `perm:${b}:${x}`); });
    tra.push([/auth\/me/, () => json({ nguoiDung: { tenDangNhap: 'x', hoTen: 'X', tenVaiTro: 'V', quyen: co }, tongQuan: {} })],
      [/^\/api\/ho\?|^\/api\/ho$/, () => json([HO])], [/^\/api\/ho\/1$/, () => json({ ho: HO, dangO: [{ id: 5, maNhanKhau: 'NK5', hoTen: 'An' }, { id: 6, maNhanKhau: 'NK6', hoTen: 'B' }], lichSu: [] })],
      [/^\/api\/khoan-thu$/, () => json([KT, QKH])]);
    vi.stubGlobal('EventSource', class { addEventListener() {} close() {} });
    return render(<MemoryRouter initialEntries={[duong]}><App /></MemoryRouter>);
  };

  it('thiếu quyền xem biến động thì không có đường vào chi tiết hộ', async () => {
    await vao(['ho:r', 'nhan_khau:r'], '/ho');
    await screen.findByText('H1');
    expect(screen.queryByText(/Nhân khẩu & biến động/)).toBeNull();
  });

  it('thiếu quyền ghi biến động thì chỉ sửa được, không thêm, chuyển, tách, nhập, đóng', async () => {
    await vao(['ho:rw', 'nhan_khau:rw', 'bien_dong:r', 'tam_tru_tam_vang:rw', 'can_ho:r'], '/ho/1');
    expect(await screen.findByRole('button', { name: 'Sửa thông tin' })).toBeEnabled();
    for (const n of ['Tách hộ', 'Nhập hộ', 'Đóng hộ']) expect(screen.getByRole('button', { name: n })).toBeDisabled();
    expect(screen.queryByRole('button', { name: 'Lưu nhân khẩu' })).toBeNull();
  });

  it('thiếu quyền xem kỳ thì không mở được khoản bắt buộc, vẫn mở được đợt đóng góp', async () => {
    await vao(['khoan_thu:r', 'dot_dong_gop:r'], '/khoan-thu');
    const dong = (await screen.findByText('PDV')).closest('tr');
    expect(within(dong).queryByRole('button')).toBeNull();
    expect(within(screen.getByText('QKH').closest('tr')).getByRole('button')).toBeEnabled();
  });
});

it('thời điểm hiện theo kiểu Việt Nam, giá trị lạ thì để nguyên', () => {
  expect(hienThoiDiem('2026-01-05T09:07:00')).toBe('09:07 05/01/2026');
  expect(hienThoiDiem('2026-12-25')).toBe('25/12/2026');
  expect(hienThoiDiem(null)).toBe('—');
  expect(hienThoiDiem('hôm qua')).toBe('hôm qua');
});
