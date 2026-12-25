import React, { useState } from 'react';
import { flushSync } from 'react-dom';
import { apiFetch, formatTien } from './api.js';
import { hienThoiDiem } from './ngayGio.js';
import { useLanCuoi } from './PhanTrang.jsx';

/** US-013: xem và in giấy xác nhận. loai: 'nop-tien' hoặc 'dong-gop'. Trang chỉ việc đặt `khung` vào chỗ muốn hiện. */
export function usePhieuXacNhan({ coQuyenIn, onError }) {
  const hoi = useLanCuoi();
  const [dang, setDang] = useState(null); // { loai, id, phieu }

  const dong = () => {
    hoi();
    setDang(null);
  };

  const mo = async (loai, id) => {
    const conMoi = hoi();
    onError('');
    setDang(null);
    try {
      const phieu = await apiFetch(`/api/xac-nhan/${loai}/${id}`);
      if (conMoi()) setDang({ loai, id, phieu });
    } catch (e) {
      if (conMoi()) onError(e.message);
    }
  };

  const inPhieu = async () => {
    const conMoi = hoi();
    if (coQuyenIn) {
      try {
        const kq = await apiFetch(`/api/xac-nhan/${dang.loai}/${dang.id}/in`, { method: 'POST' });
        if (conMoi()) {
          flushSync(() => setDang(old => old && { ...old, phieu: { ...old.phieu, soLanIn: kq.soLanIn, laBanSao: kq.laBanSao } }));
        }
      } catch {
        // vẫn cho in nếu chỉ có quyền xem
      }
    }
    if (conMoi()) window.print(); // đã mở phiếu khác hoặc đóng phiếu thì không in nữa
  };

  return {
    mo,
    dong,
    /** Phiếu vừa bị hủy hoặc thay thế thì không để bản cũ trên màn hình. */
    dongNeuLa: (loai, id) => { if (dang?.loai === loai && dang.id === id) dong(); },
    khung: dang && <KhungPhieu phieu={dang.phieu} onIn={inPhieu} onDong={dong} />,
  };
}

function KhungPhieu({ phieu: p, onIn, onDong }) {
  return (
    <div className="card khung-in" style={{ border: '2px solid #2563eb' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
        <h2>
          Giấy xác nhận thu tiền — {p.maGiaoDich || p.maPhieu}
          {p.laBanSao && <span className="badge" style={{ marginLeft: 8 }}>BẢN SAO (Lần in #{p.soLanIn})</span>}
          {p.trangThai === 'DA_HUY' && <span className="badge off" style={{ marginLeft: 8 }}>ĐÃ HỦY</span>}
        </h2>
        <div className="khong-in" style={{ display: 'flex', gap: 8 }}>
          <button type="button" className="sm" onClick={onIn}>In phiếu</button>
          <button type="button" className="secondary sm" onClick={onDong}>Đóng</button>
        </div>
      </div>
      <p><strong>Hộ / Căn hộ:</strong> {p.maHo} ({p.maCanHo}) — Chủ hộ: {p.chuHo}</p>
      <p><strong>Nội dung:</strong> {p.noiDung}</p>
      <p>
        <strong>Số tiền:</strong> {formatTien(p.soTien)} <em>({p.soTienBangChu})</em>
        {' '}| <strong>Hình thức:</strong> {p.tenHinhThuc || 'Tiền mặt'}
      </p>
      <p><strong>Người nộp:</strong> {p.nguoiNop || p.chuHo} &nbsp;|&nbsp; <strong>Người thu:</strong> {p.nguoiThu}</p>
      <p><strong>Thời điểm:</strong> {hienThoiDiem(p.thoiDiem)} {p.ghiChu ? `| Ghi chú: ${p.ghiChu}` : ''}</p>
      {p.trangThai === 'DA_HUY' && (
        <p style={{ color: '#b91c1c' }}><strong>Lý do hủy:</strong> {p.lyDoHuy}</p>
      )}
    </div>
  );
}
