import React from 'react';
import { act, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, expect, it, vi } from 'vitest';
import DonGiaKhoanThu from '../pages/DonGiaKhoanThu';

const nghi = () => act(() => new Promise(x => setTimeout(x, 0)));
afterEach(() => vi.unstubAllGlobals());

/** Máy chủ giả đối chiếu phiên bản như thật. Trang tự làm mới trong lúc người dùng đang gõ thì không được lẳng lặng đè lên người khác. */
it('ô nhập điền từ bản cũ thì gửi phiên bản cũ, dù trang đã tự làm mới; sửa liên tiếp của chính mình thì không bị chặn', async () => {
  const k = { id: 1, loai: 'BAT_BUOC', tenKhoanThu: 'Phí', ghiChu: 'a', ngungApDung: false, phienBan: 3 };
  vi.stubGlobal('fetch', async (u, o) => {
    const b = JSON.parse(o.body);
    if (b.phienBan !== k.phienBan) return new Response(JSON.stringify({ thongBao: 'người khác cập nhật' }), { status: 400 });
    if (o.method === 'PUT') Object.assign(k, { tenKhoanThu: b.tenKhoanThu, ghiChu: b.ghiChu });
    k.phienBan++;
    return new Response(JSON.stringify(k));
  });
  const trang = () => <DonGiaKhoanThu chiTiet={{ khoanThu: { ...k }, bangGia: [] }} coQuyenSua onXong={() => {}} />;
  const { rerender } = render(trang());
  const luu = async () => { fireEvent.click(screen.getByText('Lưu thông tin')); await nghi(); };
  const doiGia = async () => { fireEvent.change(document.getElementById('gia-moi'), { target: { value: '9.000' } }); fireEvent.click(screen.getByText('Đổi đơn giá')); await nghi(); };

  await luu(); rerender(trang());
  await doiGia(); rerender(trang());
  await luu(); rerender(trang());
  expect(k.phienBan).toBe(6);
  expect(document.body.textContent).not.toContain('người khác');

  Object.assign(k, { ghiChu: 'của người khác', phienBan: 7 });
  rerender(trang());
  await luu();
  expect(k.ghiChu).toBe('của người khác');
  expect(document.body.textContent).toContain('người khác cập nhật');
  await doiGia(); rerender(trang()); // giá thì đang nhìn bản mới nhất nên được, nhưng không làm ô ghi chú thành bản mới
  expect(k.phienBan).toBe(8);
  await luu();
  expect(k.ghiChu).toBe('của người khác');
});
