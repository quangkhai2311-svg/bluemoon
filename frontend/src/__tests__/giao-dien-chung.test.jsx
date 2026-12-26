import React from 'react';
import { act, cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import App from '../App';
import { setToken } from '../api';

const json = (x, status = 200) => new Response(JSON.stringify(x), { status });
const NGAY = '2026-11-23';
const GIO = '2026-11-23T08:05:00';
const HO = { id: 1, maHo: 'H1', maCanHo: 'A1', canHoId: 1, dienTich: 50, nguoiDaiDien: 'An', chuHoId: 5, ngayLap: NGAY, phienBan: 0 };
const KT = { id: 3, maKhoanThu: 'PDV', tenKhoanThu: 'Phí dịch vụ', loai: 'BAT_BUOC', tenLoai: 'Bắt buộc', cachTinh: 'THEO_HO', tenCachTinh: 'Theo hộ', donGia: 7000, phienBan: 0 };
const QKH = { ...KT, id: 4, maKhoanThu: 'QKH', tenKhoanThu: 'Quỹ', loai: 'TU_NGUYEN', tenLoai: 'Tự nguyện', donGia: null };
const KY = { id: 30, thang: 11, nam: 2026, donGia: 7000, hanNop: NGAY, nguoiLap: 'em', daChot: false, tenKhoanThu: 'Phí dịch vụ' };
const NK = { id: 5, maNhanKhau: 'NK5', hoTen: 'An', ngaySinh: NGAY, gioiTinh: 'NAM', tenGioiTinh: 'Nam', hoId: 1, maHo: 'H1', maCanHo: 'A1', tuNgay: NGAY, denNgay: NGAY, thoiHan: '23/11/2026', tenLoai: 'Tạm trú' };
const NO = { id: 10, hoId: 1, maHo: 'H1', maCanHo: 'A1', nguoiDaiDien: 'An', tenKhoanThu: 'Phí', thang: 11, nam: 2026, hanNop: NGAY, soPhaiThu: 5, soDaThu: 0, soConThieu: 5, coTheNop: true, trangThai: 'DA_LAP' };
const LN = { id: 7, maHo: 'H1', maCanHo: 'A1', tenKhoanThu: 'Phí', thang: 11, nam: 2026, soTien: 5, nguoiThu: 'em', thoiDiem: GIO, trangThai: 'HOP_LE', coTheSuaHuy: true };
const DOT = { id: 40, tenDot: 'Đợt 1', tenKhoanThu: 'Quỹ', ngayBatDau: NGAY, ngayKetThuc: NGAY, nguoiMo: 'em' };
const TK = (id, tenDangNhap, vaiTro, tenVaiTro) => ({ id, tenDangNhap, hoTen: `Tên ${id}`, vaiTro, maVaiTro: vaiTro, tenVaiTro, hoatDong: true, trangThai: 'HOAT_DONG' });
const PHIEU = { maGiaoDich: 'NT-7', maHo: 'H1', maCanHo: 'A1', chuHo: 'An', noiDung: 'Phí', soTien: 5, soTienBangChu: 'năm', trangThai: 'HOP_LE', soLanIn: 0, thoiDiem: GIO };
const DUONG = [
  [/^\/api\/ho\/1\/tam-tru|tam-tru/, [NK]], [/^\/api\/ho\/1\/cu-tru/, {}],
  [/^\/api\/ho\/1$/, { ho: HO, dangO: [NK], lichSu: [{ id: 1, ngayHieuLuc: NGAY, tenLoai: 'Chuyển đến', maNhanKhau: 'NK5', hoTen: 'An' }] }],
  [/^\/api\/ho/, [HO]], [/^\/api\/can-ho/, [{ id: 1, maCanHo: 'A1', tang: 1, dienTich: 50 }]], [/^\/api\/nhan-khau/, [NK]],
  [/^\/api\/khoan-thu\/3/, { khoanThu: KT, dsKy: [KY], dsDot: [], bangGia: [{ tuThang: NGAY, donGia: 7000, nguoiDat: 'em' }] }],
  [/^\/api\/khoan-thu\/4/, { khoanThu: QKH, dsKy: [], dsDot: [DOT] }], [/^\/api\/khoan-thu/, [KT, QKH]],
  [/^\/api\/ky-thu/, { kyThu: KY, dsPhaiThu: [NO] }], [/dot-dang-mo/, [DOT]], [/dong-gop\/dot/, { dot: DOT, tong: 5, ds: [LN] }],
  [/^\/api\/xac-nhan/, PHIEU], [/^\/api\/nop-tien\/ho/, { phaiThu: [NO] }], [/^\/api\/nop-tien/, [LN]],
  [/^\/api\/cong-no/, { thang: 11, nam: 2026, homNay: NGAY, ds: [NO], tongConThieu: 5, soHo: 1, coKy: true, soChuaLapDuoc: 0, coTrangSau: false }],
  [/^\/api\/thong-bao-phi/, { hoId: 1, maHo: 'H1', maCanHo: 'A1', chuHo: 'An', thang: 11, nam: 2026, khoanBatBuoc: [{ ...NO, maKhoanThu: 'PDV', cachTinh: 'THEO_HO', tenCachTinh: 'Theo hộ', donGia: 5 }], noKyTruoc: [], dotTuNguyen: [DOT], tongConThieu: 5, tongConThieuBangChu: 'năm' }],
  [/tinh-hinh/, []], [/^\/api\/thong-ke/, { tu: NGAY, den: NGAY, tongCong: 5, soGiaoDich: 1, batBuoc: [], tuNguyen: [] }],
  [/^\/api\/tai-khoan/, [TK(1, 'admin', 'QUAN_TRI', 'Quản trị viên'), TK(2, 'em', 'THU_QUY', 'Thủ quỹ')]],
  [/^\/api\/vai-tro/, [{ id: 1, maVaiTro: 'QUAN_TRI', tenVaiTro: 'Quản trị viên', quyenChuoi: '*:rwe' }, { id: 2, maVaiTro: 'THU_QUY', tenVaiTro: 'Thủ quỹ', quyenChuoi: 'ho:r,lan_nop:rwe', phienBan: 0 }]],
  [/^\/api\/nhat-ky/, [{ id: 1, thoiDiem: GIO, nguoiThucHien: 'admin', hanhDong: 'SUA_VAI_TRO', doiTuong: 'THU_QUY', chiTiet: 'ho:r,lan_nop:rwe' }]],
  [/^\/api\/ca-nhan/, { tenDangNhap: 'admin', hoTen: 'Q', tenVaiTro: 'Quản trị viên' }],
];
const nghi = () => act(() => new Promise(x => setTimeout(x, 0)));
/** Mọi bảng CSDL đều đếm từ 1, nên hộ, kỳ, khoản… trùng số thứ tự là chuyện thường. Ở đây cho trùng hết. */
const trungSo = (x, i = 0) => (Array.isArray(x) ? x.map((y, j) => trungSo(y, j)) : x && typeof x === 'object'
  ? Object.fromEntries(Object.entries(x).map(([k, v]) => [k, k === 'id' || /Id$/.test(k) ? 3 + i : trungSo(v)])) : x);
const mo = async (duong, quyen = ['*:r', '*:w', '*:e'], doi = x => x) => {
  const nguoiDung = { tenDangNhap: 'admin', hoTen: 'Tên', tenVaiTro: 'Vai', quyen: quyen.map(q => `perm:${q}`) };
  vi.stubGlobal('fetch', vi.fn(async (u) => {
    u = String(u);
    if (u.startsWith('/api/auth/me')) return json({ nguoiDung, tongQuan: { soCanHo: 1, soHo: 1, soNhanKhau: 1 } });
    if (u.startsWith('/api/live')) return json({ ticket: 'v' });
    return json(doi(DUONG.find(([m]) => m.test(doi === trungSo ? u.replace(/\/ho\/3/, '/ho/1') : u))?.[1] ?? []));
  }));
  render(<MemoryRouter initialEntries={[duong]}><App /></MemoryRouter>);
  await screen.findByRole('heading', { level: 1 });
  await nghi(); await nghi();
};

beforeEach(() => { setToken('t'); vi.stubGlobal('EventSource', class { addEventListener() {} close() {} }); });
afterEach(() => { cleanup(); setToken(null); vi.unstubAllGlobals(); });

const TRANG = ['/', '/can-ho', '/ho', '/ho/1', '/tra-cuu', '/khoan-thu', '/nop-tien', '/cong-no', '/thong-ke', '/tai-khoan', '/vai-tro', '/nhat-ky', '/ca-nhan'];
/** Nút chỉ mở thêm nội dung, không ghi gì. */
const MO_THEM = /^(Thêm|Xem|Sửa|Phiếu thu|Giấy xác nhận|Bảng phải thu|Thông báo phí|Điều chỉnh|Ghi |Cấp lại|Đổi chủ hộ|Tách hộ|Nhập hộ|Đóng hộ|Lọc)/;

describe('Mọi trang, kể cả khi mở hết form và tab', () => {
  it.each(TRANG)('%s: không lộ mã yêu cầu, thuật ngữ máy, ngày kiểu máy', async (duong) => {
    await mo(duong);
    const xau = /US-?\d|AC-?\d|RBAC|[Aa]udit|undefined|null|NaN|Invalid|\[object|\d{4}-\d\d-\d\d|\.xlsx|\([A-Za-z ]*([Ll]ive|[Ll]og|[Ee]xport|[Ff]ilter)[A-Za-z ]*\)/;
    const soat = (luc) => {
      const chu = document.body.textContent + [...document.querySelectorAll('[placeholder],[title],[aria-label]')]
        .map(x => [x.placeholder, x.title, x.getAttribute('aria-label')].join(' ')).join(' ');
      expect(chu.match(xau)?.[0], `${duong} lúc ${luc}`).toBeUndefined();
    };
    soat('mới mở');
    const daBam = new Set();
    for (let vong = 0; vong < 3; vong++) {
      for (const nut of [...document.querySelectorAll('main button, .container button')]) {
        const ten = nut.textContent;
        if (!nut.isConnected || nut.disabled || daBam.has(ten) || !(nut.getAttribute('role') === 'tab' || MO_THEM.test(ten))) continue;
        daBam.add(ten);
        fireEvent.click(nut);
        await nghi(); await nghi();
        soat(`bấm "${ten}"`);
      }
    }
  });

  it.each(TRANG)('%s: mọi thứ trùng số thứ tự mà bấm qua lại vẫn không sót form cũ', async (duong) => {
    await mo(duong.replace('/ho/1', '/ho/3'), undefined, trungSo);
    for (let vong = 0; vong < 3; vong++) {
      for (const o of document.querySelectorAll('select')) {
        if (o.options[0]?.text === 'Chọn hộ' && o.options[1]) fireEvent.change(o, { target: { value: o.options[1].value } });
      }
      await nghi(); await nghi();
      for (const nut of [...document.querySelectorAll('.container button')]) {
        if (!nut.isConnected || nut.disabled || !(nut.getAttribute('role') === 'tab' || MO_THEM.test(nut.textContent))) continue;
        fireEvent.click(nut);
        await nghi();
        const khung = [...document.querySelectorAll('.khung-nhap')].map(k => k.textContent);
        expect(khung, `sau khi bấm "${nut.textContent}"`).toHaveLength(new Set(khung).size);
      }
    }
  });

  it.each(TRANG.filter(t => t !== '/ho/1' && t !== '/ca-nhan'))('%s: tên trang trùng tên mục đang chọn trong menu', async (duong) => {
    await mo(duong);
    const muc = document.querySelectorAll('nav a[aria-current="page"]');
    expect(muc).toHaveLength(1);
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(new RegExp(`^${muc[0].textContent}$`));
    expect(document.title).toBe(`${muc[0].textContent} | BlueMoon`);
  });
});

it('menu chỉ hiện mục được phép xem, nhóm trống thì ẩn cả tên nhóm', async () => {
  await mo('/', ['khoan_thu:r', 'lan_nop:r']);
  const nav = within(document.querySelector('nav'));
  expect([...document.querySelectorAll('nav a')].map(a => a.textContent)).toEqual(expect.arrayContaining(['Tổng quan', 'Khoản thu', 'Nộp tiền']));
  for (const ten of ['Quản trị', 'Cư dân', 'Vai trò', 'Công nợ', 'Thống kê']) expect(nav.queryByText(ten)).toBeNull();
});

it('tài khoản quản trị viên nằm bảng riêng, không lẫn với cán bộ', async () => {
  await mo('/tai-khoan');
  const bang = (ten) => screen.getByRole('heading', { name: ten }).closest('.card').querySelector('table');
  expect(bang('Quản trị viên')).toHaveTextContent('admin');
  expect(bang('Quản trị viên')).not.toHaveTextContent('Tên 2');
  expect(bang('Cán bộ')).toHaveTextContent('Tên 2');
  expect(bang('Cán bộ')).not.toHaveTextContent('admin');
});

it('đang gõ dở ở một tab, xem tab khác rồi quay lại thì chữ vẫn còn', async () => {
  await mo('/nop-tien');
  const tab = (t) => fireEvent.click(screen.getByRole('tab', { name: t }));
  tab('Đóng góp tự nguyện');
  fireEvent.change(screen.getByPlaceholderText('VD: 200.000'), { target: { value: '123' } });
  tab('Lịch sử nộp');
  expect(screen.getByPlaceholderText('VD: 200.000')).not.toBeVisible();
  tab('Đóng góp tự nguyện');
  expect(screen.getByPlaceholderText('VD: 200.000')).toHaveValue('123');
});

it('vai trò quản trị viên không sửa được; tick sửa thì tự tick xem, bấm Hủy thì trả lại như cũ', async () => {
  await mo('/vai-tro');
  expect(screen.getAllByRole('checkbox').every(o => o.checked && o.disabled)).toBe(true);
  expect(screen.queryByRole('button', { name: 'Lưu vai trò' })).toBeNull();
  fireEvent.click(screen.getByRole('button', { name: 'Thủ quỹ' }));
  const o = (ten) => screen.getByRole('checkbox', { name: ten });
  expect(o('Khoản thu: xem')).not.toBeChecked();
  fireEvent.click(o('Khoản thu: thêm, sửa'));
  expect(o('Khoản thu: xem')).toBeChecked();
  fireEvent.click(screen.getByRole('button', { name: 'Hủy' }));
  expect(o('Khoản thu: xem')).not.toBeChecked();
  expect(o('Phiếu thu: xem')).toBeChecked();
});
