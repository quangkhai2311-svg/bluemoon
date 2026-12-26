import React, { useState } from 'react';
import { PhanTrang, useDanhSach } from '../PhanTrang.jsx';
import { apiFetch } from '../api.js';
import { DauTrang, HienRa } from '../giaoDien.jsx';

const EMPTY = { maCanHo: '', tang: '', dienTich: '', ghiChu: '', phienBan: null };

export default function CanHoPage({ coQuyenSua, liveTick }) {
  const [form, setForm] = useState(EMPTY);
  const [mo, setMo] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [saving, setSaving] = useState(false);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [fieldErr, setFieldErr] = useState({});

  const data = useDanhSach('/api/can-ho', liveTick, setErr);
  const { list } = data;

  const submit = async (e) => {
    e.preventDefault();
    if (saving) return;
    setSaving(true);
    setMsg('');
    setErr('');
    setFieldErr({});
    const payload = {
      maCanHo: form.maCanHo,
      tang: form.tang === '' ? null : Number(form.tang),
      dienTich: form.dienTich === '' ? null : Number(form.dienTich),
      ghiChu: form.ghiChu,
      phienBan: form.phienBan,
    };
    try {
      if (editingId) {
        await apiFetch(`/api/can-ho/${editingId}`, { method: 'PUT', body: JSON.stringify(payload) });
        setMsg(`Đã sửa căn hộ ${form.maCanHo}`);
        setMo(false);
      } else {
        await apiFetch('/api/can-ho', { method: 'POST', body: JSON.stringify(payload) });
        setMsg(`Đã thêm căn hộ ${form.maCanHo}`);
      }
      setForm(EMPTY);
      setEditingId(null);
      data.reload();
    } catch (e2) {
      setErr(e2.message);
      setFieldErr(e2.loi || {});
    } finally {
      setSaving(false);
    }
  };

  const dong = () => { setMo(false); setEditingId(null); setForm(EMPTY); setFieldErr({}); };

  const startEdit = (c) => {
    setMo(true);
    setEditingId(c.id);
    setForm({
      maCanHo: c.maCanHo,
      tang: c.tang ?? '',
      dienTich: c.dienTich ?? '',
      ghiChu: c.ghiChu ?? '',
      phienBan: c.phienBan,
    });
    setMsg('');
    setErr('');
    setFieldErr({});
  };

  return (
    <div>
      <DauTrang ten="Căn hộ">
        {coQuyenSua && <button type="button" aria-expanded={mo && !editingId} onClick={() => { const dangMo = mo && !editingId; dong(); setMo(!dangMo); }}>Thêm căn hộ</button>}
      </DauTrang>

      {msg && <div className="alert success">{msg}</div>}
      {err && <div className="alert error">{err}</div>}

      {coQuyenSua && mo && (
        <HienRa key={editingId || 'moi'}>
        <div className="khung-nhap">
          <h2>{editingId ? `Sửa căn hộ ${form.maCanHo}` : 'Căn hộ mới'}</h2>
          <form onSubmit={submit}>
            <div className="grid-2">
              <div className="field">
                <label>Mã căn hộ *</label>
                <input
                  value={form.maCanHo}
                  disabled={!!editingId}
                  onChange={(e) => setForm({ ...form, maCanHo: e.target.value })}
                  placeholder="VD: A1203"
                />
                {fieldErr.maCanHo && <span className="err">{fieldErr.maCanHo}</span>}
              </div>
              <div className="field">
                <label>Tầng</label>
                <input
                  type="number"
                  value={form.tang}
                  onChange={(e) => setForm({ ...form, tang: e.target.value })}
                />
                {fieldErr.tang && <span className="err">{fieldErr.tang}</span>}
              </div>
              <div className="field">
                <label>Diện tích (m²) *</label>
                <input
                  type="number"
                  step="0.01"
                  value={form.dienTich}
                  onChange={(e) => setForm({ ...form, dienTich: e.target.value })}
                  placeholder="VD: 75.5"
                />
                {fieldErr.dienTich && <span className="err">{fieldErr.dienTich}</span>}
              </div>
              <div className="field">
                <label>Ghi chú</label>
                <input
                  value={form.ghiChu}
                  onChange={(e) => setForm({ ...form, ghiChu: e.target.value })}
                />
                {fieldErr.ghiChu && <span className="err">{fieldErr.ghiChu}</span>}
              </div>
            </div>
            <div className="actions">
              <button type="submit" disabled={saving}>Lưu căn hộ</button>
              <button type="button" className="secondary" disabled={saving} onClick={dong}>{editingId ? 'Hủy' : 'Đóng'}</button>
            </div>
          </form>
        </div>
        </HienRa>
      )}

      <div className="card">
        <table>
          <thead>
            <tr>
              <th>Mã căn hộ</th>
              <th>Tầng</th>
              <th className="so">Diện tích (m²)</th>
              <th>Ghi chú</th>
              {coQuyenSua && <th aria-label="Thao tác" />}
            </tr>
          </thead>
          <tbody>
            {list.map((c) => (
              <tr key={c.id}>
                <td><strong>{c.maCanHo}</strong></td>
                <td>{c.tang ?? '—'}</td>
                <td className="so">{c.dienTich}</td>
                <td className="dai">{c.ghiChu || '—'}</td>
                {coQuyenSua && (
                  <td className="viec">
                    <button type="button" onClick={() => startEdit(c)}>Sửa</button>
                  </td>
                )}
              </tr>
            ))}
            {data.trong && (
              <tr><td colSpan={coQuyenSua ? 5 : 4} className="trong">Chưa có căn hộ nào.</td></tr>
            )}
          </tbody>
        </table>
        <PhanTrang data={data} />
      </div>
    </div>
  );
}
