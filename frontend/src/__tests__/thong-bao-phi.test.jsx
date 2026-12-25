import React from 'react';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { expect, it, vi } from 'vitest';
import CongNoPage from '../pages/CongNoPage';
import { apiFetch } from '../api';

vi.mock('../api', async (goc) => ({ ...(await goc()), apiFetch: vi.fn(), apiDownload: vi.fn() }));

const no = (khoanPhaiThuId, thang, ma, soConThieu) => ({ khoanPhaiThuId, thang, nam: 2026, maKhoanThu: ma, tenKhoanThu: 'Phí dịch vụ', soConThieu });
const tb = (hoId, noKyTruoc) => ({ hoId, maHo: `H${hoId}`, maCanHo: `A${hoId}`, chuHo: 'An', thang: 12, nam: 2026, khoanBatBuoc: [], dotTuNguyen: [], tongConThieu: 0, tongCanNop: 0, noKyTruoc });

/** Tên khoản thu không bắt buộc khác nhau. Mở phiếu của hộ này rồi hộ khác thì nợ của hộ trước không được dính lại. */
it('thông báo phí chỉ có nợ của đúng hộ đang mở, kể cả khi hai khoản trùng tên', async () => {
  const phieu = {
    1: tb(1, [no(11, 10, 'PDV', 1000), no(12, 10, 'PDV2', 2000), no(13, 11, 'PDV', 3000), no(14, 11, 'PDV2', 4000)]),
    2: tb(2, [no(23, 11, 'PDV', 5000), no(22, 10, 'PDV2', 6000)]),
  };
  const ds = [1, 2].map(i => ({ id: i, hoId: i, maHo: `H${i}`, maCanHo: `A${i}`, maKhoanThu: 'PDV', tenKhoanThu: 'Phí dịch vụ', soPhaiThu: 1, soDaThu: 0, soConThieu: 1 }));
  apiFetch.mockImplementation(async (u) => (u.startsWith('/api/thong-bao-phi') ? phieu[u.match(/ho\/(\d+)/)[1]] : u.startsWith('/api/cong-no') ? { thang: 12, nam: 2026, ds, tongConThieu: 2, soHo: 2, coKy: true, soChuaLapDuoc: 0, coTrangSau: false, soHoQuaHan: 0, tongQuaHan: 0 } : []));
  render(<MemoryRouter><CongNoPage liveTick={0} khoanThuTick={0} /></MemoryRouter>);
  for (const ho of [1, 2, 1, 2]) {
    fireEvent.click((await screen.findAllByText('Thông báo phí'))[ho - 1]);
    await waitFor(() => expect(document.body.textContent).toContain(phieu[ho].noKyTruoc.at(-1).soConThieu.toLocaleString('vi-VN') + ' đ'));
    const dong = [...document.querySelectorAll('li')].map(l => l.textContent);
    expect(dong).toHaveLength(phieu[ho].noKyTruoc.length);
    phieu[ho].noKyTruoc.forEach((n, i) => { expect(dong[i]).toContain(n.soConThieu.toLocaleString('vi-VN')); expect(dong[i]).toContain(`(${n.maKhoanThu})`); });
  }
});
