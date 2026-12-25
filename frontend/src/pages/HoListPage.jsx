import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { PhanTrang, useDanhSach } from '../PhanTrang.jsx';
import { apiDownload, apiFetch } from '../api.js';
import { useMotLan } from '../motLan.js';

const EMPTY = { maHo: '', canHoId: '', nguoiDaiDien: '', soDienThoai: '' };

export default function HoListPage({ coQuyenSua, coQuyenXemCanHo = true, coQuyenXuat, coQuyenChiTiet = true, liveTick }) {
  const [kieu, setKieu] = useState('CHUA');
  const [query, setQuery] = useState('');
  const [q, setQ] = useState('');
  const [form, setForm] = useState(EMPTY);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [fieldErr, setFieldErr] = useState({});
  const [dangGui, motLan] = useMotLan();

  const data = useDanhSach('/api/ho' + query, liveTick, setErr);
  const canHo = useDanhSach(coQuyenSua && coQuyenXemCanHo ? '/api/can-ho' : null, liveTick, setErr);
  const { list } = data;

  function search(e) {
    e.preventDefault();
    setQuery('?' + new URLSearchParams({ q: q.trim(), kieu }));
    data.changePage(0);
  }

  const xuat = async () => {
    setErr('');
    try {
      await apiDownload('/api/ho/xuat' + query, 'danh-sach-ho.xlsx');
    } catch (e) {
      setErr(e.message);
    }
  };

  const submit = (e) => {
    e.preventDefault();
    return motLan(async () => {
      setMsg('');
      setErr('');
      setFieldErr({});
      try {
        const created = await apiFetch('/api/ho', {
          method: 'POST',
          body: JSON.stringify({
            maHo: form.maHo,
            canHoId: form.canHoId ? Number(form.canHoId) : null,
            nguoiDaiDien: form.nguoiDaiDien,
            soDienThoai: form.soDienThoai,
          }),
        });
        setMsg(`Đã thêm hộ ${created.maHo}`);
        setForm(EMPTY);
        data.reload();
      } catch (e2) {
        setErr(e2.message);
        setFieldErr(e2.loi || {});
      }
    });
  };

  return (
    <div>
      <div className="page-header">
        <h1>Quản lý hộ gia đình (US-002)</h1>
        <form onSubmit={search} style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          <select aria-label="Kiểu tìm" value={kieu} onChange={e => setKieu(e.target.value)}>
            <option value="CHUA">Tìm tất cả</option>
            <option value="DUNG_MA">Đúng mã hộ</option>
            <option value="DAU_MA">Bắt đầu bằng mã hộ</option>
          </select>
          <input
            value={q}
            onChange={(e) => setQ(e.target.value)}
            placeholder="Tìm mã hộ, căn hộ, người đại diện..."
            style={{ padding: '7px 10px', borderRadius: 6, border: '1px solid #cbd5e1', minWidth: 250 }}
          />
          <button type="submit" className="secondary">Tìm</button>
          {coQuyenXuat && <button type="button" onClick={xuat}>Xuất Excel (.xlsx)</button>}
        </form>
      </div>

      {msg && <div className="alert success">{msg}</div>}
      {err && <div className="alert error">{err}</div>}

      {coQuyenSua && coQuyenXemCanHo && (
        <div className="card">
          <h2>Thêm hộ mới</h2>
          <form onSubmit={submit}>
            <div className="grid-2">
              <div className="field">
                <label>Mã hộ *</label>
                <input value={form.maHo} onChange={(e) => setForm({ ...form, maHo: e.target.value })} placeholder="VD: H001" />
                {fieldErr.maHo && <span className="err">{fieldErr.maHo}</span>}
              </div>
              <div className="field">
                <label>Căn hộ *</label>
                <select value={form.canHoId} onChange={(e) => setForm({ ...form, canHoId: e.target.value })}>
                  <option value="">-- Chọn căn hộ --</option>
                  {canHo.list.map((c) => (
                    <option key={c.id} value={c.id}>{c.maCanHo} ({c.dienTich} m²)</option>
                  ))}
                </select>
                <PhanTrang data={canHo} onChange={() => setForm({ ...form, canHoId: '' })} />
                {fieldErr.canHoId && <span className="err">{fieldErr.canHoId}</span>}
              </div>
              <div className="field">
                <label>Người đại diện *</label>
                <input value={form.nguoiDaiDien} onChange={(e) => setForm({ ...form, nguoiDaiDien: e.target.value })} />
                {fieldErr.nguoiDaiDien && <span className="err">{fieldErr.nguoiDaiDien}</span>}
              </div>
              <div className="field">
                <label>Số điện thoại</label>
                <input value={form.soDienThoai} onChange={(e) => setForm({ ...form, soDienThoai: e.target.value })} />
                {fieldErr.soDienThoai && <span className="err">{fieldErr.soDienThoai}</span>}
              </div>
            </div>
            <div className="actions">
              <button type="submit" disabled={dangGui}>Thêm hộ</button>
            </div>
          </form>
        </div>
      )}

      <div className="card">
        <table>
          <thead>
            <tr>
              <th>Mã hộ</th>
              <th>Căn hộ</th>
              <th>Diện tích</th>
              <th>Người đại diện</th>
              <th>Điện thoại</th>
              {coQuyenChiTiet && <th>Chi tiết</th>}
            </tr>
          </thead>
          <tbody>
            {list.map((h) => (
              <tr key={h.id}>
                <td><strong>{h.maHo}</strong>{h.ngayDong && <> <span className="badge">Đã đóng</span></>}</td>
                <td>{h.maCanHo}</td>
                <td>{h.dienTich} m²</td>
                <td>{h.nguoiDaiDien}</td>
                <td>{h.soDienThoai || '—'}</td>
                {coQuyenChiTiet && <td><Link className="btn secondary sm" to={`/ho/${h.id}`}>Nhân khẩu &amp; biến động</Link></td>}
              </tr>
            ))}
            {data.trong && (
              <tr><td colSpan={6} style={{ color: '#64748b' }}>Không tìm thấy hộ nào.</td></tr>
            )}
          </tbody>
        </table>
        <PhanTrang data={data} />
      </div>
    </div>
  );
}
