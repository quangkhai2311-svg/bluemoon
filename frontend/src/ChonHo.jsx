import React, { useEffect, useState } from 'react';
import { PhanTrang, SO_MUC_O_CHON, useDanhSach } from './PhanTrang.jsx';

const MAC_DINH = () => true;

/** Ô chọn hộ có tìm kiếm. loc: chỉ hiện những hộ dùng được cho thao tác. */
export default function ChonHo({ value, onChange, liveTick, disabled, onError, loc = MAC_DINH, nhan }) {
  const [q, setQ] = useState('');
  const [query, setQuery] = useState('');
  useEffect(() => {
    const timer = setTimeout(() => setQuery(q.trim()), 220);
    return () => clearTimeout(timer);
  }, [q]);
  const data = useDanhSach('/api/ho?q=' + encodeURIComponent(query), liveTick, onError, SO_MUC_O_CHON);
  useEffect(() => {
    if (!disabled && value && data.ready && !data.list.filter(loc).some(h => String(h.id) === value)) onChange('');
  }, [data.list, data.ready, value, disabled, onChange, loc]);
  return (
    <>
      <input aria-label="Tìm hộ" placeholder="Tìm mã hộ, căn hộ hoặc tên" value={q}
             disabled={disabled} onChange={e => {
               setQ(e.target.value);
               onChange('');
               if (data.page) data.changePage(0);
             }} />
      <select aria-label={nhan} value={value} disabled={disabled || !data.ready || q.trim() !== query} onChange={e => onChange(e.target.value)}>
        <option value="">Chọn hộ</option>
        {data.list.filter(loc).map(h => <option key={h.id} value={h.id}>{h.maHo}, căn {h.maCanHo}, {h.nguoiDaiDien}{h.ngayDong ? ', đã đóng' : ''}</option>)}
      </select>
      <PhanTrang data={data} disabled={disabled} onChange={onChange} />
    </>
  );
}
