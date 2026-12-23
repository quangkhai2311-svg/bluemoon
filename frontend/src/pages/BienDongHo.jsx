import React, { useState } from 'react';
import ChonHo from '../ChonHo.jsx';
import { PhanTrang, useDanhSach } from '../PhanTrang.jsx';
import { apiFetch } from '../api.js';

/** Form đổi chủ hộ, tách hộ, nhập hộ, đóng hộ. Gắn lại mỗi lần mở nên giữ đúng phiên bản hộ lúc người dùng bắt đầu nhập. */
export default function BienDongHo({ kieu, ho, dangO, onXong, onDong }) {
  const [phienBan] = useState(ho.phienBan);
  const [chuHoId, setChuHoId] = useState('');
  const [quanHe, setQuanHe] = useState({});
  const [chon, setChon] = useState([]);
  const [hoDichId, setHoDichId] = useState('');
  const [f, setF] = useState({ maHo: '', canHoId: '', soDienThoai: '', ngay: '', noiChuyenDen: '' });
  const [saving, setSaving] = useState(false);
  const [err, setErr] = useState('');
  const [loi, setLoi] = useState({});
  const canHo = useDanhSach(kieu === 'TACH' ? '/api/can-ho' : null, 0, setErr);

  const nhap = (ten) => ({ value: f[ten], onChange: (e) => setF({ ...f, [ten]: e.target.value }) });
  const o = (nhan, ten, truong, props = {}) => (
    <div className="field">
      <label htmlFor={`bdh-${ten}`}>{nhan}</label>
      <input id={`bdh-${ten}`} {...nhap(ten)} {...props} />
      {loi[truong] && <span className="err">{loi[truong]}</span>}
    </div>
  );
  const oQuanHe = (n) => (
    <input aria-label={`Quan hệ của ${n.hoTen} với chủ hộ mới`} value={quanHe[n.id] ?? ''}
           placeholder={n.quanHeChuHo ? `Trước đây: ${n.quanHeChuHo}` : 'VD: Vợ, Con'}
           onChange={(e) => setQuanHe({ ...quanHe, [n.id]: e.target.value })} />
  );

  function chonChuHo(id) {
    setChuHoId(id);
    // Chỉ gắn đúng người đại diện sẵn có thì quan hệ cũ vẫn đúng; đổi sang người khác thì phải nhập lại.
    const giuNguyen = !ho.chuHoId && dangO.find(n => String(n.id) === id)?.hoTen === ho.nguoiDaiDien;
    setQuanHe(giuNguyen ? Object.fromEntries(dangO.map(n => [n.id, n.quanHeChuHo || ''])) : {});
  }

  function doiChon(id) {
    setChon(chon.includes(id) ? chon.filter(x => x !== id) : [...chon, id]);
    if (String(id) === chuHoId) setChuHoId('');
  }

  const conLai = dangO.filter(n => String(n.id) !== chuHoId);
  const thanhVien = (ds) => ds.map(n => ({ nhanKhauId: n.id, quanHe: quanHe[n.id] || '' }));

  async function luu(e) {
    e.preventDefault();
    setSaving(true);
    setErr('');
    setLoi({});
    const gui = (duoi, body) => apiFetch(`/api/ho/${ho.id}/${duoi}`, { method: 'POST', body: JSON.stringify({ ...body, phienBan }) });
    try {
      if (kieu === 'CHU_HO') {
        const kq = await gui('chu-ho', { nhanKhauId: chuHoId ? Number(chuHoId) : null, thanhVien: thanhVien(conLai) });
        onXong(`Chủ hộ hiện tại: ${kq.nguoiDaiDien}`);
      } else if (kieu === 'TACH') {
        const kq = await gui('tach', {
          maHo: f.maHo, canHoId: f.canHoId ? Number(f.canHoId) : null, soDienThoai: f.soDienThoai, ngayTach: f.ngay,
          chuHoId: chuHoId ? Number(chuHoId) : null, thanhVien: thanhVien(dangO.filter(n => chon.includes(n.id))),
        });
        onXong(`Đã tách ${chon.length} người sang hộ ${kq.maHo}, căn ${kq.maCanHo}`);
      } else if (kieu === 'NHAP') {
        const kq = await gui('nhap', { hoDichId: hoDichId ? Number(hoDichId) : null, ngayNhap: f.ngay, thanhVien: thanhVien(dangO) });
        onXong(`Đã nhập ${dangO.length} người vào hộ ${kq.maHo}, căn ${kq.maCanHo}. Hộ ${ho.maHo} đã đóng`);
      } else {
        await gui('dong', { ngayDong: f.ngay, noiChuyenDen: f.noiChuyenDen });
        onXong(`Đã đóng hộ ${ho.maHo}`);
      }
    } catch (e2) {
      setErr(e2.message);
      setLoi(e2.loi || {});
      setSaving(false);
    }
  }

  return (
    <div className="card">
      <h2>{{ CHU_HO: ho.chuHoId ? 'Đổi chủ hộ' : 'Chọn chủ hộ', TACH: 'Tách hộ', NHAP: 'Nhập vào hộ khác', DONG: 'Đóng hộ' }[kieu]}</h2>
      {err && <div className="alert error">{err}</div>}
      <form onSubmit={luu}>
        {kieu === 'CHU_HO' && (
          <>
            <div className="field">
              <label htmlFor="bdh-chu-ho">Chủ hộ mới *</label>
              <select id="bdh-chu-ho" value={chuHoId} onChange={(e) => chonChuHo(e.target.value)}>
                <option value="">-- Chọn người đang ở --</option>
                {dangO.filter(n => n.id !== ho.chuHoId).map(n => <option key={n.id} value={n.id}>{n.maNhanKhau} — {n.hoTen}</option>)}
              </select>
              {loi.nhanKhauId && <span className="err">{loi.nhanKhauId}</span>}
            </div>
            {chuHoId && conLai.map(n => (
              <div className="field" key={n.id}><label>{n.hoTen} là gì của chủ hộ mới?</label>{oQuanHe(n)}</div>
            ))}
          </>
        )}
        {kieu === 'TACH' && (
          <>
            <table>
              <thead><tr><th>Tách đi</th><th>Nhân khẩu</th><th>Chủ hộ mới</th><th>Quan hệ với chủ hộ mới</th></tr></thead>
              <tbody>
                {dangO.map(n => (
                  <tr key={n.id}>
                    <td><input type="checkbox" aria-label={`Tách ${n.hoTen}`} disabled={n.id === ho.chuHoId}
                               checked={chon.includes(n.id)} onChange={() => doiChon(n.id)} /></td>
                    <td>{n.maNhanKhau} — {n.hoTen}{n.id === ho.chuHoId && ' (chủ hộ, ở lại)'}</td>
                    <td>{chon.includes(n.id) && (
                      <input type="radio" name="bdh-chu-ho-moi" aria-label={`${n.hoTen} làm chủ hộ mới`}
                             checked={chuHoId === String(n.id)} onChange={() => setChuHoId(String(n.id))} />
                    )}</td>
                    <td>{chon.includes(n.id) && chuHoId !== String(n.id) && oQuanHe(n)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
            {loi.thanhVien && <span className="err">{loi.thanhVien}</span>}
            {loi.chuHoId && <span className="err">{loi.chuHoId}</span>}
            <div className="grid-2">
              {o('Mã hộ mới *', 'maHo', 'maHo')}
              <div className="field">
                <label htmlFor="bdh-can-ho">Căn hộ mới * (căn chưa có hộ ở)</label>
                <select id="bdh-can-ho" {...nhap('canHoId')}>
                  <option value="">-- Chọn căn hộ --</option>
                  {canHo.list.filter(c => c.id !== ho.canHoId).map(c => <option key={c.id} value={c.id}>{c.maCanHo} ({c.dienTich} m²)</option>)}
                </select>
                <PhanTrang data={canHo} onChange={() => setF({ ...f, canHoId: '' })} />
                {loi.canHoId && <span className="err">{loi.canHoId}</span>}
              </div>
              {o('Số điện thoại', 'soDienThoai', 'soDienThoai')}
              {o('Ngày tách *', 'ngay', 'ngayTach', { type: 'date' })}
            </div>
          </>
        )}
        {kieu === 'NHAP' && (
          <>
            <p>
              {dangO.length} người đang ở chuyển sang hộ được chọn, chủ hộ bên đó giữ nguyên. Sau đó hộ {ho.maHo} đóng hẳn,
              không mở lại được, và căn {ho.maCanHo} thành căn trống.
            </p>
            <div className="grid-2">
              <div className="field">
                <label>Nhập vào hộ * (hộ đang có chủ hộ)</label>
                <ChonHo nhan="Hộ nhận" value={hoDichId} onChange={setHoDichId} liveTick={0} disabled={saving} onError={setErr}
                        loc={(h) => h.id !== ho.id && !h.ngayDong && !!h.chuHoId} />
                {loi.hoDichId && <span className="err">{loi.hoDichId}</span>}
              </div>
              {o('Ngày nhập *', 'ngay', 'ngayNhap', { type: 'date' })}
            </div>
            {dangO.map(n => (
              <div className="field" key={n.id}><label>{n.hoTen} là gì của chủ hộ bên nhận?</label>{oQuanHe(n)}</div>
            ))}
            {loi.thanhVien && <span className="err">{loi.thanhVien}</span>}
          </>
        )}
        {kieu === 'DONG' && (
          <>
            <p>
              {dangO.length > 0 ? `${dangO.length} người đang ở sẽ được ghi chuyển đi cùng ngày. ` : ''}
              Căn {ho.maCanHo} được trả lại cho hộ khác. Hộ đã đóng không mở lại được, nhưng lịch sử và phiếu thu vẫn còn.
            </p>
            <div className="grid-2">
              {o('Ngày đóng *', 'ngay', 'ngayDong', { type: 'date' })}
              {o('Nơi chuyển đến', 'noiChuyenDen', 'noiChuyenDen')}
            </div>
          </>
        )}
        <div className="actions">
          <button type="submit" className={kieu === 'DONG' || kieu === 'NHAP' ? 'danger' : ''} disabled={saving}>
            {{ CHU_HO: 'Lưu chủ hộ', TACH: 'Xác nhận tách hộ', NHAP: 'Xác nhận nhập hộ', DONG: 'Xác nhận đóng hộ' }[kieu]}
          </button>
          <button type="button" className="secondary" disabled={saving} onClick={onDong}>Hủy</button>
        </div>
      </form>
    </div>
  );
}
