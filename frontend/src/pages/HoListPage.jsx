import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { PhanTrang, useDanhSach, SO_MUC_O_CHON } from '../PhanTrang.jsx';
import { apiDownload, apiFetch } from '../api.js';
import { DauTrang } from '../giaoDien.jsx';
import { useMotLan } from '../motLan.js';

const EMPTY = { maHo: '', canHoId: '', nguoiDaiDien: '', soDienThoai: '' };

export default function HoListPage({ coQuyenSua, coQuyenXemCanHo = true, coQuyenXuat, coQuyenChiTiet = true, liveTick }) {
  const [mo, setMo] = useState(false);
  const [kieu, setKieu] = useState('CHUA');
  const [query, setQuery] = useState('');
  const [q, setQ] = useState('');
  const [form, setForm] = useState(EMPTY);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [fieldErr, setFieldErr] = useState({});
  const [dangGui, motLan] = useMotLan();

  const data = useDanhSach('/api/ho' + query, liveTick, setErr);
  const canHo = useDanhSach(coQuyenSua && coQuyenXemCanHo ? '/api/can-ho' : null, liveTick, setErr, SO_MUC_O_CHON);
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
      <DauTrang ten="Hộ gia đình">
        {coQuyenSua && coQuyenXemCanHo && <button type="button" aria-expanded={mo} onClick={() => setMo(!mo)}>Thêm hộ</button>}
        <form onSubmit={search} role="search">
          <select aria-label="Kiểu tìm" value={kieu} onChange={e => setKieu(e.target.value)}>
            <option value="CHUA">Tìm tất cả</option>
            <option value="DUNG_MA">Đúng mã hộ</option>
            <option value="DAU_MA">Mã hộ bắt đầu bằng</option>
          </select>
          <input aria-label="Tìm hộ" value={q} onChange={(e) => setQ(e.target.value)} placeholder="Tìm mã hộ, căn hộ, người đại diện" />
          <button type="submit" className="secondary">Tìm</button>
        </form>
        {coQuyenXuat && <button type="button" className="secondary" onClick={xuat}>Xuất Excel</button>}
      </DauTrang>

      {msg && <div className="alert success">{msg}</div>}
      {err && <div className="alert error">{err}</div>}

      {coQuyenSua && coQuyenXemCanHo && mo && (
        <div className="khung-nhap">
          <h2>Hộ mới</h2>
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
                  <option value="">Chọn căn hộ</option>
                  {canHo.list.map((c) => (
                    <option key={c.id} value={c.id}>{c.maCanHo}, {c.dienTich} m²</option>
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
              <button type="submit" disabled={dangGui}>Lưu hộ</button>
              <button type="button" className="secondary" onClick={() => setMo(false)}>Đóng</button>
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
              <th className="so">Diện tích</th>
              <th>Người đại diện</th>
              <th>Điện thoại</th>
              {coQuyenChiTiet && <th aria-label="Thao tác" />}
            </tr>
          </thead>
          <tbody>
            {list.map((h) => (
              <tr key={h.id}>
                <td><strong>{h.maHo}</strong>{h.ngayDong && <span className="badge">, đã đóng</span>}</td>
                <td>{h.maCanHo}</td>
                <td className="so">{h.dienTich} m²</td>
                <td>{h.nguoiDaiDien}</td>
                <td>{h.soDienThoai || '—'}</td>
                {coQuyenChiTiet && <td className="viec"><Link to={`/ho/${h.id}`}>Xem hộ</Link></td>}
              </tr>
            ))}
            {data.trong && (
              <tr><td colSpan={6} className="trong">Không tìm thấy hộ nào.</td></tr>
            )}
          </tbody>
        </table>
        <PhanTrang data={data} />
      </div>
    </div>
  );
}
