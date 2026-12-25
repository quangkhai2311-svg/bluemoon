import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { apiFetch } from '../api.js';

export default function DashboardPage({ user, tongQuan, liveTick }) {
  const coQuyen = (yeuCau) => {
    const [bang, hanhDong] = yeuCau.split(':');
    return [...hanhDong].every(
      (c) => user.quyen.includes(`perm:*:${c}`) || user.quyen.includes(`perm:${bang}:${c}`)
    );
  };
  const coQuyenTamTru = coQuyen('tam_tru_tam_vang:r');
  const [sapHetHan, setSapHetHan] = useState([]);

  useEffect(() => {
    if (!coQuyenTamTru) return;
    const ctrl = new AbortController();
    apiFetch('/api/tam-tru/sap-het-han?soNgay=7', { signal: ctrl.signal })
      .then((rows) => { if (!ctrl.signal.aborted) setSapHetHan(rows); })
      .catch(() => {});
    return () => ctrl.abort();
  }, [coQuyenTamTru, liveTick]);

  return (
    <div>
      <div className="page-header">
        <h1>Xin chào, {user.hoTen}</h1>
        <span className="badge">{user.tenVaiTro}</span>
      </div>

      {tongQuan && (
        <div className="stats">
          <div className="stat-card">
            <div className="label">Tổng số căn hộ</div>
            <div className="value">{tongQuan.soCanHo}</div>
          </div>
          <div className="stat-card">
            <div className="label">Tổng số hộ</div>
            <div className="value">{tongQuan.soHo}</div>
          </div>
          <div className="stat-card">
            <div className="label">Nhân khẩu đang ở</div>
            <div className="value">{tongQuan.soNhanKhau}</div>
          </div>
          <div className="stat-card">
            <div className="label">Tài khoản BQT</div>
            <div className="value">{tongQuan.soTaiKhoan}</div>
          </div>
        </div>
      )}

      {sapHetHan.length > 0 && (
        <div className="card" style={{ borderLeft: '4px solid #f59e0b' }}>
          <h2>Cảnh báo tạm trú / tạm vắng sắp hết hạn trong 7 ngày tới ({sapHetHan.length})</h2>
          <table>
            <thead>
              <tr><th>Hộ / Căn hộ</th><th>Nhân khẩu</th><th>Loại</th><th>Hết hạn</th><th>Địa điểm</th></tr>
            </thead>
            <tbody>
              {sapHetHan.map((t) => (
                <tr key={t.id}>
                  <td><Link to={`/ho/${t.hoId}`}><strong>{t.maHo}</strong></Link> ({t.maCanHo})</td>
                  <td>{t.maNhanKhau} — {t.hoTen}</td>
                  <td><span className="badge">{t.tenLoai}</span></td>
                  <td><strong style={{ color: '#b45309' }}>{t.denNgay}</strong></td>
                  <td>{t.diaDiem || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <div className="card">
        <h2>Chức năng hệ thống BlueMoon</h2>
        <div className="actions" style={{ flexWrap: 'wrap' }}>
          {coQuyen('can_ho:r') && <Link className="btn" to="/can-ho">Quản lý căn hộ</Link>}
          {coQuyen('ho:r') && <Link className="btn" to="/ho">Hộ &amp; nhân khẩu</Link>}
          {coQuyen('nhan_khau:r') && coQuyen('tam_tru_tam_vang:r') && <Link className="btn" to="/tra-cuu">Tra cứu cư dân</Link>}
          {coQuyen('khoan_thu:r') && <Link className="btn" to="/khoan-thu">Khoản thu &amp; kỳ thu</Link>}
          {coQuyen('lan_nop:r') && <Link className="btn" to="/nop-tien">Nộp tiền &amp; đóng góp</Link>}
          {coQuyen('khoan_phai_thu:r') && coQuyen('ky_thu:r') && coQuyen('khoan_thu:r') && <Link className="btn" to="/cong-no">Hộ còn thiếu</Link>}
          {coQuyen('lan_nop:r') && coQuyen('dong_gop:r') && <Link className="btn" to="/thong-ke">Thống kê thực thu</Link>}
          {coQuyen('tai_khoan:r') && <Link className="btn secondary" to="/tai-khoan">Tài khoản &amp; vai trò</Link>}
          {coQuyen('nhat_ky_kiem_toan:r') && <Link className="btn secondary" to="/nhat-ky">Nhật ký kiểm toán</Link>}
          <Link className="btn secondary" to="/ca-nhan">Thông tin cá nhân</Link>
        </div>
      </div>
    </div>
  );
}
