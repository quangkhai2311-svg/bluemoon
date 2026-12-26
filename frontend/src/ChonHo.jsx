import React from 'react';
import ChonMuc from './ChonMuc.jsx';

const duong = q => '/api/ho?q=' + q;
const ma = h => [h.maHo, h.maCanHo];
const chu = h => `${h.maHo}, căn ${h.maCanHo}, ${h.nguoiDaiDien}${h.ngayDong ? ', đã đóng' : ''}`;

/** Ô chọn hộ. loc: chỉ hiện những hộ dùng được cho thao tác. */
export default function ChonHo(props) {
  return <ChonMuc {...props} duong={duong} ma={ma} chu={chu} nhanTim="Tìm hộ" goiY="Tìm mã hộ, căn hộ hoặc tên" trong="Chọn hộ" />;
}
