import React from 'react';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import CongNoPage from '../pages/CongNoPage.jsx';
import NopTienPage from '../pages/NopTienPage.jsx';
import TaiKhoanPage from '../pages/TaiKhoanPage.jsx';
import ThongKePage from '../pages/ThongKePage.jsx';

vi.mock('../api.js', () => ({
  apiFetch: vi.fn(),
  apiDownload: vi.fn(),
  formatTien: (n) => `${Number(n || 0).toLocaleString('vi-VN')} đ`,
}));

import { apiFetch } from '../api.js';

describe('UI Regression Suite (CongNo, TaiKhoan, NopTien, ThongKe)', () => {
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

    render(<NopTienPage coQuyenGhi={true} liveTick={0} hoTick={0} dotTick={0} />);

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
          { id: 1, maHo: 'H01', maCanHo: 'A1', tenKhoanThu: 'DV', thang: 12, nam: 2026, soTien: 100000, nguoiThu: 'admin', thoiDiem: '2026-12-20', tenHinhThuc: 'Tiền mặt', trangThai: 'HOP_LE' },
          { id: 2, maHo: 'H02', maCanHo: 'A2', tenKhoanThu: 'DV', thang: 12, nam: 2026, soTien: 200000, nguoiThu: 'admin', thoiDiem: '2026-12-20', tenHinhThuc: 'Chuyển khoản', trangThai: 'DA_HUY', lyDoHuy: 'Gõ nhầm' },
        ];
      }
      if (url.startsWith('/api/dong-gop/dot-dang-mo')) return [];
      if (url.startsWith('/api/ho')) return [];
      return [];
    });

    render(<NopTienPage coQuyenGhi={true} liveTick={0} hoTick={0} dotTick={0} />);
    await waitFor(() => expect(screen.getByText('H01')).toBeInTheDocument());
    expect(screen.getAllByRole('button', { name: /^Điều chỉnh$/i })).toHaveLength(1);
    expect(screen.getAllByRole('button', { name: /^Hủy$/i })).toHaveLength(1);
    expect(screen.getByText('Đã hủy')).toBeInTheDocument();
  });
});
