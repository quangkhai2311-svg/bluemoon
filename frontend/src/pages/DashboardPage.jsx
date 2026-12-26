import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { apiFetch, formatTien } from '../api.js';
import { DauTrang } from '../giaoDien.jsx';
import { hienNgay } from '../ngayGio.js';

export default function DashboardPage({ coQuyen, tongQuan, liveTick, thuPhiTick }) {
  const coQuyenTamTru = coQuyen('tam_tru_tam_vang:r');
  const coQuyenCongNo = coQuyen('khoan_phai_thu:r') && coQuyen('ky_thu:r') && coQuyen('khoan_thu:r');
  const [sapHetHan, setSapHetHan] = useState([]);
  const [congNo, setCongNo] = useState(null);

  useEffect(() => {
    if (!coQuyenTamTru) return;
    const ctrl = new AbortController();
    apiFetch('/api/tam-tru/sap-het-han?soNgay=7', { signal: ctrl.signal })
      .then((rows) => { if (!ctrl.signal.aborted) setSapHetHan(rows); })
      .catch(() => {});
    return () => ctrl.abort();
  }, [coQuyenTamTru, liveTick]);

  useEffect(() => {
    if (!coQuyenCongNo) return;
    const ctrl = new AbortController();
    const nay = new Date();
    apiFetch(`/api/cong-no?thang=${nay.getMonth() + 1}&nam=${nay.getFullYear()}&page=0&size=1`, { signal: ctrl.signal })
      .then((kq) => { if (!ctrl.signal.aborted) setCongNo(kq); })
      .catch(() => {});
    return () => ctrl.abort();
  }, [coQuyenCongNo, thuPhiTick]);

  return (
    <div>
      <DauTrang ten="Tổng quan" />

      {tongQuan && (
        <dl className="thong-tin so-lon">
          <div><dt>Căn hộ</dt><dd>{tongQuan.soCanHo}</dd></div>
          <div><dt>Hộ gia đình</dt><dd>{tongQuan.soHo}</dd></div>
          <div><dt>Nhân khẩu đang ở</dt><dd>{tongQuan.soNhanKhau}</dd></div>
          <div><dt>Tài khoản</dt><dd>{tongQuan.soTaiKhoan}</dd></div>
        </dl>
      )}

      {congNo && (
        <section className="card">
          <h2>Thu phí tháng {congNo.thang}/{congNo.nam}</h2>
          {!congNo.coKy ? <p className="phu">Chưa lập kỳ thu nào.</p> : (
            <dl className="thong-tin so-lon">
              <div><dt>Hộ còn thiếu</dt><dd>{congNo.soHo}</dd></div>
              <div><dt>Tổng còn thiếu</dt><dd>{formatTien(congNo.tongConThieu)}</dd></div>
              {congNo.soHoQuaHan > 0 && <div><dt>Hộ quá hạn</dt><dd className="loi-chu">{congNo.soHoQuaHan}</dd></div>}
            </dl>
          )}
          <Link to="/cong-no">Xem công nợ</Link>
        </section>
      )}

      {sapHetHan.length > 0 && (
        <section className="card">
          <h2>Tạm trú, tạm vắng sắp hết hạn</h2>
          <table>
            <thead>
              <tr><th>Hộ</th><th>Căn hộ</th><th>Nhân khẩu</th><th>Loại</th><th>Hết hạn</th><th>Địa điểm</th></tr>
            </thead>
            <tbody>
              {sapHetHan.map((t) => (
                <tr key={t.id}>
                  <td><Link to={`/ho/${t.hoId}`}>{t.maHo}</Link></td>
                  <td>{t.maCanHo}</td>
                  <td>{t.hoTen}</td>
                  <td>{t.tenLoai}</td>
                  <td className="loi-chu">{hienNgay(t.denNgay)}</td>
                  <td className="dai">{t.diaDiem || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      )}
    </div>
  );
}
