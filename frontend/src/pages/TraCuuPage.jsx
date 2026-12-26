import React, { useState } from 'react';
import { useTrangBaoCao } from '../PhanTrang.jsx';
import { Link } from 'react-router-dom';
import { apiDownload } from '../api.js';

export default function TraCuuPage({ coQuyenXuat, coQuyenXemCccd = coQuyenXuat, liveTick }) {
  const [filter, setFilter] = useState({ maHo: '', maCanHo: '', hoTen: '', loai: '' });
  const [err, setErr] = useState('');

  function buildQuery(f) {
    const p = new URLSearchParams();
    if (f.maHo.trim()) p.set('maHo', f.maHo.trim());
    if (f.maCanHo.trim()) p.set('maCanHo', f.maCanHo.trim());
    if (f.hoTen.trim()) p.set('hoTen', f.hoTen.trim());
    if (f.loai) p.set('loai', f.loai);
    const qs = p.toString();
    return qs ? `?${qs}` : '';
  }

  const pathFor = f => `/api/nhan-khau${buildQuery(f)}`;
  const { data, path, page, size, hasNext, load, changePage } =
    useTrangBaoCao(pathFor(filter), liveTick, null, setErr);
  const list = data || [];

  const xuat = async (caDanhSach) => {
    if (!path) return;
    setErr('');
    try {
      const loc = new URLSearchParams(path.split('?')[1]);
      if (!caDanhSach) {
        loc.set('page', page);
        loc.set('size', size);
      }
      const qs = loc.toString();
      await apiDownload('/api/nhan-khau/xuat' + (qs ? '?' + qs : ''), 'danh-sach-nhan-khau.xlsx');
    } catch (e) {
      setErr(e.message);
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1>Tra cứu cư dân (US-007)</h1>
        {coQuyenXuat && <div className="actions">
          <button disabled={!path} onClick={() => xuat(false)}>Xuất Excel trang này</button>
          <button className="secondary" disabled={!path} onClick={() => xuat(true)}>Xuất toàn bộ kết quả lọc</button>
        </div>}
      </div>

      {err && <div className="alert error">{err}</div>}

      <div className="card">
        <form onSubmit={(e) => { e.preventDefault(); load(pathFor(filter)); }}>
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
                load(pathFor(reset));
              }}
            >
              Xóa lọc
            </button>
          </div>
        </form>
      </div>

      <div className="card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
          <h2 style={{ margin: 0 }}>Kết quả trang {page + 1}{data && ` (${list.length} nhân khẩu)`}</h2>
          <div style={{ display: 'flex', gap: 6 }}>
            <button className="secondary sm" disabled={page === 0} onClick={() => changePage(page - 1)}>
              ← Trang trước
            </button>
            <button className="secondary sm" disabled={!hasNext} onClick={() => changePage(page + 1)}>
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
              {coQuyenXemCccd && <th>Số CCCD</th>}
              <th>Quan hệ chủ hộ</th>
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
                {coQuyenXemCccd && <td>{n.soCccd || '—'}</td>}
                <td>{n.quanHeChuHo || '—'}</td>
                <td><Link to={`/ho/${n.hoId}`}>{n.maHo}</Link> ({n.maCanHo})</td>
                <td><span className="badge">{n.tenLoai}</span></td>
                <td>{[n.thoiHan, n.diaDiem].filter(Boolean).join(' · ') || '—'}</td>
              </tr>
            ))}
            {data?.length === 0 && (
              <tr><td colSpan={coQuyenXemCccd ? 9 : 8} style={{ color: '#64748b' }}>Không tìm thấy nhân khẩu nào khớp tiêu chí.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
