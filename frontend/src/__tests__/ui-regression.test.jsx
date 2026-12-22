import React from 'react';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import CongNoPage from '../pages/CongNoPage.jsx';
import KhoanThuPage from '../pages/KhoanThuPage.jsx';
import NopTienPage from '../pages/NopTienPage.jsx';
import TaiKhoanPage from '../pages/TaiKhoanPage.jsx';
import ThongKePage from '../pages/ThongKePage.jsx';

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
      expect(screen.getByText(/2 hộ chưa lập được/i)).toBeInTheDocument();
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
    expect(screen.getByRole('button', { name: /Đăng ký tài khoản/i })).toBeDisabled();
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
      expect(screen.getByText(/Quỹ A — Đợt 1/)).toBeInTheDocument();
    });

    // Chọn hộ ở phần nộp tiền -> phải gọi ?chiPhaiThu=true
    const selects = screen.getAllByRole('combobox');
    fireEvent.change(selects[0], { target: { value: '10' } });
    await waitFor(() => {
      expect(apiFetch).toHaveBeenCalledWith('/api/nop-tien/ho/10?chiPhaiThu=true', expect.any(Object));
    });

    // Nhập số tiền đóng góp, rồi đổi đợt -> số tiền phải được reset sạch
    const soTienInput = screen.getByPlaceholderText('VD: 200.000');
    fireEvent.change(soTienInput, { target: { value: '500.000' } });
    expect(soTienInput.value).toBe('500.000');

    const dotSelect = selects[1];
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

    render(<CongNoPage liveTick={0} khoanThuTick={0} />);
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
    expect(screen.getByText('Lưu giao dịch nộp tiền')).toBeInTheDocument();
    chot = true;
    rerender(page(1));
    await screen.findByText('Đã chốt sổ');
    expect(screen.queryByText('Lưu giao dịch nộp tiền')).not.toBeInTheDocument();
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
    fireEvent.click(await screen.findByText('Xem kỳ / đợt'));
    fireEvent.click(await screen.findByText('Danh sách đóng góp'));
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

  it('TaiKhoanPage gửi phiên bản vai trò lúc mở form, không lấy bản mới tải sau đó', async () => {
    let phienBan = 4;
    apiFetch.mockImplementation(async url => (url === '/api/vai-tro'
      ? [{ id: 7, maVaiTro: 'KIEM_TOAN', tenVaiTro: 'Kiểm toán', quyenChuoi: 'ho:r', phienBan }] : []));
    const page = tick => <TaiKhoanPage currentUser="admin" coQuyenVaiTro={true} liveTick={tick} />;
    const { rerender } = render(page(0));
    fireEvent.click(await screen.findByRole('button', { name: 'Sửa quyền' }));
    phienBan = 5;
    rerender(page(1));
    await waitFor(() => expect(apiFetch.mock.calls.filter(([url]) => url === '/api/vai-tro')).toHaveLength(2));
    fireEvent.click(screen.getByRole('button', { name: 'Lưu vai trò' }));
    await waitFor(() => expect(apiFetch.mock.calls.some(([url]) => url === '/api/vai-tro/7')).toBe(true));
    const [, goi] = apiFetch.mock.calls.find(([url]) => url === '/api/vai-tro/7');
    expect(JSON.parse(goi.body)).toEqual({ tenVaiTro: 'Kiểm toán', quyenChuoi: 'ho:r', phienBan: 4 });
  });
});
