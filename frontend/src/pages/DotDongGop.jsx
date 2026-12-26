import React, { useEffect, useState } from 'react';
import { apiDownload, apiFetch, formatTien } from '../api.js';
import { hienThoiDiem } from '../ngayGio.js';
import { thuocTinhNutSuaHuy } from '../quyenPhieu.js';

/**
 * Mở đợt của một khoản tự nguyện và xem, xuất, hủy các phiếu đóng góp trong đợt.
 * Tên đợt và ngày đang gõ do trang giữ, để chuyển sang khoản khác vẫn còn. Mở đợt có bộ chống bấm đúp riêng (dangMo, motLanMo).
 */
export default function DotDongGop({
  chiTiet, dotForm, setDotForm, dangMo, motLanMo, thaoTac, xacNhan, liveTick, onTaiLai,
  coQuyenMoDot, coQuyenXuat, coQuyenDongGop, coQuyenXemDongGop,
}) {
  const { fieldErr, setMsg, setErr, motLan, chay } = thaoTac;
  const [dotDangXem, setDotDangXem] = useState(null);
  const [dotDetail, setDotDetail] = useState(null);

  function xemDot(id) {
    setErr('');
    xacNhan.dong();
    setDotDetail(null);
    setDotDangXem(id == null ? null : { id });
  }

  useEffect(() => {
    if (!dotDangXem) return;
    const ctrl = new AbortController();
    apiFetch(`/api/dong-gop/dot/${dotDangXem.id}`, { signal: ctrl.signal })
      .then(data => { if (!ctrl.signal.aborted) setDotDetail(data); })
      .catch(e => { if (!ctrl.signal.aborted) setErr(e.message); });
    return () => ctrl.abort();
  }, [dotDangXem, liveTick]);

  const huyDongGop = (dgId, dotId) => motLan(async () => {
    const lyDo = window.prompt('Nhập lý do hủy phiếu đóng góp:');
    if (!lyDo || !lyDo.trim()) return;
    setErr('');
    setMsg('');
    try {
      await apiFetch(`/api/dong-gop/${dgId}/huy`, { method: 'POST', body: JSON.stringify({ lyDo }) });
      xacNhan.dongNeuLa('dong-gop', dgId);
      setMsg(`Đã hủy phiếu đóng góp DG-${String(dgId).padStart(6, '0')}`);
      setDotDangXem(current => current?.id === dotId ? { id: dotId } : current);
    } catch (e) {
      setErr(e.message);
    }
  });

  const xuatDotExcel = async (dotId) => {
    setErr('');
    try {
      await apiDownload(`/api/dong-gop/dot/${dotId}/xuat`, `dong-gop-dot-${dotId}.xlsx`);
    } catch (e) {
      setErr(e.message);
    }
  };

  const moDot = (e) => {
    e.preventDefault();
    return chay(async (conO) => {
      await apiFetch(`/api/khoan-thu/${chiTiet.khoanThu.id}/dot`, { method: 'POST', body: JSON.stringify(dotForm) });
      if (!conO()) return;
      setMsg(`Đã mở đợt đóng góp ${dotForm.tenDot}`);
      setDotForm({ tenDot: '', ngayBatDau: '', ngayKetThuc: '' });
      onTaiLai();
    }, { lan: motLanMo });
  };

  return (
    <>
      {coQuyenMoDot && !chiTiet.khoanThu.ngungApDung && (
        <form onSubmit={moDot} style={{ marginBottom: 16 }}>
          <div className="grid-2">
            <div className="field">
              <label>Tên đợt đóng góp *</label>
              <input value={dotForm.tenDot} disabled={dangMo} onChange={(e) => setDotForm({ ...dotForm, tenDot: e.target.value })} placeholder="VD: Quỹ khuyến học 2026" />
              {fieldErr.tenDot && <span className="err">{fieldErr.tenDot}</span>}
            </div>
            <div className="field">
              <label>Từ ngày *</label>
              <input type="date" value={dotForm.ngayBatDau} disabled={dangMo} onChange={(e) => setDotForm({ ...dotForm, ngayBatDau: e.target.value })} />
              {fieldErr.ngayBatDau && <span className="err">{fieldErr.ngayBatDau}</span>}
            </div>
            <div className="field">
              <label>Đến ngày *</label>
              <input type="date" value={dotForm.ngayKetThuc} disabled={dangMo} onChange={(e) => setDotForm({ ...dotForm, ngayKetThuc: e.target.value })} />
              {fieldErr.ngayKetThuc && <span className="err">{fieldErr.ngayKetThuc}</span>}
            </div>
          </div>
          <div className="actions">
            <button type="submit" disabled={dangMo}>Mở đợt đóng góp</button>
          </div>
        </form>
      )}
      <table>
        <thead>
          <tr>
            <th>Tên đợt</th>
            <th>Thời gian nhận</th>
            <th>Người mở</th>
            <th>Thao tác</th>
          </tr>
        </thead>
        <tbody>
          {chiTiet.dsDot.map((d) => (
            <tr key={d.id}>
              <td><strong>{d.tenDot}</strong></td>
              <td>{d.ngayBatDau} → {d.ngayKetThuc}</td>
              <td>{d.nguoiMo}</td>
              <td style={{ display: 'flex', gap: 6 }}>
                {coQuyenXemDongGop && <button className="secondary sm" onClick={() => xemDot(d.id)}>Danh sách đóng góp</button>}
                {coQuyenXuat && <button className="secondary sm" onClick={() => xuatDotExcel(d.id)}>Xuất Excel</button>}
              </td>
            </tr>
          ))}
          {chiTiet.dsDot.length === 0 && (
            <tr><td colSpan={4} style={{ color: '#64748b' }}>Chưa có đợt đóng góp nào.</td></tr>
          )}
        </tbody>
      </table>

      {dotDetail && (
        <div style={{ marginTop: 16, paddingTop: 12, borderTop: '1px solid #e2e8f0' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
            <h3 style={{ fontSize: 15 }}>Đợt: {dotDetail.dot.tenDot} — Tổng hợp lệ: {formatTien(dotDetail.tong)}</h3>
            <button type="button" className="secondary sm" onClick={() => xemDot(null)}>Đóng</button>
          </div>
          <table>
            <thead>
              <tr><th>Thời điểm</th><th>Hộ</th><th>Số tiền</th><th>Hình thức</th><th>Trạng thái</th><th>Thao tác</th></tr>
            </thead>
            <tbody>
              {dotDetail.ds.map((dg) => {
                const daHuy = dg.trangThai === 'DA_HUY';
                const nutSuaHuy = thuocTinhNutSuaHuy(dg);
                return (
                  <tr key={dg.id} style={daHuy ? { opacity: 0.65 } : undefined}>
                    <td>{hienThoiDiem(dg.thoiDiem)}</td>
                    <td><strong>{dg.maHo}</strong> ({dg.maCanHo})</td>
                    <td style={daHuy ? { textDecoration: 'line-through' } : undefined}>{formatTien(dg.soTien)}</td>
                    <td>{dg.tenHinhThuc}</td>
                    <td>{daHuy ? <span className="badge off" title={dg.lyDoHuy}>Đã hủy</span> : <span className="badge ok">Hợp lệ</span>}</td>
                    <td style={{ display: 'flex', gap: 6 }}>
                      <button type="button" className="secondary sm" onClick={() => xacNhan.mo('dong-gop', dg.id)}>Giấy xác nhận</button>
                      {coQuyenDongGop && !daHuy && (
                        <button type="button" className="secondary sm" {...nutSuaHuy} onClick={() => huyDongGop(dg.id, dotDetail.dot.id)}>
                          Hủy
                        </button>
                      )}
                    </td>
                  </tr>
                );
              })}
              {dotDetail.ds.length === 0 && (
                <tr><td colSpan={6} style={{ color: '#64748b' }}>Chưa có hộ nào đóng góp trong đợt này.</td></tr>
              )}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}
