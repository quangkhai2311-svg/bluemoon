import React, { useState } from 'react';
import { ChuyenTrang, useTrangBaoCao } from '../PhanTrang.jsx';
import { Link } from 'react-router-dom';
import { DauTrang } from '../giaoDien.jsx';
import { hienNgay } from '../ngayGio.js';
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
      <DauTrang ten="Tra cứu cư dân" />

      {err && <div className="alert error">{err}</div>}

      <div className="khung-nhap">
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
                <option value="">Mọi người đang ở</option>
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
        <div className="dau-khoi">
          <h2>{data && !page && !hasNext ? `${list.length} nhân khẩu` : 'Kết quả'}</h2>
          {coQuyenXuat && <div className="actions" style={{ margin: 0 }}>
            <button type="button" className="secondary sm" disabled={!path} onClick={() => xuat(false)}>Xuất Excel trang này</button>
            <button type="button" className="secondary sm" disabled={!path} onClick={() => xuat(true)}>Xuất Excel tất cả</button>
          </div>}
        </div>
        <table>
          <thead>
            <tr>
              <th>Mã</th>
              <th>Họ tên</th>
              <th>Ngày sinh</th>
              <th>Giới tính</th>
              {coQuyenXemCccd && <th>Số CCCD</th>}
              <th>Quan hệ</th>
              <th>Hộ</th>
              <th>Căn hộ</th>
              <th>Cư trú</th>
              <th>Thời hạn, địa điểm</th>
            </tr>
          </thead>
          <tbody>
            {list.map((n) => (
              <tr key={n.id}>
                <td><strong>{n.maNhanKhau}</strong></td>
                <td>{n.hoTen}</td>
                <td>{hienNgay(n.ngaySinh)}</td>
                <td>{n.tenGioiTinh || '—'}</td>
                {coQuyenXemCccd && <td>{n.soCccd || '—'}</td>}
                <td>{n.quanHeChuHo || '—'}</td>
                <td><Link to={`/ho/${n.hoId}`}>{n.maHo}</Link></td>
                <td>{n.maCanHo}</td>
                <td>{n.tenLoai}</td>
                <td className="dai">{[n.thoiHan, n.diaDiem].filter(Boolean).join(', ') || '—'}</td>
              </tr>
            ))}
            {data?.length === 0 && (
              <tr><td colSpan={coQuyenXemCccd ? 10 : 9} className="trong">Không tìm thấy nhân khẩu nào khớp tiêu chí.</td></tr>
            )}
          </tbody>
        </table>
        <ChuyenTrang trang={page} con={hasNext} onDoi={changePage} />
      </div>
    </div>
  );
}
