import React from 'react';
import ChonMuc from './ChonMuc.jsx';

const duong = q => '/api/can-ho?trong=true&q=' + q;
const ma = c => [c.maCanHo];
const chu = c => `${c.maCanHo}, ${c.dienTich} m²`;

/** Ô chọn căn hộ chưa có hộ nào ở, dùng khi thêm hộ và tách hộ. */
export default function ChonCanHo(props) {
  return <ChonMuc {...props} duong={duong} ma={ma} chu={chu} nhanTim="Tìm căn hộ" goiY="Gõ mã căn hộ" trong="Chọn căn hộ" />;
}
