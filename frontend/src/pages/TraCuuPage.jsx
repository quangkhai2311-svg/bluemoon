import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { apiDownload, apiFetch } from '../api.js';

export default function TraCuuPage({ coQuyenXuat, liveTick }) {
  const [filter, setFilter] = useState({ maHo: '', maCanHo: '', hoTen: '', loai: '' });
  const [page, setPage] = useState(0);
  const [list, setList] = useState([]);
  const [err, setErr] = useState('');

  const buildQuery = useCallback((f, pIdx = null) => {
    const p = new URLSearchParams();
    if (f.maHo.trim()) p.set('maHo', f.maHo.trim());
    if (f.maCanHo.trim()) p.set('maCanHo', f.maCanHo.trim());
    if (f.hoTen.trim()) p.set('hoTen', f.hoTen.trim());
    if (f.loai) p.set('loai', f.loai);
    if (pIdx !== null) {
      p.set('page', String(pIdx));
      p.set('size', '100');
    }
    const qs = p.toString();
    return qs ? `?${qs}` : '';
  }, []);

  const load = useCallback(async (f = filter, pIdx = page) => {
    setErr('');
    try {
      setList(await apiFetch(`/api/nhan-khau${buildQuery(f, pIdx)}`));
    } catch (e) {
      setErr(e.message);
    }
  }, [buildQuery, filter, page]);

  useEffect(() => {
    load();
  }, [liveTick]); // eslint-disable-line react-hooks/exhaustive-deps

  const xuat = async () => {
    setErr('');
    try {
      await apiDownload(`/api/nhan-khau/xuat${buildQuery(filter)}`, 'danh-sach-nhan-khau.xlsx');
    } catch (e) {
      setErr(e.message);
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1>Tra cứu cư dân (US-007)</h1>
        {coQuyenXuat && <button onClick={xuat}>Xuất Excel (.xlsx)</button>}
      </div>

      {err && <div className="alert error">{err}</div>}

      <div className="card">
        <form onSubmit={(e) => { e.preventDefault(); setPage(0); load(filter, 0); }}>
          <div className="grid-2">
            <div className="field">
              <label>Mã hộ</label>
              <input value={filter.maHo} onChange={(e) => setFilter({ ...filter, maHo: e.target.value })} placeholder="VD: H001" />
            </div>
            <div className="field">
              <label>Mã căn hộ</label>
              <input value={filter.maCanHo} onChange={(e) => setFilter({ ...filter, maCanHo: e.target.value })} placeholder="VD: A201" />
            </div>
            <div className="field">
              <label>Họ tên</label>
              <input value={filter.hoTen} onChange={(e) => setFilter({ ...filter, hoTen: e.target.value })} placeholder="VD: Nguyễn Văn An" />
            </div>
            <div className="field">
              <label>Loại cư trú</label>
              <select value={filter.loai} onChange={(e) => setFilter({ ...filter, loai: e.target.value })}>
                <option value="">Tất cả đang ở</option>
                <option value="THUONG_TRU">Thường trú</option>
                <option value="TAM_TRU">Tạm trú</option>
                <option value="TAM_VANG">Tạm vắng</option>
                <option value="DA_CHUYEN_DI">Đã chuyển đi</option>
              </select>
            </div>
          </div>
          <div className="actions">
            <button type="submit">Lọc danh sách</button>
            <button
              type="button"
              className="secondary"
              onClick={() => {
                const reset = { maHo: '', maCanHo: '', hoTen: '', loai: '' };
                setFilter(reset);
                setPage(0);
                load(reset, 0);
              }}
            >
              Xóa lọc
            </button>
          </div>
        </form>
      </div>

      <div className="card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
          <h2 style={{ margin: 0 }}>Kết quả trang {page + 1} ({list.length} nhân khẩu)</h2>
          <div style={{ display: 'flex', gap: 6 }}>
            <button className="secondary sm" disabled={page === 0} onClick={() => { const p = page - 1; setPage(p); load(filter, p); }}>
              ← Trang trước
            </button>
            <button className="secondary sm" disabled={list.length < 100} onClick={() => { const p = page + 1; setPage(p); load(filter, p); }}>
              Trang sau →
            </button>
          </div>
        </div>
        <table>
          <thead>
            <tr>
              <th>Mã NK</th>
              <th>Họ tên</th>
              <th>Ngày sinh</th>
              <th>Giới tính</th>
              <th>Hộ / Căn hộ</th>
              <th>Loại cư trú</th>
              <th>Thời hạn / Địa điểm</th>
            </tr>
          </thead>
          <tbody>
            {list.map((n) => (
              <tr key={n.id}>
                <td><strong>{n.maNhanKhau}</strong></td>
                <td>{n.hoTen}</td>
                <td>{n.ngaySinh}</td>
                <td>{n.tenGioiTinh || '—'}</td>
                <td><Link to={`/ho/${n.hoId}`}>{n.maHo}</Link> ({n.maCanHo})</td>
                <td><span className="badge">{n.tenLoai}</span></td>
                <td>{[n.thoiHan, n.diaDiem].filter(Boolean).join(' · ') || '—'}</td>
              </tr>
            ))}
            {list.length === 0 && (
              <tr><td colSpan={7} style={{ color: '#64748b' }}>Không tìm thấy nhân khẩu nào khớp tiêu chí.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
