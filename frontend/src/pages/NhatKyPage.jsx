import React, { useState } from 'react';
import { hienThoiDiem } from '../ngayGio.js';
import { PhanTrang, useDanhSach } from '../PhanTrang.jsx';

export default function NhatKyPage({ liveTick }) {
  const [err, setErr] = useState('');
  const data = useDanhSach('/api/nhat-ky', liveTick, setErr);

  return (
    <div>
      <div className="page-header">
        <h1>Nhật ký kiểm toán (Audit Log)</h1>
      </div>

      {err && <div className="alert error">{err}</div>}

      <div className="card">
        <p style={{ color: '#64748b', marginTop: 0 }}>
          Ghi nhận bất biến các thao tác nhạy cảm: hủy phiếu thu/đóng góp, đổi chủ hộ, khóa/mở tài khoản, đổi vai trò.
        </p>
        <table>
          <thead>
            <tr>
              <th>Thời điểm</th>
              <th>Người thực hiện</th>
              <th>Hành động</th>
              <th>Đối tượng</th>
              <th>Chi tiết</th>
            </tr>
          </thead>
          <tbody>
            {data.list.map((n) => (
              <tr key={n.id}>
                <td>{hienThoiDiem(n.thoiDiem)}</td>
                <td><strong>{n.nguoiThucHien}</strong></td>
                <td><span className="badge">{n.hanhDong}</span></td>
                <td><code>{n.doiTuong}</code></td>
                <td className="dai">{n.chiTiet}</td>
              </tr>
            ))}
            {data.trong && (
              <tr><td colSpan={5} style={{ color: '#64748b' }}>Chưa có nhật ký kiểm toán nào.</td></tr>
            )}
          </tbody>
        </table>
        <PhanTrang data={data} />
      </div>
    </div>
  );
}
