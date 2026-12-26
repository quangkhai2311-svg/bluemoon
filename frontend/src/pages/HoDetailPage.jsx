import React, { useCallback, useEffect, useLayoutEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { apiFetch } from '../api.js';
import { useLanCuoi, ChiaTrang } from '../PhanTrang.jsx';
import { DauTrang, HienRa, Tabs } from '../giaoDien.jsx';
import { useMotLan } from '../motLan.js';
import { docNgay, hienNgay } from '../ngayGio.js';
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
  const [mode, setMode] = useState(null); // THEM | CHUYEN_DEN | null là đang đóng
  const [chuyenDiId, setChuyenDiId] = useState(null);
  const [suaId, setSuaId] = useState(null);
  const [cdForm, setCdForm] = useState({ ngayChuyenDi: '', noiChuyenDen: '' });
  const [kieuHo, setKieuHo] = useState(null); // SUA | CHU_HO | TACH | NHAP | DONG
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [moTamTru, setMoTamTru] = useState(false);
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
        setMsg('Đã ghi tạm trú, tạm vắng');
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

  useLayoutEffect(() => {
    setKieuHo(null);
    setSuaId(null);
  }, [id]);

  const ketThucTamTru = (t) => motLan(async () => {
    const homNay = new Date().toLocaleDateString('sv-SE');
    const nhap = window.prompt(`Dừng ${t.tenLoai.toLowerCase()} của ${t.hoTen} từ ngày nào? Ví dụ: 05/12/2026`,
      hienNgay(t.tuNgay > homNay ? t.tuNgay : t.denNgay < homNay ? t.denNgay : homNay));
    if (!nhap) return;
    setMsg('');
    const ngayDung = docNgay(nhap);
    if (!ngayDung) { setErr('Ngày dừng phải có dạng ngày/tháng/năm, ví dụ 05/12/2026'); return; }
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
  /** Mỗi lúc chỉ mở một form. Chữ đang gõ dở ở form thêm người vẫn được giữ. */
  const moForm = ({ kieu = null, sua = null, di = null, them = null }) => {
    setMsg(''); setErr(''); setFieldErr({});
    setKieuHo(kieu); setSuaId(sua); setChuyenDiId(di); setMode(them);
  };
  const dangSua = dangO.find((n) => n.id === suaId);

  return (
    <div>
      <DauTrang ten={`Hộ ${ho.maHo}`} quayLai={{ den: '/ho', ten: 'Hộ gia đình' }}>
        {suaDuocHo && <button type="button" className="secondary" onClick={() => moForm({ kieu: 'SUA' })}>Sửa thông tin</button>}
        {coQuyenSua && (
          <>
            <button type="button" className="secondary" disabled={!dangO.some(n => n.id !== ho.chuHoId)}
                    onClick={() => moForm({ kieu: 'CHU_HO' })}>{ho.chuHoId ? 'Đổi chủ hộ' : 'Chọn chủ hộ'}</button>
            <button type="button" className="secondary" disabled={!doiDuocHo || !coQuyenXemCanHo || dangO.length < 2}
                    onClick={() => moForm({ kieu: 'TACH' })}>Tách hộ</button>
            <button type="button" className="secondary" disabled={!doiDuocHo || !dangO.length}
                    onClick={() => moForm({ kieu: 'NHAP' })}>Nhập hộ</button>
            <button type="button" className="secondary" disabled={!doiDuocHo}
                    onClick={() => moForm({ kieu: 'DONG' })}>Đóng hộ</button>
          </>
        )}
      </DauTrang>

      <dl className="thong-tin">
        <div><dt>{ho.chuHoId ? 'Chủ hộ' : 'Người đại diện'}</dt><dd>{ho.nguoiDaiDien}</dd></div>
        <div><dt>Căn hộ</dt><dd>{ho.maCanHo}, {ho.dienTich} m²</dd></div>
        <div><dt>Điện thoại</dt><dd>{ho.soDienThoai || '—'}</dd></div>
        <div><dt>Ngày lập</dt><dd>{hienNgay(ho.ngayLap)}</dd></div>
        {ho.ngayDong && <div><dt>Đã đóng từ</dt><dd>{hienNgay(ho.ngayDong)}</dd></div>}
      </dl>

      {msg && <div className="alert success">{msg}</div>}
      {err && <div className="alert error">{err}</div>}

      {suaDuocHo && kieuHo === 'SUA' && (
        <SuaHo key={`${ho.id}-SUA`} ho={ho} onDong={() => setKieuHo(null)}
               onXong={(thongBao) => { setKieuHo(null); setMsg(thongBao); load(); }} />
      )}
      {coQuyenSua && kieuHo && kieuHo !== 'SUA' && (
        <BienDongHo key={`${ho.id}-${kieuHo}`} kieu={kieuHo} ho={ho} dangO={dangO} onDong={() => setKieuHo(null)}
                    onXong={(thongBao) => { setKieuHo(null); setMsg(thongBao); load(); }} />
      )}

      <Tabs nhan="Thông tin của hộ" ds={[
        { ma: 'nk', ten: 'Nhân khẩu', noiDung: <>
      <div className="dau-khoi">
        <h2>Nhân khẩu đang ở</h2>
        {ghiDuocBienDong && (
          <div className="actions" style={{ margin: 0 }}>
            <button type="button" className="secondary sm" aria-expanded={mode === 'THEM'} onClick={() => moForm({ them: mode === 'THEM' ? null : 'THEM' })}>Thêm nhân khẩu</button>
            <button type="button" className="secondary sm" aria-expanded={mode === 'CHUYEN_DEN'} onClick={() => moForm({ them: mode === 'CHUYEN_DEN' ? null : 'CHUYEN_DEN' })}>Ghi chuyển đến</button>
          </div>
        )}
      </div>
      {coQuyenSua && dangSua && (
        <HienRa key={`sua-${dangSua.id}`}><SuaNhanKhau hoId={id} nhanKhau={dangSua} laChuHo={dangSua.id === ho.chuHoId}
                     onDong={() => setSuaId(null)}
                     onXong={(thongBao) => { setSuaId(null); setErr(''); setMsg(thongBao); load(); }} /></HienRa>
      )}

      {doiDuocHo && chuyenDiId && (
        <HienRa key={`di-${chuyenDiId}`}>
        <div className="khung-nhap">
          <h2>Ghi chuyển đi: {dangO.find((n) => n.id === chuyenDiId)?.hoTen}</h2>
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
        </HienRa>
      )}

      {ghiDuocBienDong && mode && (
        <HienRa key={mode}>
        <div className="khung-nhap">
          <h2>{mode === 'THEM' ? 'Nhân khẩu mới' : 'Người chuyển đến'}</h2>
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
              <button type="button" className="secondary" onClick={() => setMode(null)}>Đóng</button>
            </div>
          </form>
        </div>
        </HienRa>
      )}

      <div className="card">
        <ChiaTrang ds={dangO}>{(dong) => (
<table>
          <thead>
            <tr>
              <th>Mã</th>
              <th>Họ tên</th>
              <th>Ngày sinh</th>
              <th>Giới tính</th>
              {coQuyenXemCccd && <th>Số CCCD</th>}
              <th>Quan hệ</th>
              {cuTru && <th>Cư trú</th>}
              {coQuyenSua && <th aria-label="Thao tác" />}
            </tr>
          </thead>
          <tbody>
            {dong.map((n) => (
              <tr key={n.id} className={n.id === suaId || n.id === chuyenDiId ? 'dang-chon' : undefined}>
                <td><strong>{n.maNhanKhau}</strong></td>
                <td>{n.hoTen}</td>
                <td>{hienNgay(n.ngaySinh)}</td>
                <td>{n.tenGioiTinh || '—'}</td>
                {coQuyenXemCccd && <td>{n.soCccd || '—'}</td>}
                <td>{n.id === ho.chuHoId ? 'Chủ hộ' : n.quanHeChuHo || '—'}</td>
                {cuTru && <td>{cuTru[n.id] || 'Thường trú'}</td>}
                {coQuyenSua && (
                  <td className="viec">
                    <button type="button" onClick={() => moForm({ sua: n.id })}>Sửa</button>
                    <button type="button" className="danger" disabled={!doiDuocHo} onClick={() => { moForm({ di: n.id }); setCdForm({ ngayChuyenDi: '', noiChuyenDen: '' }); }}>
                      Chuyển đi
                    </button>
                  </td>
                )}
              </tr>
            ))}
            {dangO.length === 0 && (
              <tr><td colSpan={5 + (coQuyenXemCccd ? 1 : 0) + (coQuyenSua ? 1 : 0) + (cuTru ? 1 : 0)} className="trong">Chưa có nhân khẩu nào.</td></tr>
            )}
          </tbody>
        </table>
        )}</ChiaTrang>
      </div>
        </> },
        { ma: 'tt', ten: 'Tạm trú, tạm vắng', noiDung: coQuyenTamTruDoc && (
        <div className="card">
          {coQuyenGhiTamTru && dangO.length > 0 && !moTamTru && (
            <div className="actions" style={{ margin: '0 0 12px' }}>
              <button type="button" className="secondary sm" onClick={() => setMoTamTru(true)}>Ghi tạm trú, tạm vắng</button>
            </div>
          )}
          {coQuyenGhiTamTru && dangO.length > 0 && moTamTru && (
            <form className="khung-nhap" onSubmit={submitTamTru}>
              <div className="grid-2">
                <div className="field">
                  <label>Nhân khẩu *</label>
                  <select value={ttForm.nhanKhauId} onChange={(e) => setTtForm({ ...ttForm, nhanKhauId: e.target.value })}>
                    <option value="">Chọn nhân khẩu</option>
                    {dangO.map((n) => <option key={n.id} value={n.id}>{n.maNhanKhau} {n.hoTen}</option>)}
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
                <button type="submit" disabled={dangGui}>Lưu tạm trú, tạm vắng</button>
                <button type="button" className="secondary" onClick={() => setMoTamTru(false)}>Đóng</button>
              </div>
            </form>
          )}
          <ChiaTrang ds={tamTruList}>{(dong) => (
<table>
            <thead>
              <tr>
                <th>Nhân khẩu</th>
                <th>Loại</th>
                <th>Thời hạn</th>
                <th>Địa điểm</th>
                <th>Lý do</th>
                {coQuyenGhiTamTru && <th aria-label="Thao tác" />}
              </tr>
            </thead>
            <tbody>
              {dong.map((t) => (
                <tr key={t.id}>
                  <td>{t.hoTen}, {t.maNhanKhau}</td>
                  <td>{t.tenLoai}</td>
                  <td>{hienNgay(t.tuNgay)} đến {hienNgay(t.denNgay)}{t.ngayDung && `, dừng từ ${hienNgay(t.ngayDung)}`}</td>
                  <td className="dai">{t.diaDiem || '—'}</td>
                  <td className="dai">{t.lyDo || '—'}</td>
                  {coQuyenGhiTamTru && (
                    <td className="viec">{!t.ngayDung && <button type="button" disabled={dangGui} onClick={() => ketThucTamTru(t)}>Dừng</button>}</td>
                  )}
                </tr>
              ))}
              {tamTruList.length === 0 && (
                <tr><td colSpan={coQuyenGhiTamTru ? 6 : 5} className="trong">Chưa có đăng ký tạm trú, tạm vắng.</td></tr>
              )}
            </tbody>
          </table>
          )}</ChiaTrang>
        </div>
      ) },
        { ma: 'ls', ten: 'Lịch sử biến động', noiDung:
      <div className="card">
        <ChiaTrang ds={lichSu}>{(dong) => (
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
            {dong.map((b) => (
              <tr key={b.id}>
                <td>{hienNgay(b.ngayHieuLuc)}</td>
                <td>{b.tenLoai}</td>
                <td>{b.hoTen}, {b.maNhanKhau}</td>
                <td className="dai">{b.diaDiem || '—'}</td>
                <td>{b.nguoiGhi}</td>
              </tr>
            ))}
            {lichSu.length === 0 && (
              <tr><td colSpan={5} className="trong">Chưa có biến động nào.</td></tr>
            )}
          </tbody>
        </table>
        )}</ChiaTrang>
      </div>
        },
      ]} />
    </div>
  );
}
