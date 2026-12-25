import React from 'react';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import CanHoPage from '../pages/CanHoPage.jsx';
import CongNoPage from '../pages/CongNoPage.jsx';
import HoListPage from '../pages/HoListPage.jsx';
import NhatKyPage from '../pages/NhatKyPage.jsx';
import NopTienPage from '../pages/NopTienPage.jsx';
import TraCuuPage from '../pages/TraCuuPage.jsx';

vi.mock('../api.js', () => ({
  apiFetch: vi.fn(),
  apiDownload: vi.fn(),
  formatTien: (n) => `${Number(n || 0).toLocaleString('vi-VN')} đ`,
}));

import { apiFetch } from '../api.js';

const KY = { thang: 12, nam: 2026, ds: [], tongConThieu: 0, soHo: 0, soChuaLapDuoc: 0, coKy: true, coTrangSau: false };
const NGUOI = { id: 1, maNhanKhau: 'NK001', hoTen: 'Nguyễn Văn An', ngaySinh: '1980-01-01', hoId: 1, maHo: 'H001', maCanHo: 'A1', tenLoai: 'Thường trú' };
const mo = (trang) => render(<MemoryRouter>{trang}</MemoryRouter>);

/** Mỗi màn hình tra cứu: địa chỉ hỏi, trả lời rỗng, câu phải hiện khi thật sự không có ai. */
const TRANG = {
  'US-007 AC3 Tra cứu cư dân': [<TraCuuPage key="t" />, '/api/nhan-khau', [], /Không tìm thấy nhân khẩu nào/],
  'US-003 AC2 Tìm hộ': [<HoListPage key="h" />, '/api/ho', [], /Không tìm thấy hộ nào/],
  'Danh mục căn hộ': [<CanHoPage key="a" />, '/api/can-ho', [], /Chưa có căn hộ nào/],
  'Nhật ký': [<NhatKyPage key="n" />, '/api/nhat-ky', [], /Chưa có nhật ký kiểm toán nào/],
  'Lịch sử nộp tiền': [<NopTienPage key="p" />, '/api/nop-tien', [], /Chưa có giao dịch nộp tiền nào/],
  'US-014 AC3 Hộ còn thiếu': [<CongNoPage key="c" />, '/api/cong-no', KY, /Không có hộ nào còn thiếu trong kỳ tháng 12\/2026/],
};

describe('Chỉ báo "không có" khi máy chủ đã trả lời là không có', () => {
  beforeEach(() => vi.clearAllMocks());
  afterEach(cleanup);

  for (const [ten, [trang, duongDan, rong, cau]] of Object.entries(TRANG)) {
    const gia = (traLoi) => apiFetch.mockImplementation((u) => (u.startsWith(duongDan) ? traLoi() : Promise.resolve([])));

    it(`${ten}: không ai khớp thì báo rõ`, async () => {
      gia(async () => rong);
      mo(trang);
      expect(await screen.findByText(cau)).toBeInTheDocument();
    });

    it(`${ten}: đang chờ trả lời thì chưa kết luận`, async () => {
      gia(() => new Promise(() => {}));
      mo(trang);
      await waitFor(() => expect(apiFetch.mock.calls.some(([u]) => u.startsWith(duongDan))).toBe(true));
      expect(screen.queryByText(cau)).toBeNull();
    });

    it(`${ten}: hỏi không được thì báo lỗi, không nói là không có`, async () => {
      gia(async () => { throw new Error('Mất kết nối'); });
      mo(trang);
      expect(await screen.findByText('Mất kết nối')).toBeInTheDocument();
      expect(screen.queryByText(cau)).toBeNull();
    });
  }

  it('US-007 AC3: đang có người mà lọc ra rỗng thì bảng cũ mất, thay bằng câu báo', async () => {
    apiFetch.mockImplementation(async (u) => (u.includes('hoTen=') ? [] : [NGUOI]));
    mo(<TraCuuPage />);
    await screen.findByText('NK001');
    fireEvent.change(screen.getByPlaceholderText('VD: Nguyễn Văn An'), { target: { value: 'Không có ai' } });
    fireEvent.click(screen.getByText('Lọc danh sách'));
    expect(await screen.findByText(/Không tìm thấy nhân khẩu nào/)).toBeInTheDocument();
    expect(screen.queryByText('NK001')).toBeNull();
  });
});
