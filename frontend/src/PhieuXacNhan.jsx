import React, { useState } from 'react';
import { flushSync } from 'react-dom';
import { apiFetch, formatTien } from './api.js';
import { hienThoiDiem } from './ngayGio.js';
import { useMotLan } from './motLan.js';
import { useLanCuoi } from './PhanTrang.jsx';

/** US-013: xem và in giấy xác nhận. loai: 'nop-tien' hoặc 'dong-gop'. Trang chỉ việc đặt `khung` vào chỗ muốn hiện. */
export function usePhieuXacNhan({ coQuyenIn, onError }) {
  const hoi = useLanCuoi();
  const [dangIn, inMotLan] = useMotLan();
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

  const inPhieu = () => inMotLan(async () => {
    const conMoi = hoi();
    onError('');
    const url = `/api/xac-nhan/${dang.loai}/${dang.id}`;
    try {
      // Người chỉ xem lấy bản mới nhất mà không tăng lượt in. Người có quyền nhận
      // toàn bộ chứng từ trong cùng giao dịch đánh dấu in, kể cả lý do hủy.
      const moi = coQuyenIn ? await apiFetch(url + '/in', { method: 'POST' }) : await apiFetch(url);
      if (!conMoi()) return;
      const ma = moi?.maGiaoDich || moi?.maPhieu;
      if (!ma || ma !== (dang.phieu.maGiaoDich || dang.phieu.maPhieu) ||
          !['HOP_LE', 'DA_HUY'].includes(moi.trangThai) || moi.soTien !== dang.phieu.soTien ||
          !Number.isSafeInteger(moi.soLanIn) || moi.soLanIn < 0 ||
          (coQuyenIn && (moi.soLanIn <= dang.phieu.soLanIn || moi.laBanSao !== (moi.soLanIn > 1)))) {
        throw new Error('Chứng từ không khớp');
      }
      const phieu = coQuyenIn ? moi : { ...moi, laBanSao: true };
      flushSync(() => setDang({ ...dang, phieu }));
    } catch {
      if (conMoi()) {
        dong();
        onError('Chưa xác nhận được lượt in. Hãy mở lại phiếu để kiểm tra trước khi in.');
      }
      return;
    }
    if (conMoi()) window.print();
  });

  return {
    mo,
    dong,
    /** Phiếu vừa bị hủy hoặc thay thế thì không để bản cũ trên màn hình. */
    dongNeuLa: (loai, id) => { if (dang?.loai === loai && dang.id === id) dong(); },
    khung: dang && <KhungPhieu phieu={dang.phieu} dangIn={dangIn} onIn={inPhieu} onDong={dong} />,
  };
}

function KhungPhieu({ phieu: p, dangIn, onIn, onDong }) {
  return (
    <div className="card khung-in" style={{ border: '2px solid #2563eb' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
        <h2>
          Giấy xác nhận thu tiền — {p.maGiaoDich || p.maPhieu}
          {p.laBanSao && <span className="badge" style={{ marginLeft: 8 }}>BẢN SAO{p.soLanIn > 0 && ` (Lần in #${p.soLanIn})`}</span>}
          {p.trangThai === 'DA_HUY' && <span className="badge off" style={{ marginLeft: 8 }}>ĐÃ HỦY</span>}
        </h2>
        <div className="khong-in" style={{ display: 'flex', gap: 8 }}>
          <button type="button" className="sm" disabled={dangIn} onClick={onIn}>In phiếu</button>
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
