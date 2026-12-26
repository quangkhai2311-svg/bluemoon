/**
 * Bảng quyền hiện cho người dùng. Máy chủ lưu quyền thành chuỗi "bảng:rwe" (r xem, w thêm và sửa, e việc riêng của bảng đó);
 * người dùng chỉ thấy tên nghiệp vụ và ô tick.
 */
export const NHOM_QUYEN = [
  { ten: 'Cư dân', muc: [
    { bang: 'can_ho', ten: 'Căn hộ' },
    { bang: 'ho', ten: 'Hộ gia đình' },
    { bang: 'nhan_khau', ten: 'Nhân khẩu', rieng: 'Xuất Excel' },
    { bang: 'bien_dong', ten: 'Lịch sử biến động' },
    { bang: 'tam_tru_tam_vang', ten: 'Tạm trú, tạm vắng' },
  ] },
  { ten: 'Thu phí', muc: [
    { bang: 'khoan_thu', ten: 'Khoản thu' },
    { bang: 'ky_thu', ten: 'Kỳ thu', rieng: 'Lập kỳ' },
    { bang: 'khoan_phai_thu', ten: 'Số phải thu', rieng: 'Xuất Excel' },
    { bang: 'lan_nop', ten: 'Phiếu thu', rieng: 'Xuất Excel' },
    { bang: 'dot_dong_gop', ten: 'Đợt đóng góp' },
    { bang: 'dong_gop', ten: 'Phiếu đóng góp', rieng: 'Xuất Excel' },
  ] },
  { ten: 'Quản trị', muc: [
    { bang: 'tai_khoan', ten: 'Tài khoản', rieng: 'Khóa, cấp lại mật khẩu' },
    { bang: 'vai_tro', ten: 'Vai trò' },
    { bang: 'nhat_ky_kiem_toan', ten: 'Nhật ký', chiXem: true },
  ] },
];

function tach(chuoi) {
  const kq = new Map();
  for (const phan of (chuoi || '').split(',')) {
    const [bang, muc] = phan.trim().split(':');
    if (bang && muc) kq.set(bang, new Set([...(kq.get(bang) || []), ...(muc.includes('*') ? 'rwe' : muc)]));
  }
  return kq;
}

/** Quyền "*" là quyền trên mọi bảng. */
export function coTrongChuoi(chuoi, bang, kyTu) {
  const q = tach(chuoi);
  return !!(q.get(bang)?.has(kyTu) || q.get('*')?.has(kyTu));
}

/** Bật hoặc tắt một quyền. Sửa được thì phải xem được; thôi xem thì thôi cả sửa. Bảng khác, kể cả bảng lạ, giữ nguyên. */
export function datQuyen(chuoi, bang, kyTu, bat) {
  const q = tach(chuoi);
  const muc = q.get(bang) || new Set();
  if (bat) { muc.add('r'); muc.add(kyTu); } else if (kyTu === 'r') muc.clear(); else muc.delete(kyTu);
  q.set(bang, muc);
  return [...q].filter(([, m]) => m.size).map(([b, m]) => `${b}:${[...'rwe'].filter(c => m.has(c)).join('')}`).join(',');
}

/** "ho:rw,lan_nop:re" → "Hộ gia đình: xem, sửa; Phiếu thu: xem, xuất Excel". */
export function doiThanhChu(chuoi) {
  const muc = NHOM_QUYEN.flatMap(n => n.muc);
  return [...tach(chuoi)].map(([bang, q]) => {
    const m = muc.find(x => x.bang === bang);
    const viec = [q.has('r') && 'xem', q.has('w') && 'sửa', q.has('e') && (m?.rieng || 'việc riêng').toLowerCase().replace('excel', 'Excel')].filter(Boolean);
    return `${bang === '*' ? 'Tất cả' : m?.ten || bang}: ${viec.join(', ')}`;
  }).join('; ');
}
