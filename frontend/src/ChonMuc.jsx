import React, { useEffect, useRef, useState } from 'react';
import { PhanTrang, SO_MUC_O_CHON, useDanhSach } from './PhanTrang.jsx';

const MAC_DINH = () => true;

/**
 * Ô chọn có tìm kiếm. Gõ đúng trọn một mã thì được chọn luôn; gõ một phần thì danh sách chỉ còn các mục khớp.
 * duong: từ khóa → địa chỉ API. ma: các mã của một mục. chu: dòng hiện trong danh sách. loc: chỉ hiện mục dùng được.
 */
export default function ChonMuc({ duong, ma, chu, nhanTim, goiY, trong, value, onChange, liveTick, disabled, onError, loc = MAC_DINH, nhan, id }) {
  const [q, setQ] = useState('');
  const [query, setQuery] = useState('');
  const daTuChon = useRef('');
  useEffect(() => {
    const timer = setTimeout(() => setQuery(q.trim()), 220);
    return () => clearTimeout(timer);
  }, [q]);
  // Chọn lại đúng mục đang chọn thì không báo: trang sẽ xóa dữ liệu cũ mà không có gì mới để tải.
  const doi = id => { if (id !== value) onChange(id); };
  const data = useDanhSach(duong(encodeURIComponent(query)), liveTick, onError, SO_MUC_O_CHON);
  useEffect(() => {
    // Đang gõ dở thì danh sách vẫn là của từ khóa trước, chưa dùng được.
    if (disabled || !data.ready || q.trim() !== query) return;
    const ds = data.list.filter(loc);
    if (value && !ds.some(x => String(x.id) === value)) onChange('');
    // Mỗi lần gõ chỉ tự chọn một lần: người dùng bỏ chọn thì thôi.
    if (value || !query || daTuChon.current === query) return;
    const dung = ds.filter(x => ma(x).some(m => m?.toLowerCase() === query.toLowerCase()));
    if (dung.length === 1) {
      daTuChon.current = query;
      onChange(String(dung[0].id));
    }
  }, [data.list, data.ready, value, disabled, onChange, loc, q, query, ma]);
  return (
    <>
      <input aria-label={nhanTim} placeholder={goiY} value={q} disabled={disabled}
             onKeyDown={e => { if (e.key === 'Enter') e.preventDefault(); /* đang tìm, chưa phải lưu form */ }}
             onChange={e => {
               setQ(e.target.value);
               daTuChon.current = '';
               doi('');
               if (data.page) data.changePage(0);
             }} />
      <select id={id} aria-label={nhan} value={value} disabled={disabled || !data.ready || q.trim() !== query} onChange={e => doi(e.target.value)}>
        <option value="">{data.trong && query ? 'Không có mục nào khớp' : trong}</option>
        {data.list.filter(loc).map(x => <option key={x.id} value={x.id}>{chu(x)}</option>)}
      </select>
      <PhanTrang data={data} disabled={disabled} onChange={doi} />
    </>
  );
}
