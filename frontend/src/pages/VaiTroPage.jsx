import React, { useEffect, useState } from 'react';
import { apiFetch } from '../api.js';
import { DauTrang } from '../giaoDien.jsx';
import { useMotLan } from '../motLan.js';
import { NHOM_QUYEN, coTrongChuoi, datQuyen } from '../quyen.js';

const MOI = { id: null, maVaiTro: '', tenVaiTro: '', quyenChuoi: '' };

/** "Kế toán" → "KE_TOAN" */
const maTuTen = (ten) => ten.normalize('NFD').replace(/\p{M}/gu, '').replace(/đ/gi, 'd').toUpperCase().replace(/[^A-Z0-9]+/g, '_').replace(/^_|_$/g, '');

/** Vai trò và bảng quyền. `sua` là bản đang sửa dở, giữ phiên bản lúc bắt đầu sửa để không đè lên người khác. */
export default function VaiTroPage({ coQuyenSua, liveTick }) {
  const [ds, setDs] = useState([]);
  const [chonId, setChonId] = useState(null);
  const [sua, setSua] = useState(null);
  const [revision, setRevision] = useState(0);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [loi, setLoi] = useState({});
  const [dangGui, motLan] = useMotLan();

  useEffect(() => {
    const ctrl = new AbortController();
    apiFetch('/api/vai-tro', { signal: ctrl.signal })
      .then((kq) => { if (!ctrl.signal.aborted) setDs(kq); })
      .catch((e) => { if (!ctrl.signal.aborted) setErr(e.message); });
    return () => ctrl.abort();
  }, [liveTick, revision]);

  const vt = sua || ds.find(v => v.id === chonId) || ds[0];
  const laQuanTri = vt?.maVaiTro === 'QUAN_TRI';
  const suaDuoc = coQuyenSua && !laQuanTri;
  const boSua = () => { setSua(null); setLoi({}); setErr(''); };
  const chon = (id) => {
    if (sua && !window.confirm('Bỏ thay đổi chưa lưu?')) return;
    boSua();
    setMsg('');
    setChonId(id);
  };
  const them = () => { boSua(); setMsg(''); setSua(MOI); };
  const doi = (phan) => setSua({ ...vt, ...phan });

  const luu = (e) => {
    e.preventDefault();
    if (!vt.quyenChuoi) { setLoi({ quyenChuoi: 'Chọn ít nhất một quyền' }); return undefined; }
    return motLan(async () => {
      setMsg('');
      setErr('');
      setLoi({});
      const { tenVaiTro, quyenChuoi, phienBan } = vt;
      const maVaiTro = vt.maVaiTro || maTuTen(tenVaiTro);
      try {
        const kq = vt.id
          ? await apiFetch(`/api/vai-tro/${vt.id}`, { method: 'PUT', body: JSON.stringify({ tenVaiTro, quyenChuoi, phienBan }) })
          : await apiFetch('/api/vai-tro', { method: 'POST', body: JSON.stringify({ maVaiTro, tenVaiTro, quyenChuoi }) });
        setMsg(`Đã lưu vai trò ${tenVaiTro}`);
        setChonId(vt.id || kq?.id);
        setSua(null);
        setRevision(v => v + 1);
      } catch (e2) {
        setErr(e2.message);
        setLoi(e2.loi || {});
      }
    });
  };

  const oTick = (m, kyTu, nhan) => (
    <input type="checkbox" aria-label={`${m.ten}: ${nhan}`} disabled={!suaDuoc || dangGui || coTrongChuoi(vt.quyenChuoi, '*', kyTu)}
           checked={coTrongChuoi(vt.quyenChuoi, m.bang, kyTu)}
           onChange={(e) => doi({ quyenChuoi: datQuyen(vt.quyenChuoi, m.bang, kyTu, e.target.checked) })} />
  );

  return (
    <div>
      <DauTrang ten="Vai trò">
        {coQuyenSua && <button type="button" onClick={them} disabled={sua && !sua.id}>Thêm vai trò</button>}
      </DauTrang>
      {msg && <div className="alert success">{msg}</div>}
      {err && <div className="alert error">{err}</div>}

      {vt && (
        <div className="vai-tro">
          <ul className="ds-chon" aria-label="Danh sách vai trò">
            {ds.map(v => (
              <li key={v.id}><button type="button" aria-current={v.id === vt.id} onClick={() => chon(v.id)}>{v.tenVaiTro}</button></li>
            ))}
          </ul>
          <form onSubmit={luu}>
            <h2>{vt.id ? vt.tenVaiTro : 'Vai trò mới'}</h2>
            {laQuanTri && <p className="phu">Quản trị viên luôn có toàn quyền, không sửa được.</p>}
            {suaDuoc && (
              <div className="grid-2">
                <div className="field">
                  <label htmlFor="vt-ten">Tên vai trò *</label>
                  <input id="vt-ten" value={vt.tenVaiTro} placeholder="VD: Kế toán" onChange={(e) => doi({ tenVaiTro: e.target.value })} />
                  {loi.tenVaiTro && <span className="err">{loi.tenVaiTro}</span>}
                </div>
                {!vt.id && (
                  <div className="field">
                    <label htmlFor="vt-ma">Mã vai trò</label>
                    <input id="vt-ma" value={vt.maVaiTro} placeholder={maTuTen(vt.tenVaiTro) || 'Tự đặt theo tên'}
                           onChange={(e) => doi({ maVaiTro: e.target.value })} />
                    {loi.maVaiTro && <span className="err">{loi.maVaiTro}</span>}
                  </div>
                )}
              </div>
            )}
            <table className="bang-quyen">
              <thead><tr><th>Được làm gì</th><th className="giua">Xem</th><th className="giua">Thêm, sửa</th><th>Quyền riêng</th></tr></thead>
              {NHOM_QUYEN.map(n => (
                <tbody key={n.ten}>
                  <tr><th colSpan={4} scope="rowgroup">{n.ten}</th></tr>
                  {n.muc.map(m => (
                    <tr key={m.bang}>
                      <td>{m.ten}</td>
                      <td className="giua">{oTick(m, 'r', 'xem')}</td>
                      <td className="giua">{!m.chiXem && oTick(m, 'w', 'thêm, sửa')}</td>
                      <td>{m.rieng && <label className="o-tick">{oTick(m, 'e', m.rieng)}{m.rieng}</label>}</td>
                    </tr>
                  ))}
                </tbody>
              ))}
            </table>
            {loi.quyenChuoi && <p className="err">{loi.quyenChuoi}</p>}
            {suaDuoc && (
              <div className="actions">
                <button type="submit" disabled={dangGui || !sua}>Lưu vai trò</button>
                {sua && <button type="button" className="secondary" disabled={dangGui} onClick={boSua}>Hủy</button>}
              </div>
            )}
          </form>
        </div>
      )}
    </div>
  );
}
