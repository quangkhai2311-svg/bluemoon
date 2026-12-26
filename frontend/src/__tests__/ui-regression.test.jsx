import React from 'react';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import CongNoPage from '../pages/CongNoPage.jsx';
import HoDetailPage from '../pages/HoDetailPage.jsx';
import KhoanThuPage from '../pages/KhoanThuPage.jsx';
import NopTienPage from '../pages/NopTienPage.jsx';
import TaiKhoanPage from '../pages/TaiKhoanPage.jsx';
import ThongKePage from '../pages/ThongKePage.jsx';
import VaiTroPage from '../pages/VaiTroPage.jsx';

vi.mock('../api.js', () => ({
  apiFetch: vi.fn(),
  apiDownload: vi.fn(),
  formatTien: (n) => `${Number(n || 0).toLocaleString('vi-VN')} đ`,
}));

import { apiFetch } from '../api.js';

describe('UI Regression Suite (CongNo, TaiKhoan, KhoanThu, NopTien, ThongKe)', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('CongNoPage: hiển thị cảnh báo khi có hộ CHUA_LAP_DUOC và ds rỗng (không báo xanh sai)', async () => {
    apiFetch.mockImplementation(async (url) => {
      if (url.startsWith('/api/khoan-thu')) return [];
      if (url.startsWith('/api/cong-no')) {
        return { thang: 12, nam: 2026, ds: [], tongConThieu: 0, soHo: 0, coKy: true, soChuaLapDuoc: 2, coTrangSau: false };
      }
      return [];
    });

    render(<CongNoPage liveTick={0} khoanThuTick={0} />);

    await waitFor(() => {
      expect(screen.getByText('Chưa lập được').parentElement).toHaveTextContent('2 hộ');
      expect(screen.getByText(/hộ chưa lập được khoản thu/i)).toBeInTheDocument();
    });
    expect(screen.queryByText(/Không có hộ nào còn thiếu trong kỳ/i)).not.toBeInTheDocument();
  });

  it('CongNoPage: không hiện nút Trang sau khi coTrangSau=false dù đủ 100 dòng', async () => {
    const rows = Array.from({ length: 100 }, (_, i) => ({
      id: i + 1, maHo: `H${i + 1}`, nguoiDaiDien: `Chủ ${i + 1}`, maCanHo: `A${i + 1}`,
      tenKhoanThu: 'Phí dịch vụ', soPhaiThu: 100000, soDaThu: 0, soConThieu: 100000,
    }));
    apiFetch.mockImplementation(async (url) => {
      if (url.startsWith('/api/khoan-thu')) return [];
      if (url.startsWith('/api/cong-no')) {
        return { thang: 12, nam: 2026, ds: rows, tongConThieu: 10000000, soHo: 100, coKy: true, soChuaLapDuoc: 0, coTrangSau: false };
      }
      return [];
    });

    render(<CongNoPage liveTick={0} khoanThuTick={0} />);

    await waitFor(() => {
      expect(screen.getByText('H1')).toBeInTheDocument();
    });
    expect(screen.queryByRole('button', { name: /Trang sau/i })).not.toBeInTheDocument();
  });

  it.each([
    ['CongNoPage', () => import('../pages/CongNoPage.jsx')],
    ['ThongKePage', () => import('../pages/ThongKePage.jsx')],
  ])('%s: chỉ người có quyền xuất mới thấy nút Xuất Excel', async (_ten, nap) => {
    apiFetch.mockImplementation(async (url) => (/khoan-thu|tinh-hinh/.test(url) ? [] : {
      thang: 12, nam: 2026, ds: [], tongConThieu: 0, soHo: 0, coKy: true, soChuaLapDuoc: 0, coTrangSau: false,
      tu: '2026-12-01', den: '2026-12-26', tongCong: 0, soGiaoDich: 0, batBuoc: [], tuNguyen: [],
    }));
    const { default: Trang } = await nap();
    const { unmount } = render(<Trang liveTick={0} khoanThuTick={0} coQuyenXuat={true} />);
    expect(await screen.findByRole('button', { name: /Xuất Excel/i })).toBeInTheDocument();
    unmount();
    render(<Trang liveTick={0} khoanThuTick={0} coQuyenXuat={false} />);
    await screen.findByRole('heading', { name: /^(Kỳ 12\/2026|Thực thu từ)/ });
    expect(screen.queryByRole('button', { name: /Xuất Excel/i })).not.toBeInTheDocument();
  });

  it('TaiKhoanPage: khóa nút Đăng ký khi API /api/vai-tro thất bại (không gán nhầm CAN_BO_CU_DAN)', async () => {
    apiFetch.mockImplementation(async (url) => {
      if (url.startsWith('/api/tai-khoan')) return [];
      if (url.startsWith('/api/vai-tro')) throw new Error('Lỗi kết nối vai trò');
      return [];
    });

    render(<TaiKhoanPage currentUser="admin" coQuyenVaiTro={true} liveTick={0} />);

    await waitFor(() => {
      expect(screen.getByText(/Không tải được danh sách vai trò/i)).toBeInTheDocument();
    });
    fireEvent.click(screen.getByRole('button', { name: 'Thêm tài khoản' }));
    expect(screen.getByRole('button', { name: 'Lưu tài khoản' })).toBeDisabled();
  });

  it('NopTienPage: gọi ?chiPhaiThu=true khi chọn hộ và reset form đóng góp khi đổi đợt', async () => {
    apiFetch.mockImplementation(async (url) => {
      if (url.startsWith('/api/nop-tien/ho/')) return { phaiThu: [], lanNop: [], dongGop: [] };
      if (url.startsWith('/api/nop-tien')) return [];
      if (url.startsWith('/api/dong-gop/dot-dang-mo')) {
        return [
          { id: 1, tenKhoanThu: 'Quỹ A', tenDot: 'Đợt 1', ngayKetThuc: '2026-12-31' },
          { id: 2, tenKhoanThu: 'Quỹ B', tenDot: 'Đợt 2', ngayKetThuc: '2026-12-31' },
        ];
      }
      if (url.startsWith('/api/ho')) {
        return [{ id: 10, maHo: 'H001', maCanHo: 'A101', nguoiDaiDien: 'Nguyễn An' }];
      }
      return [];
    });

    render(<NopTienPage coQuyenDongGop={true} coQuyenGhi={true} liveTick={0} hoTick={0} dotTick={0} />);

    await waitFor(() => {
      expect(screen.getByText(/Quỹ A, Đợt 1/)).toBeInTheDocument();
    });

    // Chọn hộ ở phần nộp tiền -> phải gọi ?chiPhaiThu=true
    const selects = screen.getAllByRole('combobox');
    fireEvent.change(selects[0], { target: { value: '10' } });
    await waitFor(() => {
      expect(apiFetch).toHaveBeenCalledWith('/api/nop-tien/ho/10?chiPhaiThu=true', expect.any(Object));
    });

    // Nhập số tiền đóng góp, rồi đổi đợt -> số tiền phải được reset sạch
    fireEvent.click(await screen.findByRole('tab', { name: 'Đóng góp tự nguyện' }));
    const soTienInput = screen.getByPlaceholderText('VD: 200.000');
    fireEvent.change(soTienInput, { target: { value: '500.000' } });
    expect(soTienInput.value).toBe('500.000');

    const dotSelect = screen.getAllByRole('combobox')[0];
    expect(dotSelect).toHaveTextContent('Quỹ B');
    fireEvent.change(dotSelect, { target: { value: '2' } });
    expect(soTienInput.value).toBe('');
  });

  it('ThongKePage: dùng ngày giờ địa phương và không áp dụng bộ lọc đang gõ khi Live update đến', async () => {
    apiFetch.mockResolvedValue({
      tongBatBuoc: 0, tongTuNguyen: 0, tongCong: 0, soGiaoDich: 0, batBuoc: [], tuNguyen: [],
    });

    const { rerender } = render(<ThongKePage liveTick={0} />);

    await waitFor(() => expect(apiFetch).toHaveBeenCalledTimes(1));
    const firstUrl = apiFetch.mock.calls[0][0];

    // Gõ ngày mới nhưng CHƯA bấm "Xem thống kê"
    const dateInputs = document.querySelectorAll('input[type="date"]');
    fireEvent.change(dateInputs[0], { target: { value: '2025-01-01' } });

    // Nhận Live update -> vẫn phải gọi đúng khoảng ngày cũ đã xác nhận
    rerender(<ThongKePage liveTick={1} />);
    await waitFor(() => expect(apiFetch).toHaveBeenCalledTimes(2));
    expect(apiFetch.mock.calls[1][0]).toBe(firstUrl);
  });

  it('CongNoPage: bấm Thông báo phí hiển thị phiếu thông báo và có nút Xuất Excel', async () => {
    apiFetch.mockImplementation(async (url) => {
      if (url.startsWith('/api/khoan-thu')) return [];
      if (url.startsWith('/api/cong-no')) {
        return {
          thang: 12, nam: 2026, soHo: 1, tongConThieu: 500000, coKy: true, soChuaLapDuoc: 0, coTrangSau: false,
          soHoQuaHan: 1, tongQuaHan: 500000,
          ds: [{
            id: 1, hoId: 9, maHo: 'H009', nguoiDaiDien: 'Nguyễn Văn C', maCanHo: 'A901',
            tenKhoanThu: 'Phí dịch vụ', hanNop: '2020-01-01', soPhaiThu: 500000, soDaThu: 0, soConThieu: 500000,
          }],
        };
      }
      if (url.startsWith('/api/thong-bao-phi/ho/9')) {
        return {
          hoId: 9, maHo: 'H009', maCanHo: 'A901', chuHo: 'Nguyễn Văn C', thang: 12, nam: 2026,
          khoanBatBuoc: [], tongPhaiThu: 500000, tongDaThu: 0, tongConThieu: 500000,
          tongConThieuBangChu: 'Năm trăm nghìn đồng', dotTuNguyen: [],
        };
      }
      return [];
    });

    render(<CongNoPage coQuyenXuat={true} liveTick={0} khoanThuTick={0} />);
    await waitFor(() => expect(screen.getByText('H009')).toBeInTheDocument());
    expect(screen.getByRole('button', { name: /Xuất Excel/i })).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /Thông báo phí/i }));
    await waitFor(() => {
      expect(screen.getByText(/Phiếu thông báo phí kỳ 12\/2026/i)).toBeInTheDocument();
      expect(screen.getByText(/Năm trăm nghìn đồng/i)).toBeInTheDocument();
    });
  });

  it('NopTienPage: hiển thị nút Điều chỉnh & Hủy cho phiếu hợp lệ và ẩn với phiếu đã hủy', async () => {
    apiFetch.mockImplementation(async (url) => {
      if (url.startsWith('/api/nop-tien')) {
        return [
          { id: 1, maHo: 'H01', maCanHo: 'A1', tenKhoanThu: 'DV', thang: 12, nam: 2026, soTien: 100000, nguoiThu: 'admin', thoiDiem: '2026-12-20', tenHinhThuc: 'Tiền mặt', trangThai: 'HOP_LE', coTheSuaHuy: true },
          { id: 2, maHo: 'H02', maCanHo: 'A2', tenKhoanThu: 'DV', thang: 12, nam: 2026, soTien: 200000, nguoiThu: 'admin', thoiDiem: '2026-12-20', tenHinhThuc: 'Chuyển khoản', trangThai: 'DA_HUY', lyDoHuy: 'Gõ nhầm' },
        ];
      }
      if (url.startsWith('/api/dong-gop/dot-dang-mo')) return [];
      if (url.startsWith('/api/ho')) return [];
      return [];
    });

    render(<NopTienPage coQuyenDongGop={true} coQuyenGhi={true} liveTick={0} hoTick={0} dotTick={0} />);
    await waitFor(() => expect(screen.getByText('H01')).toBeInTheDocument());
    fireEvent.click(await screen.findByRole('tab', { name: 'Lịch sử nộp' }));
    expect(screen.getAllByRole('button', { name: /^Điều chỉnh$/i })).toHaveLength(1);
    expect(screen.getAllByRole('button', { name: /^Hủy$/i })).toHaveLength(1);
    expect(screen.getByText('Đã hủy')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /^Hủy$/i })).toBeEnabled();
  });

  it('NopTienPage dùng quyết định từ máy chủ cho cả người lập, ngày lập và kỳ đã chốt', async () => {
    const phieu = (id, lyDoKhongSuaHuy) => ({
      id, maHo: `H0${id}`, maCanHo: 'A1', tenKhoanThu: 'DV', thang: 12, nam: 2026,
      soTien: 100000, nguoiThu: 'thuquy', thoiDiem: '2020-01-01T09:00:00', trangThai: 'HOP_LE',
      coTheSuaHuy: !lyDoKhongSuaHuy, lyDoKhongSuaHuy,
    });
    apiFetch.mockImplementation(async (url) => (url.startsWith('/api/nop-tien')
      ? [phieu(1, null), phieu(2, 'Chỉ người lập phiếu'), phieu(3, 'Phiếu ngày trước'), phieu(4, 'Kỳ đã chốt sổ')]
      : []));

    render(<NopTienPage coQuyenGhi={true} liveTick={0} hoTick={0} dotTick={0} />);
    await waitFor(() => expect(screen.getByText('H01')).toBeInTheDocument());
    fireEvent.click(await screen.findByRole('tab', { name: 'Lịch sử nộp' }));
    for (const ten of [/^Điều chỉnh$/i, /^Hủy$/i]) {
      expect(screen.getAllByRole('button', { name: ten }).map((b) => b.disabled)).toEqual([false, true, true, true]);
    }
    expect(screen.getAllByTitle(/người lập phiếu/)).toHaveLength(2);
    expect(screen.getAllByTitle(/ngày trước/)).toHaveLength(2);
    expect(screen.getAllByTitle(/chốt sổ/)).toHaveLength(2);
  });

  it('NopTienPage đóng form ghi nộp khi kỳ vừa được chốt', async () => {
    let chot = false;
    apiFetch.mockImplementation(async url => {
      if (url.startsWith('/api/ho')) return [{ id: 10, maHo: 'H01', maCanHo: 'A1', nguoiDaiDien: 'An' }];
      if (url.startsWith('/api/nop-tien/ho/')) return { phaiThu: [{
        id: 5, hoId: 10, tenKhoanThu: 'Dịch vụ', thang: 12, nam: 2026, trangThai: 'DA_LAP',
        soPhaiThu: 100000, soDaThu: 0, soConThieu: 100000, kyDaChot: chot, coTheNop: !chot, nguoiDaiDien: 'An',
      }] };
      return [];
    });
    const page = tick => <NopTienPage coQuyenGhi={true} liveTick={tick} hoTick={0} dotTick={0} />;
    const { rerender } = render(page(0));
    await screen.findByRole('option', { name: /H01/ });
    fireEvent.change(screen.getByRole('combobox'), { target: { value: '10' } });
    fireEvent.click(await screen.findByRole('button', { name: 'Ghi nộp' }));
    expect(screen.getByText('Lưu lần nộp')).toBeInTheDocument();
    chot = true;
    rerender(page(1));
    await screen.findByText('Đã chốt sổ');
    expect(screen.queryByText('Lưu lần nộp')).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Ghi nộp' })).not.toBeInTheDocument();
  });

  it('KhoanThuPage cập nhật quyền hủy khi nhận thay đổi của đợt đóng góp', async () => {
    const khoanThu = { id: 1, maKhoanThu: 'Q', tenKhoanThu: 'Quỹ', loai: 'TU_NGUYEN' };
    const dot = { id: 2, tenDot: 'Đợt một' };
    let choPhep = false;
    apiFetch.mockImplementation(async url => {
      if (url === '/api/khoan-thu') return [khoanThu];
      if (url === '/api/khoan-thu/1') return { khoanThu, dsDot: [dot] };
      if (url === '/api/dong-gop/dot/2') return {
        dot, tong: 1000, ds: [{
          id: 3, maHo: 'H01', soTien: 1000, trangThai: 'HOP_LE', coTheSuaHuy: choPhep,
          lyDoKhongSuaHuy: choPhep ? null : 'Chỉ người lập phiếu',
        }],
      };
      return [];
    });
    const page = tick => <KhoanThuPage coQuyenDongGop={true} liveTick={tick} />;
    const { rerender } = render(page(0));
    fireEvent.click(await screen.findByText(/^Xem (kỳ thu|đợt)$/));
    fireEvent.click(await screen.findByText('Xem phiếu'));
    expect(await screen.findByTitle('Chỉ người lập phiếu')).toBeDisabled();
    choPhep = true;
    rerender(page(1));
    await waitFor(() => expect(screen.getByRole('button', { name: 'Hủy' })).toBeEnabled());
  });

  describe('NopTienPage: form Hủy khi danh sách phiếu thay đổi', () => {
    const phieu = (id, them = {}) => ({
      id, maHo: `H${id}`, maCanHo: 'A', chuHo: 'An', soTien: 1000, thoiDiem: '2026-12-22 10:00',
      trangThai: 'HOP_LE', hinhThuc: 'TIEN_MAT', coTheSuaHuy: true, ...them,
    });

    async function dangNhapLyDoThiDanhSachDoi(dsSau) {
      let ds = [phieu(1)];
      apiFetch.mockImplementation(async url => (url.startsWith('/api/nop-tien') ? ds : []));
      const page = tick => <NopTienPage coQuyenGhi={true} liveTick={tick} hoTick={0} dotTick={0} />;
      const { rerender } = render(page(0));
      fireEvent.click(await screen.findByRole('tab', { name: 'Lịch sử nộp' }));
      fireEvent.click(await screen.findByRole('button', { name: 'Hủy' }));
      expect(screen.getByRole('heading', { name: /Hủy phiếu thu/ })).toBeInTheDocument();
      ds = dsSau;
      rerender(page(1));
    }

    it('vẫn giữ form khi phiếu bị đẩy sang trang khác', async () => {
      await dangNhapLyDoThiDanhSachDoi(Array.from({ length: 100 }, (_, i) => phieu(i + 100)));
      await screen.findByText('H100');
      expect(screen.getByRole('heading', { name: /Hủy phiếu thu/ })).toBeInTheDocument();
    });

    it('đóng form khi máy chủ báo không được sửa nữa', async () => {
      await dangNhapLyDoThiDanhSachDoi([phieu(1, { coTheSuaHuy: false, lyDoKhongSuaHuy: 'Đã chốt sổ' })]);
      await screen.findAllByTitle('Đã chốt sổ');
      expect(screen.queryByRole('heading', { name: /Hủy phiếu thu/ })).not.toBeInTheDocument();
    });
  });

  it('VaiTroPage gửi phiên bản vai trò lúc bắt đầu sửa, không lấy bản mới tải sau đó', async () => {
    let phienBan = 4;
    apiFetch.mockImplementation(async url => (url === '/api/vai-tro'
      ? [{ id: 7, maVaiTro: 'KIEM_TOAN', tenVaiTro: 'Kiểm toán', quyenChuoi: 'ho:r', phienBan }] : []));
    const page = tick => <VaiTroPage coQuyenSua liveTick={tick} />;
    const { rerender } = render(page(0));
    fireEvent.change(await screen.findByLabelText('Tên vai trò *'), { target: { value: 'Kiểm toán mới' } });
    phienBan = 5;
    rerender(page(1));
    await waitFor(() => expect(apiFetch.mock.calls.filter(([url]) => url === '/api/vai-tro')).toHaveLength(2));
    fireEvent.click(screen.getByRole('button', { name: 'Lưu vai trò' }));
    await waitFor(() => expect(apiFetch.mock.calls.some(([url]) => url === '/api/vai-tro/7')).toBe(true));
    const [, goi] = apiFetch.mock.calls.find(([url]) => url === '/api/vai-tro/7');
    expect(JSON.parse(goi.body)).toEqual({ tenVaiTro: 'Kiểm toán mới', quyenChuoi: 'ho:r', phienBan: 4 });
  });

  describe('HoDetailPage: biến động cấp hộ', () => {
    const nk = (id, hoTen, quanHeChuHo) => ({ id, maNhanKhau: `NK${id}`, hoTen, quanHeChuHo, ngaySinh: '2000-01-01' });
    const ba = [nk(1, 'An', 'Chủ hộ'), nk(2, 'Bình', 'Vợ'), nk(3, 'Châu', 'Con')];

    function moTrang(ho, dangO = ba, cuTru = {}) {
      const hienTai = { ho: { id: 9, maHo: 'H9', maCanHo: 'A9', canHoId: 90, nguoiDaiDien: 'An', phienBan: 4, ...ho }, dangO, lichSu: [] };
      apiFetch.mockImplementation(async (url) => {
        if (url === '/api/ho/9') return structuredClone(hienTai);
        if (url.startsWith('/api/can-ho')) return [{ id: 90, maCanHo: 'A9' }, { id: 91, maCanHo: 'B1' }];
        if (url.endsWith('/cu-tru')) {
          if (!cuTru) throw new Error('Lỗi');
          return cuTru;
        }
        return url.endsWith('/tam-tru') ? [] : { maHo: 'H10', maCanHo: 'B1', nguoiDaiDien: 'Bình' };
      });
      const page = tick => (
        <MemoryRouter initialEntries={['/ho/9']}>
          <Routes><Route path="/ho/:id" element={<HoDetailPage coQuyenSua coQuyenTamTruDoc coQuyenTamTruGhi liveTick={tick} />} /></Routes>
        </MemoryRouter>
      );
      const { rerender } = render(page(0));
      return { hienTai, taiLai: () => rerender(page(1)) };
    }
    const daGui = async (url) => {
      await waitFor(() => expect(apiFetch.mock.calls.some(([u]) => u === url)).toBe(true));
      return JSON.parse(apiFetch.mock.calls.find(([u]) => u === url)[1].body);
    };

    it('hiện cư trú của từng người; không đọc được thì không bịa ra "Thường trú"', async () => {
      moTrang({}, ba, { 2: 'Hết hạn tạm trú từ 01/06/2027' });
      const cot = (await screen.findByText('Cư trú')).cellIndex;
      const o = ten => screen.getAllByText(ten).map(x => x.closest('tr')).find(Boolean).cells[cot].textContent;
      expect(o('Bình')).toBe('Hết hạn tạm trú từ 01/06/2027');
      expect(o('Châu')).toBe('Thường trú');
      cleanup();
      moTrang({}, ba, null);
      await screen.findByText(/Nhân khẩu đang ở/);
      expect(screen.queryByText('Cư trú')).toBeNull();
    });

    it('đổi chủ hộ gửi quan hệ mới của mọi người còn lại và phiên bản lúc mở form', async () => {
      const { hienTai, taiLai } = moTrang({ chuHoId: 1 });
      fireEvent.click(await screen.findByRole('button', { name: 'Đổi chủ hộ' }));
      fireEvent.change(screen.getByLabelText('Chủ hộ mới *'), { target: { value: '2' } });
      const chau = screen.getByLabelText('Quan hệ của Châu với chủ hộ mới');
      expect(chau).toHaveValue('');
      fireEvent.change(chau, { target: { value: 'Con' } });
      hienTai.ho.phienBan = 5;
      hienTai.ho.soDienThoai = '0912';
      taiLai();
      await screen.findByText(/0912/);
      fireEvent.click(screen.getByRole('button', { name: 'Lưu chủ hộ' }));
      expect(await daGui('/api/ho/9/chu-ho')).toEqual({
        nhanKhauId: 2, phienBan: 4, thanhVien: [{ nhanKhauId: 1, quanHe: '' }, { nhanKhauId: 3, quanHe: 'Con' }],
      });
    });

    it('gắn đúng người đại diện sẵn có thì giữ quan hệ cũ', async () => {
      moTrang({ chuHoId: null });
      fireEvent.click(await screen.findByRole('button', { name: 'Chọn chủ hộ' }));
      fireEvent.change(screen.getByLabelText('Chủ hộ mới *'), { target: { value: '1' } });
      expect(screen.getByLabelText('Quan hệ của Bình với chủ hộ mới')).toHaveValue('Vợ');
    });

    it('tách hộ không cho chọn chủ hộ cũ hay căn đang ở', async () => {
      moTrang({ chuHoId: 1 });
      fireEvent.click(await screen.findByRole('button', { name: 'Tách hộ' }));
      expect(screen.getByLabelText('Tách An')).toBeDisabled();
      await screen.findByRole('option', { name: /B1/ });
      expect(screen.queryByRole('option', { name: /A9/ })).not.toBeInTheDocument();
      fireEvent.click(screen.getByLabelText('Tách Bình'));
      fireEvent.click(screen.getByLabelText('Bình làm chủ hộ mới'));
      fireEvent.change(screen.getByLabelText('Mã hộ mới *'), { target: { value: 'H10' } });
      fireEvent.change(screen.getByLabelText(/Căn hộ mới/), { target: { value: '91' } });
      fireEvent.change(screen.getByLabelText('Ngày tách *'), { target: { value: '2026-12-22' } });
      fireEvent.click(screen.getByRole('button', { name: 'Xác nhận tách hộ' }));
      expect(await daGui('/api/ho/9/tach')).toEqual({
        maHo: 'H10', canHoId: 91, soDienThoai: '', ngayTach: '2026-12-22', chuHoId: 2, phienBan: 4,
        thanhVien: [{ nhanKhauId: 2, quanHe: '' }],
      });
    });

    it('nhập hộ chỉ cho chọn hộ khác đang có chủ hộ và gửi quan hệ của mọi người', async () => {
      moTrang({ chuHoId: 1 });
      const macDinh = apiFetch.getMockImplementation();
      apiFetch.mockImplementation(async (url, ...con) => (url.startsWith('/api/ho?') ? [
        { id: 9, maHo: 'H9', chuHoId: 1 }, { id: 10, maHo: 'H10', chuHoId: 7 },
        { id: 11, maHo: 'H11', chuHoId: null }, { id: 12, maHo: 'H12', ngayDong: '2026-01-01' },
      ] : macDinh(url, ...con)));
      fireEvent.click(await screen.findByRole('button', { name: 'Nhập hộ' }));
      await screen.findByRole('option', { name: /H10/ });
      for (const ma of [/H9/, /H11/, /H12/]) expect(screen.queryByRole('option', { name: ma })).not.toBeInTheDocument();
      fireEvent.change(screen.getByLabelText('Hộ nhận'), { target: { value: '10' } });
      fireEvent.change(screen.getByLabelText('Ngày nhập *'), { target: { value: '2026-12-22' } });
      fireEvent.change(screen.getByLabelText('Quan hệ của An với chủ hộ mới'), { target: { value: 'Anh' } });
      fireEvent.click(screen.getByRole('button', { name: 'Xác nhận nhập hộ' }));
      expect(await daGui('/api/ho/9/nhap')).toEqual({
        hoDichId: 10, ngayNhap: '2026-12-22', phienBan: 4,
        thanhVien: [{ nhanKhauId: 1, quanHe: 'Anh' }, { nhanKhauId: 2, quanHe: '' }, { nhanKhauId: 3, quanHe: '' }],
      });
    });

    it('hộ đã đóng chỉ còn xem', async () => {
      moTrang({ chuHoId: null, ngayDong: '2026-12-20' }, []);
      expect(await screen.findByText('20/12/2026')).toBeInTheDocument();
      for (const ten of ['Chọn chủ hộ', 'Tách hộ', 'Nhập hộ', 'Đóng hộ', 'Lưu nhân khẩu']) {
        expect(screen.queryByRole('button', { name: ten })).not.toBeInTheDocument();
      }
    });
  });

  const kyDangMo = { id: 7, thang: 11, nam: 2026, donGia: 7000, daChot: false, hanNop: null };
  const khoanThu = { id: 3, maKhoanThu: 'PDV', tenKhoanThu: 'Phí dịch vụ', loai: 'BAT_BUOC', tenLoai: 'Bắt buộc', donGia: 8000, ngungApDung: false };
  const phaiThu = {
    id: 21, maHo: 'H001', maCanHo: 'A1', nguoiDaiDien: 'An', soPhaiThu: 300000, soDaThu: 0, soConThieu: 300000,
    trangThai: 'DA_LAP', soTinhBanDau: 500000, lyDoDieuChinh: 'Miễn giảm',
  };
  const apiKhoanThu = async (url, opt) => {
    if (url === '/api/khoan-thu') return [khoanThu];
    if (url === '/api/khoan-thu/3') {
      return { khoanThu, dsKy: [kyDangMo], dsDot: [], bangGia: [{ tuThang: '2026-11-01', donGia: 8000, nguoiDat: 'canbo' }, { tuThang: null, donGia: 7000, nguoiDat: 'admin' }] };
    }
    if (url.startsWith('/api/khoan-thu/3/xem-truoc')) {
      return { thang: 12, nam: 2026, donGia: 8000, soHoLapDuoc: 10, soHoThieuDienTich: 1, canThieuDienTich: ['B9'], tongDuKien: 5000000, kyTruoc: null, daLap: false };
    }
    if (url.startsWith('/api/ky-thu/7')) return { kyThu: kyDangMo, dsPhaiThu: [phaiThu], coTrangSau: false };
    if (opt?.method === 'POST') return null;
    return [];
  };

  it('KhoanThuPage: xem lịch sử giá, xem trước kỳ và điều chỉnh số phải thu của một hộ', async () => {
    apiFetch.mockImplementation(apiKhoanThu);
    render(<KhoanThuPage coQuyenSua coQuyenPhaiThu liveTick={0} />);
    fireEvent.click(await screen.findByRole('button', { name: /^Xem (kỳ thu|đợt)$/ }));
    expect((await screen.findAllByText('Tháng 11/2026')).length).toBe(2);
    expect(screen.getByText('Ban đầu')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Xem trước' }));
    expect(await screen.findByText(/thiếu diện tích: B9/)).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /Bảng phải thu/i }));
    expect(await screen.findByText(/Ban đầu 500\.000 đ\. Miễn giảm/)).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Điều chỉnh' }));
    fireEvent.change(screen.getByLabelText(/Số phải thu mới/), { target: { value: '0' } });
    fireEvent.change(screen.getByLabelText(/Lý do/), { target: { value: 'Miễn hết' } });
    fireEvent.click(screen.getByRole('button', { name: 'Lưu điều chỉnh' }));
    await waitFor(() => expect(apiFetch).toHaveBeenCalledWith('/api/phai-thu/21/dieu-chinh',
      { method: 'POST', body: JSON.stringify({ soPhaiThuMoi: '0', lyDo: 'Miễn hết' }) }));
  });

  it('KhoanThuPage: thiếu quyền ghi khoản phải thu thì không có nút hủy kỳ, điều chỉnh', async () => {
    apiFetch.mockImplementation(apiKhoanThu);
    render(<KhoanThuPage liveTick={0} />);
    fireEvent.click(await screen.findByRole('button', { name: /^Xem (kỳ thu|đợt)$/ }));
    fireEvent.click(await screen.findByRole('button', { name: /Bảng phải thu/i }));
    expect(await screen.findByText(/Miễn giảm/)).toBeInTheDocument();
    for (const ten of ['Hủy kỳ', 'Điều chỉnh', 'Lưu đơn giá', 'Ngừng áp dụng']) {
      expect(screen.queryByRole('button', { name: ten })).not.toBeInTheDocument();
    }
  });

  it('ThongKePage: chỉ người có quyền mới tải tình hình thu, tỷ lệ trống khi không có gì để thu', async () => {
    apiFetch.mockImplementation(async (url) => {
      if (url.startsWith('/api/thong-ke/tinh-hinh')) {
        return [{ kyThuId: 1, thang: 9, nam: 2026, tenKhoanThu: 'Phí A', soHo: 3, soHoNopDu: 1, soHoChuaLap: 1, phaiThu: 0, daThu: 0, conThieu: 0, tyLe: null }];
      }
      return { batBuoc: [], tuNguyen: [], tongCong: 0 };
    });
    const { unmount } = render(<ThongKePage liveTick={0} />);
    await waitFor(() => expect(apiFetch).toHaveBeenCalled());
    expect(apiFetch.mock.calls.some(([u]) => u.includes('tinh-hinh'))).toBe(false);
    unmount();
    render(<ThongKePage coQuyenTinhHinh liveTick={0} />);
    expect(await screen.findByText('Phí A')).toBeInTheDocument();
    expect(screen.getByText('1 chưa lập được')).toBeInTheDocument();
    expect(screen.getByText('—')).toBeInTheDocument();
  });
});
