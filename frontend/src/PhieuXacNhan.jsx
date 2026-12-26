import React, { useState } from 'react';
import { flushSync } from 'react-dom';
import { apiFetch, formatTien } from './api.js';
import { hienThoiDiem } from './ngayGio.js';
import { HienRa } from './giaoDien.jsx';
import { useMotLan } from './motLan.js';
import { useLanCuoi } from './PhanTrang.jsx';

/** Xem và in giấy xác nhận. loai: 'nop-tien' hoặc 'dong-gop'. Trang chỉ việc đặt `khung` vào chỗ muốn hiện. */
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
    khung: dang && <HienRa key={`${dang.loai}-${dang.id}`}><KhungPhieu phieu={dang.phieu} dangIn={dangIn} onIn={inPhieu} onDong={dong} /></HienRa>,
  };
}

function KhungPhieu({ phieu: p, dangIn, onIn, onDong }) {
  return (
    <div className="khung-nhap khung-in">
      <div className="dau-khoi">
        <h2>
          Giấy xác nhận thu tiền {p.maGiaoDich || p.maPhieu}
          {p.laBanSao && <span className="badge">, BẢN SAO{p.soLanIn > 0 && ` lần in ${p.soLanIn}`}</span>}
          {p.trangThai === 'DA_HUY' && <span className="badge off">, ĐÃ HỦY</span>}
        </h2>
        <div className="actions khong-in" style={{ margin: 0 }}>
          <button type="button" className="sm" disabled={dangIn} onClick={onIn}>In phiếu</button>
          <button type="button" className="secondary sm" onClick={onDong}>Đóng</button>
        </div>
      </div>
      <dl className="thong-tin">
        <div><dt>Hộ</dt><dd>{p.maHo}</dd></div>
        <div><dt>Căn hộ</dt><dd>{p.maCanHo}</dd></div>
        <div><dt>Chủ hộ</dt><dd>{p.chuHo}</dd></div>
        <div><dt>Nội dung</dt><dd>{p.noiDung}</dd></div>
      </dl>
      <dl className="thong-tin">
        <div><dt>Số tiền</dt><dd>{formatTien(p.soTien)}</dd></div>
        <div><dt>Bằng chữ</dt><dd>{p.soTienBangChu}</dd></div>
        <div><dt>Hình thức</dt><dd>{p.tenHinhThuc || 'Tiền mặt'}</dd></div>
      </dl>
      <dl className="thong-tin" style={{ margin: 0 }}>
        <div><dt>Người nộp</dt><dd>{p.nguoiNop || p.chuHo}</dd></div>
        <div><dt>Người thu</dt><dd>{p.nguoiThu}</dd></div>
        <div><dt>Thời điểm</dt><dd>{hienThoiDiem(p.thoiDiem)}</dd></div>
        {p.ghiChu && <div><dt>Ghi chú</dt><dd>{p.ghiChu}</dd></div>}
        {p.trangThai === 'DA_HUY' && <div><dt>Lý do hủy</dt><dd className="loi-chu">{p.lyDoHuy}</dd></div>}
      </dl>
    </div>
  );
}
