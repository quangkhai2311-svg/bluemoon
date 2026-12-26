import React, { useEffect, useState } from 'react';
import { apiFetch, setToken } from '../api.js';
import { DauTrang } from '../giaoDien.jsx';
import { useMotLan } from '../motLan.js';

export default function CaNhanPage({ onProfileUpdated }) {
  const [info, setInfo] = useState(null);
  const [ttForm, setTtForm] = useState({ hoTen: '', soDienThoai: '' });
  const [mkForm, setMkForm] = useState({ matKhauCu: '', matKhauMoi: '', nhapLai: '' });
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [fieldErr, setFieldErr] = useState({});
  const [dangGui, motLan] = useMotLan();

  useEffect(() => {
    apiFetch('/api/ca-nhan')
      .then((d) => {
        setInfo(d);
        setTtForm({ hoTen: d.hoTen || '', soDienThoai: d.soDienThoai || '' });
      })
      .catch((e) => setErr(e.message));
  }, []);

  const luuThongTin = (e) => {
    e.preventDefault();
    return motLan(async () => {
      setMsg('');
      setErr('');
      setFieldErr({});
      try {
        const updated = await apiFetch('/api/ca-nhan/thong-tin', { method: 'PUT', body: JSON.stringify(ttForm) });
        setInfo(updated);
        setMsg('Đã cập nhật thông tin cá nhân');
        onProfileUpdated?.();
      } catch (e2) {
        setErr(e2.message);
        setFieldErr(e2.loi || {});
      }
    });
  };

  const doiMatKhau = (e) => {
    e.preventDefault();
    return motLan(async () => {
      setMsg('');
      setErr('');
      setFieldErr({});
      try {
        const res = await apiFetch('/api/ca-nhan/mat-khau', { method: 'PUT', body: JSON.stringify(mkForm) });
        if (res.token) {
          setToken(res.token);
          window.dispatchEvent(new Event('bluemoon:token-changed'));
        }
        setMsg(res.thongBao || 'Đã đổi mật khẩu');
        setMkForm({ matKhauCu: '', matKhauMoi: '', nhapLai: '' });
      } catch (e2) {
        setErr(e2.message);
        setFieldErr(e2.loi || {});
      }
    });
  };

  if (!info) return <div className="card">{err ? <div className="alert error">{err}</div> : 'Đang tải...'}</div>;

  return (
    <div>
      <DauTrang ten="Cá nhân" />

      {msg && <div className="alert success">{msg}</div>}
      {err && <div className="alert error">{err}</div>}

      <div className="khung-nhap">
        <h2>Thông tin</h2>
        <form onSubmit={luuThongTin}>
          <div className="grid-2">
            <div className="field">
              <label>Tên đăng nhập</label>
              <input value={info.tenDangNhap} disabled />
            </div>
            <div className="field">
              <label>Vai trò</label>
              <input value={info.tenVaiTro} disabled />
            </div>
            <div className="field">
              <label>Họ tên *</label>
              <input value={ttForm.hoTen} onChange={(e) => setTtForm({ ...ttForm, hoTen: e.target.value })} />
              {fieldErr.hoTen && <span className="err">{fieldErr.hoTen}</span>}
            </div>
            <div className="field">
              <label>Số điện thoại</label>
              <input value={ttForm.soDienThoai} onChange={(e) => setTtForm({ ...ttForm, soDienThoai: e.target.value })} />
              {fieldErr.soDienThoai && <span className="err">{fieldErr.soDienThoai}</span>}
            </div>
          </div>
          <div className="actions">
            <button type="submit" disabled={dangGui}>Lưu thông tin</button>
          </div>
        </form>
      </div>

      <div className="khung-nhap">
        <h2>Đổi mật khẩu</h2>
        <form onSubmit={doiMatKhau}>
          <div className="grid-2">
            <div className="field">
              <label>Mật khẩu hiện tại *</label>
              <input type="password" value={mkForm.matKhauCu} onChange={(e) => setMkForm({ ...mkForm, matKhauCu: e.target.value })} />
              {fieldErr.matKhauCu && <span className="err">{fieldErr.matKhauCu}</span>}
            </div>
            <div className="field">
              <label>Mật khẩu mới *</label>
              <input type="password" value={mkForm.matKhauMoi} placeholder="8 đến 64 ký tự" onChange={(e) => setMkForm({ ...mkForm, matKhauMoi: e.target.value })} />
              {fieldErr.matKhauMoi && <span className="err">{fieldErr.matKhauMoi}</span>}
            </div>
            <div className="field">
              <label>Nhập lại mật khẩu mới *</label>
              <input type="password" value={mkForm.nhapLai} onChange={(e) => setMkForm({ ...mkForm, nhapLai: e.target.value })} />
              {fieldErr.nhapLai && <span className="err">{fieldErr.nhapLai}</span>}
            </div>
          </div>
          <div className="actions">
            <button type="submit" disabled={dangGui}>Đổi mật khẩu</button>
          </div>
        </form>
      </div>
    </div>
  );
}
