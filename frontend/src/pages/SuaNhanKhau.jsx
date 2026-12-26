import React, { useState } from 'react';
import { apiFetch } from '../api.js';

export default function SuaNhanKhau({ hoId, nhanKhau: n, laChuHo, onDong, onXong }) {
  const [f, setF] = useState({
    hoTen: n.hoTen, ngaySinh: n.ngaySinh, gioiTinh: n.gioiTinh || '', soCccd: n.soCccd || '',
    quanHeChuHo: n.quanHeChuHo || '', phienBan: n.phienBan,
  });
  const [loi, setLoi] = useState({});
  const [saving, setSaving] = useState(false);
  const o = (ten) => ({ id: `sua-${ten}`, value: f[ten], onChange: (e) => setF({ ...f, [ten]: e.target.value }) });

  const luu = async (e) => {
    e.preventDefault();
    if (saving) return;
    setSaving(true);
    setLoi({});
    try {
      await apiFetch(`/api/ho/${hoId}/nhan-khau/${n.id}`, {
        method: 'PUT', body: JSON.stringify({ ...f, gioiTinh: f.gioiTinh || null }),
      });
      onXong(`Đã sửa hồ sơ ${n.maNhanKhau}`);
    } catch (e2) {
      setLoi(e2.loi && Object.keys(e2.loi).length ? e2.loi : { chung: e2.message });
      setSaving(false);
    }
  };

  return (
    <div className="khung-nhap">
      <h2>Sửa hồ sơ {n.hoTen}</h2>
      {loi.chung && <div className="alert error">{loi.chung}</div>}
      <form onSubmit={luu}>
        <div className="grid-2">
          <div className="field">
            <label htmlFor="sua-hoTen">Họ tên *</label>
            <input {...o('hoTen')} />
            {loi.hoTen && <span className="err">{loi.hoTen}</span>}
          </div>
          <div className="field">
            <label htmlFor="sua-ngaySinh">Ngày sinh *</label>
            <input type="date" {...o('ngaySinh')} />
            {loi.ngaySinh && <span className="err">{loi.ngaySinh}</span>}
          </div>
          <div className="field">
            <label htmlFor="sua-gioiTinh">Giới tính</label>
            <select {...o('gioiTinh')}>
              <option value="">Chưa ghi</option>
              <option value="NAM">Nam</option>
              <option value="NU">Nữ</option>
              <option value="KHAC">Khác</option>
            </select>
          </div>
          <div className="field">
            <label htmlFor="sua-soCccd">Số CCCD</label>
            <input {...o('soCccd')} />
            {loi.soCccd && <span className="err">{loi.soCccd}</span>}
          </div>
          <div className="field">
            <label htmlFor="sua-quanHeChuHo">Quan hệ với chủ hộ</label>
            <input {...o('quanHeChuHo')} disabled={laChuHo} />
            {loi.quanHeChuHo && <span className="err">{loi.quanHeChuHo}</span>}
          </div>
        </div>
        <div className="actions">
          <button type="submit" disabled={saving}>Lưu hồ sơ</button>
          <button type="button" className="secondary" onClick={onDong}>Hủy</button>
        </div>
      </form>
    </div>
  );
}
