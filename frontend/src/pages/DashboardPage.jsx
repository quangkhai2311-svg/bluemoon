import React from 'react';
import { Link } from 'react-router-dom';

export default function DashboardPage({ user, tongQuan }) {
  const coQuyen = (yeuCau) => {
    const [bang, hanhDong] = yeuCau.split(':');
    return [...hanhDong].every(
      (c) => user.quyen.includes(`perm:*:${c}`) || user.quyen.includes(`perm:${bang}:${c}`)
    );
  };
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

      <div className="card">
        <h2>Chức năng hệ thống BlueMoon (Sprint 1–3 REST API + React)</h2>
        <div className="actions" style={{ flexWrap: 'wrap' }}>
          {coQuyen('can_ho:r') && <Link className="btn" to="/can-ho">Quản lý căn hộ</Link>}
          {coQuyen('ho:r') && <Link className="btn" to="/ho">Hộ &amp; nhân khẩu</Link>}
          {coQuyen('nhan_khau:r') && <Link className="btn" to="/tra-cuu">Tra cứu cư dân</Link>}
          {coQuyen('khoan_thu:r') && <Link className="btn" to="/khoan-thu">Khoản thu &amp; kỳ thu</Link>}
          {coQuyen('lan_nop:r') && <Link className="btn" to="/nop-tien">Nộp tiền &amp; đóng góp</Link>}
          {coQuyen('khoan_phai_thu:r') && <Link className="btn" to="/cong-no">Hộ còn thiếu</Link>}
          {coQuyen('lan_nop:r') && coQuyen('dong_gop:r') && <Link className="btn" to="/thong-ke">Thống kê thực thu</Link>}
          {coQuyen('tai_khoan:r') && <Link className="btn secondary" to="/tai-khoan">Tài khoản &amp; vai trò</Link>}
          <Link className="btn secondary" to="/ca-nhan">Thông tin cá nhân</Link>
        </div>
      </div>
    </div>
  );
}
