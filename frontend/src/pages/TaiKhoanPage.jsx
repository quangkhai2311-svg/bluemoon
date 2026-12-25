import React, { useCallback, useEffect, useState } from 'react';
import { PhanTrang, useDanhSach } from '../PhanTrang.jsx';
import { apiFetch } from '../api.js';
import { useMotLan } from '../motLan.js';

const EMPTY = { tenDangNhap: '', hoTen: '', matKhau: '', vaiTro: '' };
const EMPTY_VT = { maVaiTro: '', tenVaiTro: '', quyenChuoi: '' };

export default function TaiKhoanPage({
  currentUser,
  coQuyenVaiTro,
  coQuyenTao = true,
  coQuyenSua = true,
  coQuyenSuaVaiTro = coQuyenVaiTro,
  liveTick,
}) {
  const [revision, setRevision] = useState(0);
  const [vaiTros, setVaiTros] = useState([]);
  const [vaiTroReady, setVaiTroReady] = useState(false);
  const [form, setForm] = useState(EMPTY);
  const [vtForm, setVtForm] = useState(EMPTY_VT);
  const [suaVtId, setSuaVtId] = useState(null);
  const [capLai, setCapLai] = useState(null);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [fieldErr, setFieldErr] = useState({});
  const [dangGui, motLan] = useMotLan();

  const dsTk = useDanhSach('/api/tai-khoan', liveTick + revision, setErr);
  const list = dsTk.list;

  const loadVaiTro = useCallback(async (signal) => {
    if (!coQuyenVaiTro) {
      setVaiTros([]);
      setVaiTroReady(false);
      return;
    }
    try {
      const dsVt = await apiFetch('/api/vai-tro', { signal });
      if (signal.aborted) return;
      setVaiTros(dsVt);
      setVaiTroReady(true);
      setForm((old) => {
        if (old.vaiTro && dsVt.some((v) => v.maVaiTro === old.vaiTro)) return old;
        const macDinh = dsVt.find((v) => v.maVaiTro === 'CAN_BO_CU_DAN')?.maVaiTro || dsVt[0]?.maVaiTro || '';
        return { ...old, vaiTro: macDinh };
      });
    } catch (e) {
      if (signal.aborted) return;
      setVaiTros([]);
      setVaiTroReady(false);
      setForm((old) => ({ ...old, vaiTro: '' }));
      setErr(`Không tải được danh sách vai trò: ${e.message}`);
    }
  }, [coQuyenVaiTro]);

  useEffect(() => {
    const ctrl = new AbortController();
    loadVaiTro(ctrl.signal);
    return () => ctrl.abort();
  }, [loadVaiTro, liveTick, revision]);

  const roleOptions = vaiTros.map((v) => ({ value: v.maVaiTro, label: v.tenVaiTro }));
  const macDinhVaiTro = vaiTros.find((v) => v.maVaiTro === 'CAN_BO_CU_DAN')?.maVaiTro || vaiTros[0]?.maVaiTro || '';

  const submit = (e) => {
    e.preventDefault();
    return motLan(async () => {
      if (!vaiTroReady || !form.vaiTro) {
        setErr('Chưa tải được danh sách vai trò hợp lệ, không thể tạo tài khoản.');
        return;
      }
      setMsg('');
      setErr('');
      setFieldErr({});
      try {
        await apiFetch('/api/tai-khoan', { method: 'POST', body: JSON.stringify(form) });
        setMsg(`Đã tạo tài khoản ${form.tenDangNhap}`);
        setForm({ ...EMPTY, vaiTro: macDinhVaiTro });
        setRevision((v) => v + 1);
      } catch (e2) {
        setErr(e2.message);
        setFieldErr(e2.loi || {});
      }
    });
  };

  const doiVaiTro = (id, vaiTro) => motLan(async () => {
    setMsg('');
    setErr('');
    try {
      await apiFetch(`/api/tai-khoan/${id}/vai-tro`, { method: 'PUT', body: JSON.stringify({ vaiTro }) });
      setMsg('Đã cập nhật vai trò');
      setRevision((v) => v + 1);
    } catch (e) {
      setErr(e.message);
    }
  });

  const toggleKhoa = (tk) => motLan(async () => {
    setMsg('');
    setErr('');
    try {
      await apiFetch(`/api/tai-khoan/${tk.id}/${tk.hoatDong ? 'khoa' : 'mo-khoa'}`, { method: 'POST' });
      setMsg(tk.hoatDong ? `Đã khóa ${tk.tenDangNhap}` : `Đã mở khóa ${tk.tenDangNhap}`);
      setRevision((v) => v + 1);
    } catch (e) {
      setErr(e.message);
    }
  });

  const luuMatKhau = (e) => {
    e.preventDefault();
    return motLan(async () => {
      setMsg('');
      setErr('');
      setFieldErr({});
      try {
        await apiFetch(`/api/tai-khoan/${capLai.id}/mat-khau`, { method: 'POST', body: JSON.stringify({ matKhauMoi: capLai.matKhauMoi }) });
        setMsg(`Đã cấp lại mật khẩu cho ${capLai.tenDangNhap}. Hãy nhắc người này đổi lại ở trang Cá nhân`);
        setCapLai(null);
      } catch (e2) {
        setErr(e2.message);
        setFieldErr(e2.loi || {});
      }
    });
  };

  const submitVaiTro = (e) => {
    e.preventDefault();
    return motLan(async () => {
      setMsg('');
      setErr('');
      setFieldErr({});
      try {
        if (suaVtId) {
          await apiFetch(`/api/vai-tro/${suaVtId}`, {
            method: 'PUT',
            body: JSON.stringify({ tenVaiTro: vtForm.tenVaiTro, quyenChuoi: vtForm.quyenChuoi, phienBan: vtForm.phienBan }),
          });
          setMsg(`Đã cập nhật vai trò ${vtForm.maVaiTro}`);
        } else {
          await apiFetch('/api/vai-tro', { method: 'POST', body: JSON.stringify(vtForm) });
          setMsg(`Đã tạo vai trò mới ${vtForm.maVaiTro}`);
        }
        setVtForm(EMPTY_VT);
        setSuaVtId(null);
        setRevision((v) => v + 1);
      } catch (e2) {
        setErr(e2.message);
        setFieldErr(e2.loi || {});
      }
    });
  };

  return (
    <div>
      <div className="page-header">
        <h1>Quản trị tài khoản &amp; phân quyền động (US-017)</h1>
      </div>

      {msg && <div className="alert success">{msg}</div>}
      {err && <div className="alert error">{err}</div>}

      {coQuyenTao && (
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
                <select
                  value={form.vaiTro}
                  disabled={!vaiTroReady || roleOptions.length === 0}
                  onChange={(e) => setForm({ ...form, vaiTro: e.target.value })}
                >
                  {!vaiTroReady && <option value="">-- Chưa tải được vai trò --</option>}
                  {roleOptions.map((v) => <option key={v.value} value={v.value}>{v.label}</option>)}
                </select>
              </div>
            </div>
            <div className="actions">
              <button type="submit" disabled={dangGui || !vaiTroReady || !form.vaiTro}>Đăng ký tài khoản</button>
            </div>
          </form>
        </div>
      )}

      <div className="card">
        <h2>Danh sách tài khoản ({list.length})</h2>
        {coQuyenSua && capLai && (
          <form onSubmit={luuMatKhau} style={{ marginBottom: 16 }}>
            <div className="field" style={{ maxWidth: 360 }}>
              <label htmlFor="mat-khau-moi">Mật khẩu mới cho {capLai.tenDangNhap} (8–64 ký tự) *</label>
              <input id="mat-khau-moi" type="password" autoComplete="new-password" value={capLai.matKhauMoi}
                     onChange={(e) => setCapLai({ ...capLai, matKhauMoi: e.target.value })} />
              {fieldErr.matKhauMoi && <span className="err">{fieldErr.matKhauMoi}</span>}
            </div>
            <div className="actions">
              <button type="submit" disabled={dangGui}>Lưu mật khẩu mới</button>
              <button type="button" className="secondary" onClick={() => setCapLai(null)}>Bỏ qua</button>
            </div>
          </form>
        )}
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
                    disabled={!coQuyenSua || !vaiTroReady || roleOptions.length === 0 || tk.tenDangNhap === currentUser || tk.tenDangNhap === 'admin'}
                    style={{ padding: '4px 8px', borderRadius: 6, border: '1px solid #cbd5e1' }}
                  >
                    {roleOptions.length === 0
                      ? <option value={tk.vaiTro}>{tk.tenVaiTro || tk.vaiTro}</option>
                      : roleOptions.map((v) => <option key={v.value} value={v.value}>{v.label}</option>)}
                  </select>
                </td>
                <td>
                  <span className={`badge ${tk.hoatDong ? 'ok' : 'off'}`}>
                    {tk.hoatDong ? 'Hoạt động' : 'Đã khóa'}
                  </span>
                </td>
                <td>
                  {coQuyenSua && tk.tenDangNhap !== currentUser && tk.tenDangNhap !== 'admin' && (
                    <><button type="button" className="secondary sm"
                              onClick={() => { setFieldErr({}); setCapLai({ id: tk.id, tenDangNhap: tk.tenDangNhap, matKhauMoi: '' }); }}>
                      Cấp lại mật khẩu
                    </button>{' '}<button
                      className={tk.hoatDong ? 'danger sm' : 'secondary sm'}
                      onClick={() => toggleKhoa(tk)}
                    >
                      {tk.hoatDong ? 'Khóa' : 'Mở khóa'}
                    </button></>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
        <PhanTrang data={dsTk} />
      </div>

      {coQuyenVaiTro && vaiTros.length > 0 && (
        <div className="card">
          <h2>Vai trò RBAC động (chuỗi quyền r/w/e)</h2>
          {coQuyenSuaVaiTro && (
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
                <button type="submit" disabled={dangGui}>{suaVtId ? 'Lưu vai trò' : 'Tạo vai trò mới'}</button>
                {suaVtId && (
                  <button type="button" className="secondary" onClick={() => { setSuaVtId(null); setVtForm(EMPTY_VT); }}>
                    Hủy
                  </button>
                )}
              </div>
            </form>
          )}

          <table>
            <thead>
              <tr>
                <th>Mã</th>
                <th>Tên vai trò</th>
                <th>Chuỗi quyền</th>
                {coQuyenSuaVaiTro && <th>Thao tác</th>}
              </tr>
            </thead>
            <tbody>
              {vaiTros.map((vt) => (
                <tr key={vt.id}>
                  <td><strong>{vt.maVaiTro}</strong></td>
                  <td>{vt.tenVaiTro}</td>
                  <td className="dai"><code>{vt.quyenChuoi}</code></td>
                  {coQuyenSuaVaiTro && (
                    <td>
                      {vt.maVaiTro !== 'QUAN_TRI' ? (
                        <button
                          className="secondary sm"
                          onClick={() => {
                            setSuaVtId(vt.id);
                            setVtForm({ maVaiTro: vt.maVaiTro, tenVaiTro: vt.tenVaiTro, quyenChuoi: vt.quyenChuoi, phienBan: vt.phienBan });
                          }}
                        >
                          Sửa quyền
                        </button>
                      ) : (
                        <span className="badge ok">Khóa cứng *:rwe</span>
                      )}
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
