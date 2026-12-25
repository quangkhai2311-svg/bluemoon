import React, { useState } from 'react';
import { apiFetch } from '../api.js';
import { useMotLan } from '../motLan.js';

/** US-003 AC3, AC4: sửa người đại diện và số điện thoại. Hộ đã gắn chủ hộ thì tên theo hồ sơ của người đó. */
export default function SuaHo({ ho, onDong, onXong }) {
  const [f, setF] = useState({ nguoiDaiDien: ho.nguoiDaiDien, soDienThoai: ho.soDienThoai || '', phienBan: ho.phienBan });
  const [loi, setLoi] = useState({});
  const [dangGui, motLan] = useMotLan();

  const luu = (e) => {
    e.preventDefault();
    return motLan(async () => {
      setLoi({});
      try {
        await apiFetch(`/api/ho/${ho.id}`, { method: 'PUT', body: JSON.stringify(f) });
        onXong(`Đã sửa thông tin hộ ${ho.maHo}`);
      } catch (e2) {
        setLoi(e2.loi && Object.keys(e2.loi).length ? e2.loi : { chung: e2.message });
      }
    });
  };

  return (
    <div className="card">
      <h2>Sửa thông tin hộ {ho.maHo}</h2>
      {loi.chung && <div className="alert error">{loi.chung}</div>}
      <form onSubmit={luu}>
        <div className="grid-2">
          <div className="field">
            <label htmlFor="sua-ho-dai-dien">{ho.chuHoId ? 'Chủ hộ (dùng Đổi chủ hộ để thay)' : 'Người đại diện *'}</label>
            <input id="sua-ho-dai-dien" value={f.nguoiDaiDien} disabled={!!ho.chuHoId}
                   onChange={(e) => setF({ ...f, nguoiDaiDien: e.target.value })} />
            {loi.nguoiDaiDien && <span className="err">{loi.nguoiDaiDien}</span>}
          </div>
          <div className="field">
            <label htmlFor="sua-ho-dien-thoai">Số điện thoại</label>
            <input id="sua-ho-dien-thoai" value={f.soDienThoai} onChange={(e) => setF({ ...f, soDienThoai: e.target.value })} />
            {loi.soDienThoai && <span className="err">{loi.soDienThoai}</span>}
          </div>
        </div>
        <div className="actions">
          <button type="submit" disabled={dangGui}>Lưu thông tin hộ</button>
          <button type="button" className="secondary" onClick={onDong}>Hủy</button>
        </div>
      </form>
    </div>
  );
}
