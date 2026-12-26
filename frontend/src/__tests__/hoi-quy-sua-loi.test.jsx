import React from 'react';
import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { getToken, setToken } from '../api.js';
import ChonHo from '../ChonHo.jsx';
import CaNhanPage from '../pages/CaNhanPage.jsx';
import CongNoPage from '../pages/CongNoPage.jsx';
import KhoanThuPage from '../pages/KhoanThuPage.jsx';
import NopTienPage from '../pages/NopTienPage.jsx';

const json = (x, status = 200) => new Response(JSON.stringify(x), { status });
const nghi = (ms = 5) => act(() => new Promise((r) => setTimeout(r, ms)));

beforeEach(() => {
  localStorage.clear();
  setToken('tok-cu');
});

afterEach(() => {
  cleanup();
  localStorage.clear();
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
});

describe('Hồi quy sửa lỗi frontend', () => {
  it.each([401, 408, 429])('NopTienPage: HTTP %i không xóa mã phiên đang chờ trong localStorage', async (status) => {
    vi.stubGlobal('fetch', vi.fn(async (u, o = {}) => {
      u = String(u);
      if (o.method === 'POST') return json({ thongBao: `Lỗi ${status}` }, status);
      if (u.startsWith('/api/ho?')) return json([{ id: 1, maHo: 'H1', maCanHo: 'A1', nguoiDaiDien: 'An' }]);
      if (u.startsWith('/api/nop-tien/ho/1')) {
        return json({
          phaiThu: [{ id: 10, hoId: 1, tenKhoanThu: 'Phí', thang: 12, nam: 2026, soPhaiThu: 500000, soDaThu: 0, soConThieu: 500000, coTheNop: true, trangThai: 'DA_LAP', nguoiDaiDien: 'An' }],
        });
      }
      return json([]);
    }));

    render(<NopTienPage nguoiDung="thuquy" coQuyenGhi liveTick={0} hoTick={0} dotTick={0} />);
    await screen.findByRole('option', { name: /H1/ });
    fireEvent.change(screen.getByRole('combobox'), { target: { value: '1' } });
    fireEvent.click(await screen.findByRole('button', { name: 'Ghi nộp' }));
    fireEvent.click(screen.getByRole('button', { name: 'Lưu lần nộp' }));

    await screen.findByRole('button', { name: 'Gửi lại' });
    const luu = JSON.parse(localStorage.getItem('bluemoon_cho_ket_qua:thuquy'));
    expect(luu).toHaveLength(1);
    expect(luu[0].body.soTien).toBe('500000');
  });

  it('NopTienPage: sửa biểu mẫu sau khi mất mạng không ghi đè payload mã phiên đang chờ', async () => {
    let lanPost = 0;
    vi.stubGlobal('fetch', vi.fn(async (u, o = {}) => {
      u = String(u);
      if (o.method === 'POST') {
        lanPost++;
        throw new TypeError('Failed to fetch');
      }
      if (u.startsWith('/api/ho?')) return json([{ id: 1, maHo: 'H1', maCanHo: 'A1', nguoiDaiDien: 'An' }]);
      if (u.startsWith('/api/nop-tien/ho/1')) {
        return json({
          phaiThu: [{ id: 10, hoId: 1, tenKhoanThu: 'Phí', thang: 12, nam: 2026, soPhaiThu: 500000, soDaThu: 0, soConThieu: 500000, coTheNop: true, trangThai: 'DA_LAP', nguoiDaiDien: 'An' }],
        });
      }
      return json([]);
    }));

    render(<NopTienPage nguoiDung="thuquy" coQuyenGhi liveTick={0} hoTick={0} dotTick={0} />);
    await screen.findByRole('option', { name: /H1/ });
    fireEvent.change(screen.getByRole('combobox'), { target: { value: '1' } });
    fireEvent.click(await screen.findByRole('button', { name: 'Ghi nộp' }));
    fireEvent.click(screen.getByRole('button', { name: 'Lưu lần nộp' }));
    await screen.findByRole('button', { name: 'Gửi lại' });
    expect(lanPost).toBe(1);

    // Sửa số tiền trên form rồi bấm Lưu trực tiếp -> phải bị chặn và giữ nguyên payload 500000 ban đầu
    const inputTien = screen.getByRole('heading', { name: /^Ghi nộp / }).closest('form').querySelector('input');
    fireEvent.change(inputTien, { target: { value: '100000' } });
    fireEvent.click(screen.getByRole('button', { name: 'Lưu lần nộp' }));
    await screen.findByText(/Còn lần lưu chưa rõ kết quả/);
    expect(lanPost).toBe(1);
    const luu = JSON.parse(localStorage.getItem('bluemoon_cho_ket_qua:thuquy'));
    expect(luu[0].body.soTien).toBe('500000');
  });

  it('NopTienPage: flushSync cập nhật nhãn BẢN SAO trước khi gọi window.print và đóng preview khi hủy phiếu', async () => {
    let thayBanSaoKhiIn = false;
    vi.stubGlobal('print', vi.fn(() => {
      thayBanSaoKhiIn = document.body.textContent.includes('BẢN SAO');
    }));
    vi.stubGlobal('fetch', vi.fn(async (u, o = {}) => {
      u = String(u);
      if (u === '/api/xac-nhan/nop-tien/7') {
        return json({ maGiaoDich: 'NT-000007', maHo: 'H1', maCanHo: 'A1', chuHo: 'An', noiDung: 'Phí', soTien: 100000, soTienBangChu: 'Một trăm nghìn đồng', trangThai: 'HOP_LE', soLanIn: 1, laBanSao: false });
      }
      if (u === '/api/xac-nhan/nop-tien/7/in' && o.method === 'POST') {
        return json({ maGiaoDich: 'NT-000007', trangThai: 'HOP_LE', soTien: 100000, soLanIn: 2, laBanSao: true });
      }
      if (u === '/api/nop-tien/7/huy' && o.method === 'POST') return json({});
      if (u.startsWith('/api/nop-tien?')) {
        return json([{ id: 7, maHo: 'H1', maCanHo: 'A1', tenKhoanThu: 'Phí', thang: 12, nam: 2026, soTien: 100000, nguoiThu: 'admin', thoiDiem: '2026-12-25', trangThai: 'HOP_LE', coTheSuaHuy: true }]);
      }
      return json([]);
    }));

    render(<NopTienPage nguoiDung="admin" coQuyenGhi coQuyenIn liveTick={0} hoTick={0} dotTick={0} />);
    fireEvent.click(await screen.findByRole('tab', { name: 'Lịch sử nộp' }));
    fireEvent.click(await screen.findByRole('button', { name: 'Phiếu thu' }));
    await screen.findByText(/NT-000007/);
    fireEvent.click(screen.getByRole('button', { name: 'In phiếu' }));
    await waitFor(() => expect(window.print).toHaveBeenCalledTimes(1));
    expect(thayBanSaoKhiIn).toBe(true);

    // Hủy đúng phiếu đang mở preview -> tự đóng preview để tránh in nhầm phiếu đã hủy
    fireEvent.click(screen.getByRole('button', { name: 'Hủy' }));
    fireEvent.change(screen.getByPlaceholderText(/Thủ quỹ nhập nhầm/), { target: { value: 'Sai tiền' } });
    fireEvent.click(screen.getByRole('button', { name: 'Xác nhận hủy phiếu' }));
    await waitFor(() => expect(screen.queryByText(/Giấy xác nhận thu tiền/)).not.toBeInTheDocument());
  });

  it('CaNhanPage: đổi mật khẩu lưu token mới và phát sự kiện bluemoon:token-changed', async () => {
    const suKien = vi.fn();
    window.addEventListener('bluemoon:token-changed', suKien);
    vi.stubGlobal('fetch', vi.fn(async (u, o = {}) => {
      if (u === '/api/ca-nhan') return json({ tenDangNhap: 'canbo', hoTen: 'Cán bộ', tenVaiTro: 'CB', soDienThoai: '' });
      if (u === '/api/ca-nhan/mat-khau' && o.method === 'PUT') return json({ thongBao: 'Đã đổi mật khẩu thành công', token: 'tok-moi' });
      return json({});
    }));

    render(<CaNhanPage />);
    await screen.findByText('Đổi mật khẩu', { selector: 'h2' });
    const inputs = document.querySelectorAll('input[type="password"]');
    fireEvent.change(inputs[0], { target: { value: 'matkhaucu1' } });
    fireEvent.change(inputs[1], { target: { value: 'matkhaumoi1' } });
    fireEvent.change(inputs[2], { target: { value: 'matkhaumoi1' } });
    fireEvent.click(screen.getByRole('button', { name: 'Đổi mật khẩu' }));

    await screen.findByText('Đã đổi mật khẩu thành công');
    expect(getToken()).toBe('tok-moi');
    expect(suKien).toHaveBeenCalledTimes(1);
    window.removeEventListener('bluemoon:token-changed', suKien);
  });

  it('ChonHo: tự xóa giá trị đang chọn khi hộ bị loại bởi bộ lọc loc', async () => {
    let daDong = false;
    vi.stubGlobal('fetch', vi.fn(async () => json([{ id: 5, maHo: 'H5', maCanHo: 'A5', nguoiDaiDien: 'An', ngayDong: daDong ? '2026-12-25' : null }])));
    const onChange = vi.fn();
    const loc = (h) => !h.ngayDong;

    const { rerender } = render(<ChonHo value="5" onChange={onChange} liveTick={0} loc={loc} onError={() => {}} nhan="Hộ" />);
    await screen.findByRole('option', { name: /H5/ });
    expect(onChange).not.toHaveBeenCalled();

    daDong = true;
    rerender(<ChonHo value="5" onChange={onChange} liveTick={1} loc={loc} onError={() => {}} nhan="Hộ" />);
    await waitFor(() => expect(onChange).toHaveBeenCalledWith(''));
  });

  it('CongNoPage: Xuất Excel dùng bộ lọc đã xác nhận, không dùng ô đang chọn dở', async () => {
    const goiUrls = [];
    vi.stubGlobal('URL', { createObjectURL: () => 'blob:x', revokeObjectURL: vi.fn() });
    vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {});
    vi.stubGlobal('fetch', vi.fn(async (u) => {
      u = String(u);
      goiUrls.push(u);
      if (u.startsWith('/api/khoan-thu')) return json([{ id: 9, maKhoanThu: 'PDV', tenKhoanThu: 'Phí dịch vụ', loai: 'BAT_BUOC' }]);
      if (u.startsWith('/api/cong-no/xuat')) {
        const bytes = new Uint8Array(64);
        bytes.set([0x50, 0x4b, 5, 6], bytes.length - 22);
        return { ok: true, status: 200, headers: { get: () => 'attachment; filename="cn.xlsx"' }, blob: async () => new Blob([bytes]) };
      }
      return json({ thang: 12, nam: 2026, ds: [], tongConThieu: 0, soHo: 0, coKy: true, soChuaLapDuoc: 0, coTrangSau: false });
    }));

    render(<CongNoPage coQuyenXuat liveTick={0} khoanThuTick={0} />);
    await screen.findByRole('option', { name: /PDV/ });

    // Đổi bộ lọc nhưng KHÔNG bấm "Lọc hộ còn thiếu"
    fireEvent.change(screen.getByRole('combobox'), { target: { value: '9' } });
    fireEvent.click(screen.getByRole('checkbox'));
    fireEvent.click(screen.getByRole('button', { name: /Xuất Excel/ }));

    await waitFor(() => expect(goiUrls.some((u) => u.startsWith('/api/cong-no/xuat'))).toBe(true));
    const urlXuat = goiUrls.find((u) => u.startsWith('/api/cong-no/xuat'));
    expect(urlXuat).not.toContain('khoanThuId=9');
    expect(urlXuat).not.toContain('chiQuaHan=true');
  });

  it('KhoanThuPage: gặp 404 khi kỳ bị xóa thì đóng bảng phải thu và ngừng gọi lại ở các SSE tick sau', async () => {
    let xoaKy = false;
    let soLanGoiKy = 0;
    const kt = { id: 3, maKhoanThu: 'PDV', tenKhoanThu: 'Phí DV', loai: 'BAT_BUOC', tenLoai: 'Bắt buộc', donGia: 7000 };
    const ky = { id: 77, thang: 12, nam: 2026, donGia: 7000, daChot: false };
    vi.stubGlobal('fetch', vi.fn(async (u) => {
      u = String(u);
      if (u === '/api/khoan-thu') return json([kt]);
      if (u === '/api/khoan-thu/3') return json({ khoanThu: kt, dsKy: xoaKy ? [] : [ky], dsDot: [], bangGia: [] });
      if (u.startsWith('/api/ky-thu/77')) {
        soLanGoiKy++;
        if (xoaKy) return json({ thongBao: 'Không tìm thấy kỳ thu' }, 404);
        return json({ kyThu: { ...ky, tenKhoanThu: 'Phí DV' }, dsPhaiThu: [], coTrangSau: false });
      }
      return json([]);
    }));

    const { rerender } = render(<KhoanThuPage liveTick={0} />);
    fireEvent.click(await screen.findByRole('button', { name: /^Xem (kỳ thu|đợt)$/ }));
    fireEvent.click(await screen.findByRole('button', { name: 'Bảng phải thu' }));
    await screen.findByText(/Bảng phải thu — Phí DV/);
    expect(soLanGoiKy).toBe(1);

    xoaKy = true;
    rerender(<KhoanThuPage liveTick={1} />);
    await waitFor(() => expect(screen.queryByText(/Bảng phải thu — Phí DV/)).not.toBeInTheDocument());
    expect(soLanGoiKy).toBe(2);

    // Tick SSE tiếp theo không được spam 404 tới /api/ky-thu/77 nữa
    rerender(<KhoanThuPage liveTick={2} />);
    await nghi(20);
    expect(soLanGoiKy).toBe(2);
  });
});
