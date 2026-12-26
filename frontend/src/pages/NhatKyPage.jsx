import React, { useState } from 'react';
import { DauTrang } from '../giaoDien.jsx';
import { hienThoiDiem } from '../ngayGio.js';
import { PhanTrang, useDanhSach } from '../PhanTrang.jsx';
import { doiThanhChu } from '../quyen.js';

const VIEC = {
  AP_DUNG_LAI_KHOAN_THU: 'Áp dụng lại khoản thu', CAP_LAI_MAT_KHAU: 'Cấp lại mật khẩu', CHAN_DANG_NHAP: 'Chặn đăng nhập',
  CHOT_KY_THU: 'Chốt sổ kỳ thu', DANG_NHAP_SAI: 'Đăng nhập sai', DIEU_CHINH_LAN_NOP: 'Điều chỉnh phiếu thu',
  DIEU_CHINH_PHAI_THU: 'Điều chỉnh số phải thu', DOI_CHU_HO: 'Đổi chủ hộ', DOI_DON_GIA: 'Đổi đơn giá',
  DOI_MAT_KHAU: 'Đổi mật khẩu', DOI_VAI_TRO: 'Đổi vai trò', DONG_HO: 'Đóng hộ', DUNG_TAM_TRU: 'Dừng tạm trú, tạm vắng',
  HUY_DONG_GOP: 'Hủy phiếu đóng góp', HUY_KY_THU: 'Hủy kỳ thu', HUY_LAN_NOP: 'Hủy phiếu thu', KHOA_TAI_KHOAN: 'Khóa tài khoản',
  MO_CHOT_KY_THU: 'Mở lại sổ kỳ thu', MO_KHOA_TAI_KHOAN: 'Mở khóa tài khoản', NGUNG_KHOAN_THU: 'Ngừng khoản thu', NHAP_HO: 'Nhập hộ',
  SUA_NHAN_KHAU: 'Sửa nhân khẩu', SUA_VAI_TRO: 'Sửa vai trò', TACH_HO: 'Tách hộ', TAO_TAI_KHOAN: 'Tạo tài khoản', TAO_VAI_TRO: 'Tạo vai trò',
};
const VAI_TRO = { QUAN_TRI: 'Quản trị viên', CAN_BO_CU_DAN: 'Cán bộ cư dân', CAN_BO_THU_PHI: 'Cán bộ thu phí', THU_QUY: 'Thủ quỹ', CHI_XEM: 'Chỉ xem' };
const NGUOI = { system: 'Hệ thống', 'he-thong': 'Hệ thống' };
const doiTen = (chu) => (chu || '').replace(/\b[A-Z]+(?:_[A-Z]+)+\b/g, ma => VAI_TRO[ma] || ma).replaceAll('->', '→');
const laVaiTro = (n) => n.hanhDong === 'TAO_VAI_TRO' || n.hanhDong === 'SUA_VAI_TRO';

export default function NhatKyPage({ liveTick }) {
  const [err, setErr] = useState('');
  const data = useDanhSach('/api/nhat-ky', liveTick, setErr);

  return (
    <div>
      <DauTrang ten="Nhật ký" />
      {err && <div className="alert error">{err}</div>}
      <div className="card">
        <table>
          <thead>
            <tr><th>Thời điểm</th><th>Người làm</th><th>Việc</th><th>Đối tượng</th><th>Chi tiết</th></tr>
          </thead>
          <tbody>
            {data.list.map((n) => (
              <tr key={n.id}>
                <td>{hienThoiDiem(n.thoiDiem)}</td>
                <td>{NGUOI[n.nguoiThucHien] || n.nguoiThucHien}</td>
                <td>{VIEC[n.hanhDong] || n.hanhDong}</td>
                <td>{doiTen(n.doiTuong)}</td>
                <td className="dai">{laVaiTro(n) ? doiThanhChu(n.chiTiet) : doiTen(n.chiTiet)}</td>
              </tr>
            ))}
            {data.trong && <tr><td colSpan={5} className="trong">Chưa có nhật ký nào.</td></tr>}
          </tbody>
        </table>
        <PhanTrang data={data} />
      </div>
    </div>
  );
}
