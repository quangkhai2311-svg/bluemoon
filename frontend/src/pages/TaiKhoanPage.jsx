import React, { useCallback, useEffect, useState } from 'react';
import { PhanTrang, useDanhSach } from '../PhanTrang.jsx';
import { apiFetch } from '../api.js';
import { DauTrang, HienRa } from '../giaoDien.jsx';
import { useMotLan } from '../motLan.js';

const EMPTY = { tenDangNhap: '', hoTen: '', matKhau: '', vaiTro: '' };

export default function TaiKhoanPage({
  currentUser,
  coQuyenVaiTro,
  coQuyenTao = true,
  coQuyenSua = true,
  liveTick,
}) {
  const [revision, setRevision] = useState(0);
  const [vaiTros, setVaiTros] = useState([]);
  const [vaiTroReady, setVaiTroReady] = useState(false);
  const [form, setForm] = useState(EMPTY);
  const [moThem, setMoThem] = useState(false);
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

  const quanTri = list.filter(tk => tk.vaiTro === 'QUAN_TRI');
  const canBo = list.filter(tk => tk.vaiTro !== 'QUAN_TRI');
  const suaDuoc = (tk) => coQuyenSua && tk.tenDangNhap !== currentUser && tk.tenDangNhap !== 'admin';

  const bang = (ds) => (
    <table>
      <thead><tr><th>Tên đăng nhập</th><th>Họ tên</th><th>Vai trò</th><th>Trạng thái</th><th aria-label="Thao tác" /></tr></thead>
      <tbody>
        {ds.map((tk) => (
          <tr key={tk.id}>
            <td><strong>{tk.tenDangNhap}</strong></td>
            <td>{tk.hoTen}</td>
            <td>
              {suaDuoc(tk) && vaiTroReady && roleOptions.length > 0 ? (
                <select aria-label={`Vai trò của ${tk.tenDangNhap}`} value={tk.vaiTro} onChange={(e) => doiVaiTro(tk.id, e.target.value)}>
                  {roleOptions.map((v) => <option key={v.value} value={v.value}>{v.label}</option>)}
                </select>
              ) : tk.tenVaiTro || tk.vaiTro}
            </td>
            <td><span className={`badge ${tk.hoatDong ? 'ok' : 'off'}`}>{tk.hoatDong ? 'Hoạt động' : 'Đã khóa'}</span></td>
            <td className="viec">
              {suaDuoc(tk) && (
                <>
                  <button type="button" onClick={() => { setFieldErr({}); setMoThem(false); setCapLai({ id: tk.id, tenDangNhap: tk.tenDangNhap, matKhauMoi: '' }); }}>Cấp lại mật khẩu</button>
                  <button type="button" className={tk.hoatDong ? 'danger' : ''} onClick={() => toggleKhoa(tk)}>{tk.hoatDong ? 'Khóa' : 'Mở khóa'}</button>
                </>
              )}
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );

  return (
    <div>
      <DauTrang ten="Tài khoản">
        {coQuyenTao && <button type="button" aria-expanded={moThem} onClick={() => { setMoThem(true); setCapLai(null); }}>Thêm tài khoản</button>}
      </DauTrang>

      {msg && <div className="alert success">{msg}</div>}
      {err && <div className="alert error">{err}</div>}

      {coQuyenTao && moThem && (
        <HienRa key="moi">
        <div className="khung-nhap">
          <h2>Tài khoản mới</h2>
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
                <label>Mật khẩu *</label>
                <input type="password" value={form.matKhau} onChange={(e) => setForm({ ...form, matKhau: e.target.value })} placeholder="8 đến 64 ký tự" />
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
              <button type="submit" disabled={dangGui || !vaiTroReady || !form.vaiTro}>Lưu tài khoản</button>
              <button type="button" className="secondary" onClick={() => setMoThem(false)}>Đóng</button>
            </div>
          </form>
        </div>
        </HienRa>
      )}

      {coQuyenSua && capLai && (
        <HienRa key={`cap-lai-${capLai.id}`}>
        <form className="khung-nhap" onSubmit={luuMatKhau}>
          <h2>Cấp lại mật khẩu cho {capLai.tenDangNhap}</h2>
          <div className="grid-2">
            <div className="field">
              <label htmlFor="mat-khau-moi">Mật khẩu mới *</label>
              <input id="mat-khau-moi" type="password" autoComplete="new-password" placeholder="8 đến 64 ký tự" value={capLai.matKhauMoi}
                     onChange={(e) => setCapLai({ ...capLai, matKhauMoi: e.target.value })} />
              {fieldErr.matKhauMoi && <span className="err">{fieldErr.matKhauMoi}</span>}
            </div>
          </div>
          <div className="actions">
            <button type="submit" disabled={dangGui}>Lưu mật khẩu mới</button>
            <button type="button" className="secondary" onClick={() => setCapLai(null)}>Hủy</button>
          </div>
        </form>
        </HienRa>
      )}

      {canBo.length > 0 && <section className="card"><h2>Cán bộ</h2>{bang(canBo)}</section>}
      {quanTri.length > 0 && <section className="card"><h2>Quản trị viên</h2>{bang(quanTri)}</section>}
      <PhanTrang data={dsTk} />
    </div>
  );
}
