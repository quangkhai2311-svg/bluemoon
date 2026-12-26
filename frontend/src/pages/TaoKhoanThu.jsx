import React, { useState } from 'react';
import { apiFetch } from '../api.js';

const EMPTY_KT = { maKhoanThu: '', tenKhoanThu: '', loai: 'BAT_BUOC', cachTinh: 'THEO_DIEN_TICH', donGia: '', ghiChu: '' };

/** Khoản tự nguyện không có đơn giá: ô đó đang ẩn nên giá trị gõ từ trước không được gửi theo. */
function khoanThuCanGui(f) {
  return f.loai === 'TU_NGUYEN' ? { ...f, cachTinh: null, donGia: null } : f;
}

/** Form tạo khoản thu. `onDaTao` chạy cả khi người dùng đã chọn khoản khác, `onChon` thì không. */
export default function TaoKhoanThu({ thaoTac, onDaTao, onChon, onDong }) {
  const { fieldErr, dangGui, setMsg, chay } = thaoTac;
  const [ktForm, setKtForm] = useState(EMPTY_KT);

  const tao = (e) => {
    e.preventDefault();
    return chay(async (conO) => {
      const k = await apiFetch('/api/khoan-thu', { method: 'POST', body: JSON.stringify(khoanThuCanGui(ktForm)) });
      onDaTao();
      if (!conO()) return;
      setMsg(`Đã tạo khoản thu ${k.maKhoanThu}`);
      setKtForm(EMPTY_KT);
      onChon(k.id);
    });
  };

  return (
    <div className="khung-nhap">
      <h2>Khoản thu mới</h2>
      <form onSubmit={tao}>
        <div className="grid-2">
          <div className="field">
            <label>Mã khoản thu *</label>
            <input value={ktForm.maKhoanThu} onChange={(e) => setKtForm({ ...ktForm, maKhoanThu: e.target.value })} placeholder="VD: PDV" />
            {fieldErr.maKhoanThu && <span className="err">{fieldErr.maKhoanThu}</span>}
          </div>
          <div className="field">
            <label>Tên khoản thu *</label>
            <input value={ktForm.tenKhoanThu} onChange={(e) => setKtForm({ ...ktForm, tenKhoanThu: e.target.value })} placeholder="VD: Phí dịch vụ" />
            {fieldErr.tenKhoanThu && <span className="err">{fieldErr.tenKhoanThu}</span>}
          </div>
          <div className="field">
            <label>Loại *</label>
            <select value={ktForm.loai} onChange={(e) => setKtForm({ ...ktForm, loai: e.target.value })}>
              <option value="BAT_BUOC">Bắt buộc</option>
              <option value="TU_NGUYEN">Tự nguyện</option>
            </select>
          </div>
          {ktForm.loai === 'BAT_BUOC' && (
            <>
              <div className="field">
                <label>Cách tính *</label>
                <select value={ktForm.cachTinh} onChange={(e) => setKtForm({ ...ktForm, cachTinh: e.target.value })}>
                  <option value="THEO_DIEN_TICH">Theo diện tích, đồng/m²</option>
                  <option value="THEO_HO">Cố định theo hộ</option>
                </select>
              </div>
              <div className="field">
                <label>Đơn giá, đồng *</label>
                <input value={ktForm.donGia} onChange={(e) => setKtForm({ ...ktForm, donGia: e.target.value })} placeholder="VD: 7.000" />
                {fieldErr.donGia && <span className="err">{fieldErr.donGia}</span>}
              </div>
            </>
          )}
          <div className="field">
            <label>Ghi chú</label>
            <input value={ktForm.ghiChu} onChange={(e) => setKtForm({ ...ktForm, ghiChu: e.target.value })} />
          </div>
        </div>
        <div className="actions">
          <button type="submit" disabled={dangGui}>Lưu khoản thu</button>
          <button type="button" className="secondary" onClick={onDong}>Đóng</button>
        </div>
      </form>
    </div>
  );
}
