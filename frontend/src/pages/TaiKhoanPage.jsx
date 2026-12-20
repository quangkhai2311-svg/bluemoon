import React, { useCallback, useEffect, useState } from 'react';
import { apiFetch } from '../api.js';

const EMPTY = { tenDangNhap: '', hoTen: '', matKhau: '', vaiTro: 'CAN_BO_CU_DAN' };
const EMPTY_VT = { maVaiTro: '', tenVaiTro: '', quyenChuoi: '' };

export default function TaiKhoanPage({ currentUser, coQuyenVaiTro, liveTick }) {
  const [list, setList] = useState([]);
  const [vaiTros, setVaiTros] = useState([]);
  const [form, setForm] = useState(EMPTY);
  const [vtForm, setVtForm] = useState(EMPTY_VT);
  const [suaVtId, setSuaVtId] = useState(null);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [fieldErr, setFieldErr] = useState({});

  const load = useCallback(async () => {
    try {
      const [dsTk, dsVt] = await Promise.all([
        apiFetch('/api/tai-khoan'),
        coQuyenVaiTro ? apiFetch('/api/vai-tro').catch(() => []) : Promise.resolve([]),
      ]);
      setList(dsTk);
      if (dsVt.length > 0) setVaiTros(dsVt);
    } catch (e) {
      setErr(e.message);
    }
  }, [coQuyenVaiTro]);

  useEffect(() => {
    load();
  }, [load, liveTick]);

  const roleOptions = vaiTros.length > 0
    ? vaiTros.map((v) => ({ value: v.maVaiTro, label: v.tenVaiTro }))
    : [
        { value: 'QUAN_TRI', label: 'Quản trị viên' },
        { value: 'CAN_BO_CU_DAN', label: 'Cán bộ cư dân' },
        { value: 'CAN_BO_THU_PHI', label: 'Cán bộ thu phí' },
        { value: 'THU_QUY', label: 'Thủ quỹ' },
        { value: 'CHI_XEM', label: 'Chỉ xem' },
      ];

  const submit = async (e) => {
    e.preventDefault();
    setMsg('');
    setErr('');
    setFieldErr({});
    try {
      await apiFetch('/api/tai-khoan', { method: 'POST', body: JSON.stringify(form) });
      setMsg(`Đã tạo tài khoản ${form.tenDangNhap}`);
      setForm(EMPTY);
      load();
    } catch (e2) {
      setErr(e2.message);
      setFieldErr(e2.loi || {});
    }
  };

  const doiVaiTro = async (id, vaiTro) => {
    setMsg('');
    setErr('');
    try {
      await apiFetch(`/api/tai-khoan/${id}/vai-tro`, { method: 'PUT', body: JSON.stringify({ vaiTro }) });
      setMsg('Đã cập nhật vai trò');
      load();
    } catch (e) {
      setErr(e.message);
    }
  };

  const toggleKhoa = async (tk) => {
    setMsg('');
    setErr('');
    try {
      await apiFetch(`/api/tai-khoan/${tk.id}/${tk.hoatDong ? 'khoa' : 'mo-khoa'}`, { method: 'POST' });
      setMsg(tk.hoatDong ? `Đã khóa ${tk.tenDangNhap}` : `Đã mở khóa ${tk.tenDangNhap}`);
      load();
    } catch (e) {
      setErr(e.message);
    }
  };

  const submitVaiTro = async (e) => {
    e.preventDefault();
    setMsg('');
    setErr('');
    setFieldErr({});
    try {
      if (suaVtId) {
        await apiFetch(`/api/vai-tro/${suaVtId}`, {
          method: 'PUT',
          body: JSON.stringify({ tenVaiTro: vtForm.tenVaiTro, quyenChuoi: vtForm.quyenChuoi }),
        });
        setMsg(`Đã cập nhật vai trò ${vtForm.maVaiTro}`);
      } else {
        await apiFetch('/api/vai-tro', { method: 'POST', body: JSON.stringify(vtForm) });
        setMsg(`Đã tạo vai trò mới ${vtForm.maVaiTro}`);
      }
      setVtForm(EMPTY_VT);
      setSuaVtId(null);
      load();
    } catch (e2) {
      setErr(e2.message);
      setFieldErr(e2.loi || {});
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1>Quản trị tài khoản &amp; phân quyền động (US-017)</h1>
      </div>

      {msg && <div className="alert success">{msg}</div>}
      {err && <div className="alert error">{err}</div>}

      <div className="card">
        <h2>Đăng ký tài khoản mới</h2>
        <form onSubmit={submit}>
          <div className="grid-2">
            <div className="field">
              <label>Tên đăng nhập *</label>
              <input value={form.tenDangNhap} onChange={(e) => setForm({ ...form, tenDangNhap: e.target.value })} />
              {fieldErr.tenDangNhap && <span className="err">{fieldErr.tenDangNhap}</span>}
            </div>
            <div className="field">
              <label>Họ tên *</label>
              <input value={form.hoTen} onChange={(e) => setForm({ ...form, hoTen: e.target.value })} />
              {fieldErr.hoTen && <span className="err">{fieldErr.hoTen}</span>}
            </div>
            <div className="field">
              <label>Mật khẩu (8–64 ký tự) *</label>
              <input type="password" value={form.matKhau} onChange={(e) => setForm({ ...form, matKhau: e.target.value })} />
              {fieldErr.matKhau && <span className="err">{fieldErr.matKhau}</span>}
            </div>
            <div className="field">
              <label>Vai trò *</label>
              <select value={form.vaiTro} onChange={(e) => setForm({ ...form, vaiTro: e.target.value })}>
                {roleOptions.map((v) => <option key={v.value} value={v.value}>{v.label}</option>)}
              </select>
            </div>
          </div>
          <div className="actions">
            <button type="submit">Đăng ký tài khoản</button>
          </div>
        </form>
      </div>

      <div className="card">
        <h2>Danh sách tài khoản ({list.length})</h2>
        <table>
          <thead>
            <tr>
              <th>Tên đăng nhập</th>
              <th>Họ tên</th>
              <th>Vai trò</th>
              <th>Trạng thái</th>
              <th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {list.map((tk) => (
              <tr key={tk.id}>
                <td><strong>{tk.tenDangNhap}</strong></td>
                <td>{tk.hoTen}</td>
                <td>
                  <select
                    value={tk.vaiTro}
                    onChange={(e) => doiVaiTro(tk.id, e.target.value)}
                    disabled={tk.tenDangNhap === currentUser || tk.tenDangNhap === 'admin'}
                    style={{ padding: '4px 8px', borderRadius: 6, border: '1px solid #cbd5e1' }}
                  >
                    {roleOptions.map((v) => <option key={v.value} value={v.value}>{v.label}</option>)}
                  </select>
                </td>
                <td>
                  <span className={`badge ${tk.hoatDong ? 'ok' : 'off'}`}>
                    {tk.hoatDong ? 'Hoạt động' : 'Đã khóa'}
                  </span>
                </td>
                <td>
                  {tk.tenDangNhap !== currentUser && tk.tenDangNhap !== 'admin' && (
                    <button
                      className={tk.hoatDong ? 'danger sm' : 'secondary sm'}
                      onClick={() => toggleKhoa(tk)}
                    >
                      {tk.hoatDong ? 'Khóa' : 'Mở khóa'}
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {coQuyenVaiTro && vaiTros.length > 0 && (
        <div className="card">
          <h2>Vai trò RBAC động (chuỗi quyền r/w/e)</h2>
          <form onSubmit={submitVaiTro} style={{ marginBottom: 16 }}>
            <div className="grid-2">
              <div className="field">
                <label>Mã vai trò *</label>
                <input
                  value={vtForm.maVaiTro}
                  disabled={!!suaVtId}
                  onChange={(e) => setVtForm({ ...vtForm, maVaiTro: e.target.value })}
                  placeholder="VD: KIEM_TOAN"
                />
                {fieldErr.maVaiTro && <span className="err">{fieldErr.maVaiTro}</span>}
              </div>
              <div className="field">
                <label>Tên hiển thị *</label>
                <input value={vtForm.tenVaiTro} onChange={(e) => setVtForm({ ...vtForm, tenVaiTro: e.target.value })} placeholder="VD: Kiểm toán nội bộ" />
                {fieldErr.tenVaiTro && <span className="err">{fieldErr.tenVaiTro}</span>}
              </div>
              <div className="field" style={{ gridColumn: '1 / -1' }}>
                <label>Chuỗi quyền (&lt;bang&gt;:&lt;r|w|e&gt;, cách nhau dấu phẩy) *</label>
                <input
                  value={vtForm.quyenChuoi}
                  onChange={(e) => setVtForm({ ...vtForm, quyenChuoi: e.target.value })}
                  placeholder="VD: can_ho:r,ho:r,lan_nop:r,dong_gop:r"
                />
                {fieldErr.quyenChuoi && <span className="err">{fieldErr.quyenChuoi}</span>}
              </div>
            </div>
            <div className="actions">
              <button type="submit">{suaVtId ? 'Lưu vai trò' : 'Tạo vai trò mới'}</button>
              {suaVtId && (
                <button type="button" className="secondary" onClick={() => { setSuaVtId(null); setVtForm(EMPTY_VT); }}>
                  Hủy
                </button>
              )}
            </div>
          </form>

          <table>
            <thead>
              <tr>
                <th>Mã</th>
                <th>Tên vai trò</th>
                <th>Chuỗi quyền</th>
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {vaiTros.map((vt) => (
                <tr key={vt.id}>
                  <td><strong>{vt.maVaiTro}</strong></td>
                  <td>{vt.tenVaiTro}</td>
                  <td><code>{vt.quyenChuoi}</code></td>
                  <td>
                    {vt.maVaiTro !== 'QUAN_TRI' ? (
                      <button
                        className="secondary sm"
                        onClick={() => {
                          setSuaVtId(vt.id);
                          setVtForm({ maVaiTro: vt.maVaiTro, tenVaiTro: vt.tenVaiTro, quyenChuoi: vt.quyenChuoi });
                        }}
                      >
                        Sửa quyền
                      </button>
                    ) : (
                      <span className="badge ok">Khóa cứng *:rwe</span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
