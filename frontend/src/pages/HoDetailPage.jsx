import React, { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { apiFetch } from '../api.js';
import { useLanCuoi } from '../PhanTrang.jsx';
import { useMotLan } from '../motLan.js';
import BienDongHo from './BienDongHo.jsx';
import SuaHo from './SuaHo.jsx';
import SuaNhanKhau from './SuaNhanKhau.jsx';

const EMPTY_NK = {
  maNhanKhau: '', hoTen: '', ngaySinh: '', gioiTinh: 'NAM',
  soCccd: '', quanHeChuHo: '', ngayChuyenDen: '', noiChuyenTu: '',
};

/** Sang hộ khác là một trang mới: không giữ dữ liệu hay biểu mẫu của hộ trước. */
export default function HoDetailPage(props) {
  const { id } = useParams();
  return <ChiTietHo key={id} id={id} {...props} />;
}

/**
 * Quyền khớp với @YeuCauQuyen của từng thao tác: sửa hồ sơ cần hộ và nhân khẩu; thêm, chuyển đến cần thêm lịch sử biến động;
 * chuyển đi, nhập, đóng cần thêm tạm trú; tách hộ còn phải xem được danh sách căn hộ.
 */
function ChiTietHo({
  id, coQuyenSua: coQuyen, coQuyenSuaHo = coQuyen, coQuyenBienDong = coQuyen, coQuyenXemCanHo = true,
  coQuyenXemCccd = coQuyen, coQuyenTamTruDoc, coQuyenTamTruGhi, liveTick,
}) {
  const hoiHo = useLanCuoi();
  const [data, setData] = useState(null);
  const [tamTruList, setTamTruList] = useState([]);
  const [ttForm, setTtForm] = useState({ nhanKhauId: '', loai: 'TAM_TRU', tuNgay: '', denNgay: '', diaDiem: '', lyDo: '' });
  const [nkForm, setNkForm] = useState(EMPTY_NK);
  const [mode, setMode] = useState('THEM'); // THEM | CHUYEN_DEN
  const [chuyenDiId, setChuyenDiId] = useState(null);
  const [suaId, setSuaId] = useState(null);
  const [cdForm, setCdForm] = useState({ ngayChuyenDi: '', noiChuyenDen: '' });
  const [kieuHo, setKieuHo] = useState(null); // SUA | CHU_HO | TACH | NHAP | DONG
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [fieldErr, setFieldErr] = useState({});
  const [cuTru, setCuTru] = useState(null); // id nhân khẩu → chữ; null là chưa biết hoặc không có quyền
  const [dangGui, motLan] = useMotLan();

  const load = useCallback(async () => {
    const conMoi = hoiHo();
    try {
      const [hoData, dsTt, dsCuTru] = await Promise.all([
        apiFetch(`/api/ho/${id}`),
        coQuyenTamTruDoc ? apiFetch(`/api/ho/${id}/tam-tru`).catch(() => []) : Promise.resolve([]),
        coQuyenTamTruDoc ? apiFetch(`/api/ho/${id}/cu-tru`).catch(() => null) : Promise.resolve(null),
      ]);
      if (!conMoi()) return;
      setData(hoData);
      setTamTruList(dsTt);
      setCuTru(dsCuTru);
    } catch (e) {
      if (conMoi()) setErr(e.message);
    }
  }, [id, coQuyenTamTruDoc, hoiHo]);

  const submitTamTru = (e) => {
    e.preventDefault();
    return motLan(async () => {
      setMsg('');
      setErr('');
      setFieldErr({});
      try {
        await apiFetch(`/api/ho/${id}/tam-tru`, {
          method: 'POST',
          body: JSON.stringify({ ...ttForm, nhanKhauId: ttForm.nhanKhauId ? Number(ttForm.nhanKhauId) : null }),
        });
        setMsg('Đã ghi tạm trú / tạm vắng');
        setTtForm({ nhanKhauId: '', loai: 'TAM_TRU', tuNgay: '', denNgay: '', diaDiem: '', lyDo: '' });
        load();
      } catch (e2) {
        setErr(e2.message);
        setFieldErr(e2.loi || {});
      }
    });
  };

  useEffect(() => {
    load();
  }, [load, liveTick]);

  useEffect(() => {
    setKieuHo(null);
    setSuaId(null);
  }, [id]);

  const ketThucTamTru = (t) => motLan(async () => {
    const homNay = new Date().toLocaleDateString('sv-SE');
    const ngayDung = window.prompt(`Dừng ${t.tenLoai.toLowerCase()} của ${t.hoTen} từ ngày nào (năm-tháng-ngày)?`,
      t.tuNgay > homNay ? t.tuNgay : t.denNgay < homNay ? t.denNgay : homNay);
    if (!ngayDung) return;
    setMsg('');
    setErr('');
    try {
      await apiFetch(`/api/ho/${id}/tam-tru/${t.id}/ket-thuc`, { method: 'POST', body: JSON.stringify({ ngayDung }) });
      setMsg(`Đã dừng ${t.tenLoai.toLowerCase()} của ${t.hoTen}`);
      load();
    } catch (e) {
      setErr(e.message);
    }
  });

  const submitNk = (e) => {
    e.preventDefault();
    return motLan(async () => {
      setMsg('');
      setErr('');
      setFieldErr({});
      const url = mode === 'THEM' ? `/api/ho/${id}/nhan-khau` : `/api/ho/${id}/chuyen-den`;
      try {
        await apiFetch(url, { method: 'POST', body: JSON.stringify(nkForm) });
        setMsg(mode === 'THEM' ? 'Đã thêm nhân khẩu' : 'Đã ghi chuyển đến');
        setNkForm(EMPTY_NK);
        load();
      } catch (e2) {
        setErr(e2.message);
        setFieldErr(e2.loi || {});
      }
    });
  };

  const submitChuyenDi = (e) => {
    e.preventDefault();
    return motLan(async () => {
      setMsg('');
      setErr('');
      setFieldErr({});
      try {
        await apiFetch(`/api/ho/${id}/nhan-khau/${chuyenDiId}/chuyen-di`, {
          method: 'POST',
          body: JSON.stringify(cdForm),
        });
        setMsg('Đã ghi chuyển đi');
        setChuyenDiId(null);
        setCdForm({ ngayChuyenDi: '', noiChuyenDen: '' });
        load();
      } catch (e2) {
        setErr(e2.message);
        setFieldErr(e2.loi || {});
      }
    });
  };

  if (!data) return <div className="card">{err ? <div className="alert error">{err}</div> : 'Đang tải...'}</div>;
  const { ho, dangO, lichSu } = data;
  const coQuyenSua = coQuyen && !ho.ngayDong;
  const coQuyenGhiTamTru = coQuyenTamTruGhi && !ho.ngayDong;
  const suaDuocHo = coQuyenSuaHo && !ho.ngayDong;
  const ghiDuocBienDong = coQuyenSua && coQuyenBienDong;
  const doiDuocHo = ghiDuocBienDong && coQuyenTamTruGhi;
  const moForm = (kieu) => { setMsg(''); setErr(''); setChuyenDiId(null); setSuaId(null); setKieuHo(kieu); };
  const dangSua = dangO.find((n) => n.id === suaId);

  return (
    <div>
      <div className="page-header">
        <h1>Hộ {ho.maHo} — Căn hộ {ho.maCanHo} ({ho.dienTich} m²)</h1>
        <Link className="btn secondary" to="/ho">← Quay lại danh sách</Link>
      </div>

      <div className="card">
        <strong>{ho.chuHoId ? 'Chủ hộ' : 'Người đại diện'}:</strong> {ho.nguoiDaiDien}
        {!ho.chuHoId && !ho.ngayDong && ' (chưa gắn với nhân khẩu)'} &nbsp;|&nbsp;
        <strong>Điện thoại:</strong> {ho.soDienThoai || '—'} &nbsp;|&nbsp;
        <strong>Ngày lập:</strong> {ho.ngayLap}
        {ho.ngayDong && <> &nbsp;|&nbsp; <span className="badge">Đã đóng từ {ho.ngayDong}</span></>}
        {(suaDuocHo || coQuyenSua) && (
          <div className="actions">
            {suaDuocHo && <button type="button" className="secondary sm" onClick={() => moForm('SUA')}>Sửa thông tin</button>}
            {coQuyenSua && <>
            <button type="button" className="secondary sm" disabled={!dangO.some(n => n.id !== ho.chuHoId)}
                    onClick={() => moForm('CHU_HO')}>{ho.chuHoId ? 'Đổi chủ hộ' : 'Chọn chủ hộ'}</button>
            <button type="button" className="secondary sm" disabled={!doiDuocHo || !coQuyenXemCanHo || dangO.length < 2}
                    onClick={() => moForm('TACH')}>Tách hộ</button>
            <button type="button" className="danger sm" disabled={!doiDuocHo || !dangO.length}
                    onClick={() => moForm('NHAP')}>Nhập hộ</button>
            <button type="button" className="danger sm" disabled={!doiDuocHo}
                    onClick={() => moForm('DONG')}>Đóng hộ</button>
            </>}
          </div>
        )}
      </div>

      {msg && <div className="alert success">{msg}</div>}
      {err && <div className="alert error">{err}</div>}

      {suaDuocHo && kieuHo === 'SUA' && (
        <SuaHo key={ho.id} ho={ho} onDong={() => setKieuHo(null)}
               onXong={(thongBao) => { setKieuHo(null); setMsg(thongBao); load(); }} />
      )}
      {coQuyenSua && kieuHo && kieuHo !== 'SUA' && (
        <BienDongHo key={`${ho.id}-${kieuHo}`} kieu={kieuHo} ho={ho} dangO={dangO} onDong={() => setKieuHo(null)}
                    onXong={(thongBao) => { setKieuHo(null); setMsg(thongBao); load(); }} />
      )}

      <div className="card">
        <h2>Nhân khẩu đang ở ({dangO.length})</h2>
        <table>
          <thead>
            <tr>
              <th>Mã NK</th>
              <th>Họ tên</th>
              <th>Ngày sinh</th>
              <th>Giới tính</th>
              {coQuyenXemCccd && <th>Số CCCD</th>}
              <th>Quan hệ chủ hộ</th>
              {cuTru && <th>Cư trú</th>}
              {coQuyenSua && <th>Biến động</th>}
            </tr>
          </thead>
          <tbody>
            {dangO.map((n) => (
              <tr key={n.id}>
                <td><strong>{n.maNhanKhau}</strong></td>
                <td>{n.hoTen}{n.id === ho.chuHoId && <> <span className="badge">Chủ hộ</span></>}</td>
                <td>{n.ngaySinh}</td>
                <td>{n.tenGioiTinh || '—'}</td>
                {coQuyenXemCccd && <td>{n.soCccd || '—'}</td>}
                <td>{n.quanHeChuHo || '—'}</td>
                {cuTru && <td>{cuTru[n.id] || 'Thường trú'}</td>}
                {coQuyenSua && (
                  <td>
                    <button type="button" className="secondary sm" onClick={() => { setKieuHo(null); setChuyenDiId(null); setSuaId(n.id); }}>Sửa</button>{' '}
                    <button className="danger sm" disabled={!doiDuocHo} onClick={() => { setKieuHo(null); setSuaId(null); setChuyenDiId(n.id); setCdForm({ ngayChuyenDi: '', noiChuyenDen: '' }); }}>
                      Chuyển đi
                    </button>
                  </td>
                )}
              </tr>
            ))}
            {dangO.length === 0 && (
              <tr><td colSpan={5 + (coQuyenXemCccd ? 1 : 0) + (coQuyenSua ? 1 : 0) + (cuTru ? 1 : 0)} style={{ color: '#64748b' }}>Chưa có nhân khẩu nào.</td></tr>
            )}
          </tbody>
        </table>
      </div>

      {coQuyenSua && dangSua && (
        <SuaNhanKhau key={dangSua.id} hoId={id} nhanKhau={dangSua} laChuHo={dangSua.id === ho.chuHoId}
                     onDong={() => setSuaId(null)}
                     onXong={(thongBao) => { setSuaId(null); setErr(''); setMsg(thongBao); load(); }} />
      )}

      {doiDuocHo && chuyenDiId && (
        <div className="card">
          <h2>Ghi chuyển đi (US-005)</h2>
          <form onSubmit={submitChuyenDi}>
            <div className="grid-2">
              <div className="field">
                <label>Ngày chuyển đi *</label>
                <input type="date" value={cdForm.ngayChuyenDi} onChange={(e) => setCdForm({ ...cdForm, ngayChuyenDi: e.target.value })} />
                {fieldErr.ngayChuyenDi && <span className="err">{fieldErr.ngayChuyenDi}</span>}
              </div>
              <div className="field">
                <label>Nơi chuyển đến</label>
                <input value={cdForm.noiChuyenDen} onChange={(e) => setCdForm({ ...cdForm, noiChuyenDen: e.target.value })} />
                {fieldErr.noiChuyenDen && <span className="err">{fieldErr.noiChuyenDen}</span>}
              </div>
            </div>
            <div className="actions">
              <button type="submit" className="danger" disabled={dangGui}>Xác nhận chuyển đi</button>
              <button type="button" className="secondary" onClick={() => setChuyenDiId(null)}>Hủy</button>
            </div>
          </form>
        </div>
      )}

      {ghiDuocBienDong && (
        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
            <h2 style={{ margin: 0 }}>{mode === 'THEM' ? 'Thêm nhân khẩu (US-004)' : 'Ghi chuyển đến (US-005)'}</h2>
            <div style={{ display: 'flex', gap: 6 }}>
              <button type="button" className={mode === 'THEM' ? 'sm' : 'secondary sm'} onClick={() => setMode('THEM')}>Thêm mới</button>
              <button type="button" className={mode === 'CHUYEN_DEN' ? 'sm' : 'secondary sm'} onClick={() => setMode('CHUYEN_DEN')}>Chuyển đến</button>
            </div>
          </div>
          <form onSubmit={submitNk}>
            <div className="grid-2">
              <div className="field">
                <label>Mã nhân khẩu *</label>
                <input value={nkForm.maNhanKhau} onChange={(e) => setNkForm({ ...nkForm, maNhanKhau: e.target.value })} placeholder="VD: NK001" />
                {fieldErr.maNhanKhau && <span className="err">{fieldErr.maNhanKhau}</span>}
              </div>
              <div className="field">
                <label>Họ tên *</label>
                <input value={nkForm.hoTen} onChange={(e) => setNkForm({ ...nkForm, hoTen: e.target.value })} />
                {fieldErr.hoTen && <span className="err">{fieldErr.hoTen}</span>}
              </div>
              <div className="field">
                <label>Ngày sinh *</label>
                <input type="date" value={nkForm.ngaySinh} onChange={(e) => setNkForm({ ...nkForm, ngaySinh: e.target.value })} />
                {fieldErr.ngaySinh && <span className="err">{fieldErr.ngaySinh}</span>}
              </div>
              <div className="field">
                <label>Giới tính</label>
                <select value={nkForm.gioiTinh} onChange={(e) => setNkForm({ ...nkForm, gioiTinh: e.target.value })}>
                  <option value="NAM">Nam</option>
                  <option value="NU">Nữ</option>
                  <option value="KHAC">Khác</option>
                </select>
              </div>
              <div className="field">
                <label>Số CCCD</label>
                <input value={nkForm.soCccd} onChange={(e) => setNkForm({ ...nkForm, soCccd: e.target.value })} />
                {fieldErr.soCccd && <span className="err">{fieldErr.soCccd}</span>}
              </div>
              <div className="field">
                <label>Quan hệ với chủ hộ</label>
                <input value={nkForm.quanHeChuHo} onChange={(e) => setNkForm({ ...nkForm, quanHeChuHo: e.target.value })} />
                {fieldErr.quanHeChuHo && <span className="err">{fieldErr.quanHeChuHo}</span>}
              </div>
              {mode === 'CHUYEN_DEN' && (
                <>
                  <div className="field">
                    <label>Ngày chuyển đến *</label>
                    <input type="date" value={nkForm.ngayChuyenDen} onChange={(e) => setNkForm({ ...nkForm, ngayChuyenDen: e.target.value })} />
                    {fieldErr.ngayChuyenDen && <span className="err">{fieldErr.ngayChuyenDen}</span>}
                  </div>
                  <div className="field">
                    <label>Nơi chuyển từ</label>
                    <input value={nkForm.noiChuyenTu} onChange={(e) => setNkForm({ ...nkForm, noiChuyenTu: e.target.value })} />
                {fieldErr.noiChuyenTu && <span className="err">{fieldErr.noiChuyenTu}</span>}
                  </div>
                </>
              )}
            </div>
            <div className="actions">
              <button type="submit" disabled={dangGui}>{mode === 'THEM' ? 'Lưu nhân khẩu' : 'Lưu chuyển đến'}</button>
            </div>
          </form>
        </div>
      )}

      <div className="card">
        <h2>Lịch sử biến động ({lichSu.length})</h2>
        <table>
          <thead>
            <tr>
              <th>Ngày hiệu lực</th>
              <th>Loại</th>
              <th>Nhân khẩu</th>
              <th>Địa điểm</th>
              <th>Người ghi</th>
            </tr>
          </thead>
          <tbody>
            {lichSu.map((b) => (
              <tr key={b.id}>
                <td>{b.ngayHieuLuc}</td>
                <td><span className="badge">{b.tenLoai}</span></td>
                <td>{b.maNhanKhau} — {b.hoTen}</td>
                <td>{b.diaDiem || '—'}</td>
                <td>{b.nguoiGhi}</td>
              </tr>
            ))}
            {lichSu.length === 0 && (
              <tr><td colSpan={5} style={{ color: '#64748b' }}>Chưa có biến động nào.</td></tr>
            )}
          </tbody>
        </table>
      </div>

      {coQuyenTamTruDoc && (
        <div className="card">
          <h2>Tạm trú / Tạm vắng — US-006 ({tamTruList.length})</h2>
          {coQuyenGhiTamTru && dangO.length > 0 && (
            <form onSubmit={submitTamTru} style={{ marginBottom: 16 }}>
              <div className="grid-2">
                <div className="field">
                  <label>Nhân khẩu *</label>
                  <select value={ttForm.nhanKhauId} onChange={(e) => setTtForm({ ...ttForm, nhanKhauId: e.target.value })}>
                    <option value="">-- Chọn nhân khẩu --</option>
                    {dangO.map((n) => <option key={n.id} value={n.id}>{n.maNhanKhau} — {n.hoTen}</option>)}
                  </select>
                  {fieldErr.nhanKhauId && <span className="err">{fieldErr.nhanKhauId}</span>}
                </div>
                <div className="field">
                  <label>Loại *</label>
                  <select value={ttForm.loai} onChange={(e) => setTtForm({ ...ttForm, loai: e.target.value })}>
                    <option value="TAM_TRU">Tạm trú</option>
                    <option value="TAM_VANG">Tạm vắng</option>
                  </select>
                </div>
                <div className="field">
                  <label>Từ ngày *</label>
                  <input type="date" value={ttForm.tuNgay} onChange={(e) => setTtForm({ ...ttForm, tuNgay: e.target.value })} />
                  {fieldErr.tuNgay && <span className="err">{fieldErr.tuNgay}</span>}
                </div>
                <div className="field">
                  <label>Đến ngày *</label>
                  <input type="date" value={ttForm.denNgay} onChange={(e) => setTtForm({ ...ttForm, denNgay: e.target.value })} />
                  {fieldErr.denNgay && <span className="err">{fieldErr.denNgay}</span>}
                </div>
                <div className="field">
                  <label>Địa điểm</label>
                  <input value={ttForm.diaDiem} onChange={(e) => setTtForm({ ...ttForm, diaDiem: e.target.value })} />
                {fieldErr.diaDiem && <span className="err">{fieldErr.diaDiem}</span>}
                </div>
                <div className="field">
                  <label>Lý do</label>
                  <input value={ttForm.lyDo} onChange={(e) => setTtForm({ ...ttForm, lyDo: e.target.value })} />
                {fieldErr.lyDo && <span className="err">{fieldErr.lyDo}</span>}
                </div>
              </div>
              <div className="actions">
                <button type="submit" disabled={dangGui}>Ghi tạm trú / tạm vắng</button>
              </div>
            </form>
          )}
          <table>
            <thead>
              <tr>
                <th>Nhân khẩu</th>
                <th>Loại</th>
                <th>Thời hạn</th>
                <th>Địa điểm</th>
                <th>Lý do</th>
                {coQuyenGhiTamTru && <th>Thao tác</th>}
              </tr>
            </thead>
            <tbody>
              {tamTruList.map((t) => (
                <tr key={t.id}>
                  <td>{t.maNhanKhau} — {t.hoTen}</td>
                  <td><span className="badge">{t.tenLoai}</span></td>
                  <td>{t.tuNgay} → {t.denNgay}{t.ngayDung && ` (dừng từ ${t.ngayDung})`}</td>
                  <td>{t.diaDiem || '—'}</td>
                  <td>{t.lyDo || '—'}</td>
                  {coQuyenGhiTamTru && (
                    <td>{!t.ngayDung && <button type="button" className="secondary sm" disabled={dangGui} onClick={() => ketThucTamTru(t)}>Dừng</button>}</td>
                  )}
                </tr>
              ))}
              {tamTruList.length === 0 && (
                <tr><td colSpan={coQuyenGhiTamTru ? 6 : 5} style={{ color: '#64748b' }}>Chưa có đăng ký tạm trú / tạm vắng.</td></tr>
              )}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
