import React, { useCallback, useEffect, useRef, useState } from 'react';
import { apiFetch, formatTien } from '../api.js';
import { useTrangBaoCao } from '../PhanTrang.jsx';

const EMPTY_KT = { maKhoanThu: '', tenKhoanThu: '', loai: 'BAT_BUOC', cachTinh: 'THEO_DIEN_TICH', donGia: '', ghiChu: '' };

export default function KhoanThuPage({ coQuyenSua, liveTick }) {
  const [list, setList] = useState([]);
  const [selected, setSelected] = useState(null);
  const [detail, setDetail] = useState(null);
  const [ktForm, setKtForm] = useState(EMPTY_KT);
  const now = new Date();
  const [kyForm, setKyForm] = useState({ thang: now.getMonth() + 1, nam: now.getFullYear(), hanNop: '' });
  const [dotForm, setDotForm] = useState({ tenDot: '', ngayBatDau: '', ngayKetThuc: '' });
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [fieldErr, setFieldErr] = useState({});
  const listAbortRef = useRef(null);
  const selection = useRef(null);
  const { data: kyDetail, page: kyPage, hasNext, load, changePage } =
    useTrangBaoCao(null, liveTick, 'dsPhaiThu', setErr);

  const loadList = useCallback(async () => {
    listAbortRef.current?.abort();
    const ctrl = new AbortController();
    listAbortRef.current = ctrl;
    try {
      const rows = await apiFetch('/api/khoan-thu', { signal: ctrl.signal });
      if (!ctrl.signal.aborted) setList(rows);
    } catch (e) {
      if (!ctrl.signal.aborted) setErr(e.message);
    }
  }, []);

  function loadDetail(id) {
    if (selection.current?.id !== id) {
      selection.current = { id };
      setSelected(null);
      load(null);
    }
    setDetail({ id });
  }

  function loadKy(id) {
    load(`/api/ky-thu/${id}`);
  }

  useEffect(() => {
    loadList();
    return () => listAbortRef.current?.abort();
  }, [loadList, liveTick]);

  useEffect(() => {
    if (!detail) return;
    const ctrl = new AbortController();
    apiFetch(`/api/khoan-thu/${detail.id}`, { signal: ctrl.signal })
      .then(data => { if (!ctrl.signal.aborted) setSelected(data); })
      .catch(e => { if (!ctrl.signal.aborted) setErr(e.message); });
    return () => ctrl.abort();
  }, [detail, liveTick]);

  const taoKhoanThu = async (e) => {
    e.preventDefault();
    setMsg('');
    setErr('');
    setFieldErr({});
    const source = selection.current;
    try {
      const k = await apiFetch('/api/khoan-thu', { method: 'POST', body: JSON.stringify(ktForm) });
      loadList();
      if (selection.current !== source) return;
      setMsg(`Đã tạo khoản thu ${k.maKhoanThu}`);
      setKtForm(EMPTY_KT);
      loadDetail(k.id);
    } catch (e2) {
      if (selection.current !== source) return;
      setErr(e2.message);
      setFieldErr(e2.loi || {});
    }
  };

  const lapKy = async (e) => {
    e.preventDefault();
    setMsg('');
    setErr('');
    setFieldErr({});
    const source = selection.current;
    try {
      const kq = await apiFetch(`/api/khoan-thu/${selected.khoanThu.id}/ky`, {
        method: 'POST',
        body: JSON.stringify({ thang: Number(kyForm.thang), nam: Number(kyForm.nam), hanNop: kyForm.hanNop }),
      });
      if (selection.current !== source) return;
      setMsg(`Kỳ ${kq.kyThu.thang}/${kq.kyThu.nam}: lập mới ${kq.lapMoi}, giữ nguyên ${kq.giuNguyen}, chưa lập được ${kq.chuaLapDuoc}`);
      loadDetail(selected.khoanThu.id);
      loadKy(kq.kyThu.id);
    } catch (e2) {
      if (selection.current !== source) return;
      setErr(e2.message);
      setFieldErr(e2.loi || {});
    }
  };

  const lapLai = async (kyId) => {
    setMsg('');
    setErr('');
    const source = selection.current;
    try {
      const kq = await apiFetch(`/api/ky-thu/${kyId}/lap-lai`, { method: 'POST' });
      if (selection.current !== source) return;
      setMsg(`Đã lập lại: bổ sung ${kq.lapMoi} hộ, giữ nguyên ${kq.giuNguyen}, chưa lập được ${kq.chuaLapDuoc}`);
      loadKy(kyId);
    } catch (e) {
      if (selection.current !== source) return;
      setErr(e.message);
    }
  };

  const moDot = async (e) => {
    e.preventDefault();
    setMsg('');
    setErr('');
    setFieldErr({});
    const source = selection.current;
    try {
      await apiFetch(`/api/khoan-thu/${selected.khoanThu.id}/dot`, { method: 'POST', body: JSON.stringify(dotForm) });
      if (selection.current !== source) return;
      setMsg(`Đã mở đợt đóng góp ${dotForm.tenDot}`);
      setDotForm({ tenDot: '', ngayBatDau: '', ngayKetThuc: '' });
      loadDetail(selected.khoanThu.id);
    } catch (e2) {
      if (selection.current !== source) return;
      setErr(e2.message);
      setFieldErr(e2.loi || {});
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1>Khoản thu &amp; Kỳ thu (US-008, US-009)</h1>
      </div>

      {msg && <div className="alert success">{msg}</div>}
      {err && <div className="alert error">{err}</div>}

      {coQuyenSua && (
        <div className="card">
          <h2>Tạo khoản thu mới (US-008)</h2>
          <form onSubmit={taoKhoanThu}>
            <div className="grid-2">
              <div className="field">
                <label>Mã khoản thu *</label>
                <input value={ktForm.maKhoanThu} onChange={(e) => setKtForm({ ...ktForm, maKhoanThu: e.target.value })} placeholder="VD: PDV, PQL, QKH" />
                {fieldErr.maKhoanThu && <span className="err">{fieldErr.maKhoanThu}</span>}
              </div>
              <div className="field">
                <label>Tên khoản thu *</label>
                <input value={ktForm.tenKhoanThu} onChange={(e) => setKtForm({ ...ktForm, tenKhoanThu: e.target.value })} placeholder="VD: Phí dịch vụ" />
                {fieldErr.tenKhoanThu && <span className="err">{fieldErr.tenKhoanThu}</span>}
              </div>
              <div className="field">
                <label>Loại *</label>
                <select value={ktForm.loai} onChange={(e) => setKtForm({ ...ktForm, loai: e.target.value })}>
                  <option value="BAT_BUOC">Bắt buộc</option>
                  <option value="TU_NGUYEN">Tự nguyện</option>
                </select>
              </div>
              {ktForm.loai === 'BAT_BUOC' && (
                <>
                  <div className="field">
                    <label>Cách tính *</label>
                    <select value={ktForm.cachTinh} onChange={(e) => setKtForm({ ...ktForm, cachTinh: e.target.value })}>
                      <option value="THEO_DIEN_TICH">Theo diện tích (đ/m²)</option>
                      <option value="THEO_HO">Cố định theo hộ (đ/hộ)</option>
                    </select>
                  </div>
                  <div className="field">
                    <label>Đơn giá (đồng) *</label>
                    <input value={ktForm.donGia} onChange={(e) => setKtForm({ ...ktForm, donGia: e.target.value })} placeholder="VD: 7.000" />
                    {fieldErr.donGia && <span className="err">{fieldErr.donGia}</span>}
                  </div>
                </>
              )}
              <div className="field">
                <label>Ghi chú</label>
                <input value={ktForm.ghiChu} onChange={(e) => setKtForm({ ...ktForm, ghiChu: e.target.value })} />
              </div>
            </div>
            <div className="actions">
              <button type="submit">Tạo khoản thu</button>
            </div>
          </form>
        </div>
      )}

      <div className="card">
        <h2>Danh mục khoản thu ({list.length})</h2>
        <table>
          <thead>
            <tr>
              <th>Mã</th>
              <th>Tên khoản thu</th>
              <th>Loại</th>
              <th>Cách tính</th>
              <th>Đơn giá</th>
              <th>Chi tiết</th>
            </tr>
          </thead>
          <tbody>
            {list.map((k) => (
              <tr key={k.id}>
                <td><strong>{k.maKhoanThu}</strong></td>
                <td>{k.tenKhoanThu}</td>
                <td><span className="badge">{k.tenLoai}</span></td>
                <td>{k.tenCachTinh || '—'}</td>
                <td>{k.donGia ? formatTien(k.donGia) : '—'}</td>
                <td>
                  <button className="secondary sm" onClick={() => loadDetail(k.id)}>
                    Xem kỳ / đợt
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {selected && (
        <div className="card">
          <h2>
            {selected.khoanThu.maKhoanThu} — {selected.khoanThu.tenKhoanThu} ({selected.khoanThu.tenLoai})
          </h2>

          {selected.khoanThu.loai === 'BAT_BUOC' ? (
            <>
              {coQuyenSua && (
                <form onSubmit={lapKy} style={{ marginBottom: 16 }}>
                  <div className="grid-2">
                    <div className="field">
                      <label>Tháng *</label>
                      <input type="number" min="1" max="12" value={kyForm.thang} onChange={(e) => setKyForm({ ...kyForm, thang: e.target.value })} />
                      {fieldErr.thang && <span className="err">{fieldErr.thang}</span>}
                    </div>
                    <div className="field">
                      <label>Năm *</label>
                      <input type="number" min="2000" max="2100" value={kyForm.nam} onChange={(e) => setKyForm({ ...kyForm, nam: e.target.value })} />
                      {fieldErr.nam && <span className="err">{fieldErr.nam}</span>}
                    </div>
                    <div className="field">
                      <label>Hạn nộp</label>
                      <input type="date" value={kyForm.hanNop} onChange={(e) => setKyForm({ ...kyForm, hanNop: e.target.value })} />
                    </div>
                  </div>
                  <div className="actions">
                    <button type="submit">Lập kỳ thu (US-009)</button>
                  </div>
                </form>
              )}
              <table>
                <thead>
                  <tr>
                    <th>Kỳ</th>
                    <th>Đơn giá chụp</th>
                    <th>Hạn nộp</th>
                    <th>Người lập</th>
                    <th>Thao tác</th>
                  </tr>
                </thead>
                <tbody>
                  {selected.dsKy.map((ky) => (
                    <tr key={ky.id}>
                      <td><strong>Tháng {ky.thang}/{ky.nam}</strong></td>
                      <td>{formatTien(ky.donGia)}</td>
                      <td>{ky.hanNop || '—'}</td>
                      <td>{ky.nguoiLap}</td>
                      <td style={{ display: 'flex', gap: 6 }}>
                        <button className="secondary sm" onClick={() => loadKy(ky.id)}>Bảng phải thu</button>
                        {coQuyenSua && <button className="sm" onClick={() => lapLai(ky.id)}>Lập lại</button>}
                      </td>
                    </tr>
                  ))}
                  {selected.dsKy.length === 0 && (
                    <tr><td colSpan={5} style={{ color: '#64748b' }}>Chưa lập kỳ thu nào.</td></tr>
                  )}
                </tbody>
              </table>
            </>
          ) : (
            <>
              {coQuyenSua && (
                <form onSubmit={moDot} style={{ marginBottom: 16 }}>
                  <div className="grid-2">
                    <div className="field">
                      <label>Tên đợt đóng góp *</label>
                      <input value={dotForm.tenDot} onChange={(e) => setDotForm({ ...dotForm, tenDot: e.target.value })} placeholder="VD: Quỹ khuyến học 2026" />
                      {fieldErr.tenDot && <span className="err">{fieldErr.tenDot}</span>}
                    </div>
                    <div className="field">
                      <label>Từ ngày *</label>
                      <input type="date" value={dotForm.ngayBatDau} onChange={(e) => setDotForm({ ...dotForm, ngayBatDau: e.target.value })} />
                      {fieldErr.ngayBatDau && <span className="err">{fieldErr.ngayBatDau}</span>}
                    </div>
                    <div className="field">
                      <label>Đến ngày *</label>
                      <input type="date" value={dotForm.ngayKetThuc} onChange={(e) => setDotForm({ ...dotForm, ngayKetThuc: e.target.value })} />
                      {fieldErr.ngayKetThuc && <span className="err">{fieldErr.ngayKetThuc}</span>}
                    </div>
                  </div>
                  <div className="actions">
                    <button type="submit">Mở đợt đóng góp</button>
                  </div>
                </form>
              )}
              <table>
                <thead>
                  <tr>
                    <th>Tên đợt</th>
                    <th>Thời gian nhận</th>
                    <th>Người mở</th>
                  </tr>
                </thead>
                <tbody>
                  {selected.dsDot.map((d) => (
                    <tr key={d.id}>
                      <td><strong>{d.tenDot}</strong></td>
                      <td>{d.ngayBatDau} → {d.ngayKetThuc}</td>
                      <td>{d.nguoiMo}</td>
                    </tr>
                  ))}
                  {selected.dsDot.length === 0 && (
                    <tr><td colSpan={3} style={{ color: '#64748b' }}>Chưa có đợt đóng góp nào.</td></tr>
                  )}
                </tbody>
              </table>
            </>
          )}
        </div>
      )}

      {kyDetail && (
        <div className="card">
          <h2>
            Bảng phải thu — {kyDetail.kyThu.tenKhoanThu} (Tháng {kyDetail.kyThu.thang}/{kyDetail.kyThu.nam})
          </h2>
          <table>
            <thead>
              <tr>
                <th>Hộ</th>
                <th>Căn hộ</th>
                <th>Diện tích</th>
                <th>Phải thu</th>
                <th>Đã thu</th>
                <th>Còn thiếu</th>
                <th>Trạng thái</th>
              </tr>
            </thead>
            <tbody>
              {kyDetail.dsPhaiThu.map((p) => (
                <tr key={p.id}>
                  <td><strong>{p.maHo}</strong> ({p.nguoiDaiDien})</td>
                  <td>{p.maCanHo}</td>
                  <td>{p.dienTich ?? '—'}</td>
                  <td>{formatTien(p.soPhaiThu)}</td>
                  <td>{formatTien(p.soDaThu)}</td>
                  <td><strong>{formatTien(p.soConThieu)}</strong></td>
                  <td>
                    <span className={`badge ${p.trangThai === 'DA_LAP' ? 'ok' : 'off'}`}>
                      {p.trangThai === 'DA_LAP' ? 'Đã lập' : (p.lyDoChuaLap || 'Chưa lập được')}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          {(kyPage > 0 || hasNext) && (
            <div className="actions" style={{ marginTop: 12 }}>
              <button type="button" className="secondary sm" disabled={kyPage === 0}
                      onClick={() => changePage(kyPage - 1)}>
                Trang trước
              </button>
              <span style={{ alignSelf: 'center', color: '#64748b' }}>Trang {kyPage + 1}</span>
              <button type="button" className="secondary sm" disabled={!hasNext}
                      onClick={() => changePage(kyPage + 1)}>
                Trang sau
              </button>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
