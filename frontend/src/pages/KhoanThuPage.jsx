import React, { useCallback, useEffect, useRef, useState } from 'react';
import { apiDownload, apiFetch, formatTien } from '../api.js';
import { useTrangBaoCao } from '../PhanTrang.jsx';
import { thuocTinhNutSuaHuy } from '../quyenPhieu.js';
import { useMotLan } from '../motLan.js';
import { hienThoiDiem } from '../ngayGio.js';
import { usePhieuXacNhan } from '../PhieuXacNhan.jsx';
import DonGiaKhoanThu from './DonGiaKhoanThu.jsx';

const EMPTY_KT = { maKhoanThu: '', tenKhoanThu: '', loai: 'BAT_BUOC', cachTinh: 'THEO_DIEN_TICH', donGia: '', ghiChu: '' };

/** Khoản tự nguyện không có đơn giá: ô đó đang ẩn nên giá trị gõ từ trước không được gửi theo. */
function khoanThuCanGui(f) {
  return f.loai === 'TU_NGUYEN' ? { ...f, cachTinh: null, donGia: null } : f;
}

export default function KhoanThuPage({
  coQuyenXuat,
  coQuyenSua,
  coQuyenPhaiThu,
  coQuyenDongGop,
  coQuyenLapKy = coQuyenSua && coQuyenPhaiThu,
  coQuyenLapLai = coQuyenSua && coQuyenPhaiThu,
  coQuyenChotKy = coQuyenSua && coQuyenPhaiThu,
  coQuyenHuyKy = coQuyenSua && coQuyenPhaiThu,
  coQuyenMoDot = coQuyenSua,
  coQuyenMoChot = false,
  coQuyenDoiGia = coQuyenSua,
  coQuyenXemKy = true,
  coQuyenXemPhaiThu = true,
  coQuyenXemDot = true,
  coQuyenXemDongGop = true,
  liveTick,
}) {
  const [list, setList] = useState([]);
  const [selected, setSelected] = useState(null);
  const [detail, setDetail] = useState(null);
  const [savingDot, setSavingDot] = useState(false);
  const [ktForm, setKtForm] = useState(EMPTY_KT);
  const now = new Date();
  const [kyForm, setKyForm] = useState({ thang: now.getMonth() + 1, nam: now.getFullYear(), hanNop: '' });
  const [xemTruoc, setXemTruoc] = useState(null);
  const [dieuChinh, setDieuChinh] = useState(null);
  const [dotForm, setDotForm] = useState({ tenDot: '', ngayBatDau: '', ngayKetThuc: '' });
  const [dotDangXem, setDotDangXem] = useState(null);
  const [dotDetail, setDotDetail] = useState(null);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [fieldErr, setFieldErr] = useState({});
  const [dangGui, motLan] = useMotLan();
  const listAbortRef = useRef(null);
  const xacNhan = usePhieuXacNhan({ coQuyenIn: coQuyenDongGop, onError: setErr });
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
      setDotDangXem(null);
      setDotDetail(null);
      xacNhan.dong();
      setXemTruoc(null);
      setDieuChinh(null);
      load(null);
    }
    setDetail({ id });
  }

  function loadKy(id) {
    setDieuChinh(null);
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

  const taoKhoanThu = (e) => {
    e.preventDefault();
    return motLan(async () => {
      setMsg('');
      setErr('');
      setFieldErr({});
      const source = selection.current;
      try {
        const k = await apiFetch('/api/khoan-thu', { method: 'POST', body: JSON.stringify(khoanThuCanGui(ktForm)) });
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
    });
  };

  const lapKy = (e) => {
    e.preventDefault();
    return motLan(async () => {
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
        setXemTruoc(null);
        loadDetail(selected.khoanThu.id);
        loadKy(kq.kyThu.id);
      } catch (e2) {
        if (selection.current !== source) return;
        setErr(e2.message);
        setFieldErr(e2.loi || {});
      }
    });
  };

  const lapLai = (kyId) => motLan(async () => {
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
  });

  const soatKy = async () => {
    setErr('');
    setFieldErr({});
    setXemTruoc(null);
    const source = selection.current;
    try {
      const params = new URLSearchParams({ thang: kyForm.thang, nam: kyForm.nam });
      const kq = await apiFetch(`/api/khoan-thu/${selected.khoanThu.id}/xem-truoc?${params}`);
      if (selection.current === source) setXemTruoc(kq);
    } catch (e) {
      if (selection.current !== source) return;
      setErr(e.message);
      setFieldErr(e.loi || {});
    }
  };

  const huyKy = (ky) => motLan(async () => {
    const lyDo = window.prompt(`Lý do hủy kỳ tháng ${ky.thang}/${ky.nam} (xóa số phải thu của mọi hộ trong kỳ):`);
    if (!lyDo || !lyDo.trim()) return;
    setMsg('');
    setErr('');
    const source = selection.current;
    try {
      await apiFetch(`/api/ky-thu/${ky.id}/huy`, { method: 'POST', body: JSON.stringify({ lyDo }) });
      if (selection.current !== source) return;
      setMsg(`Đã hủy kỳ tháng ${ky.thang}/${ky.nam}`);
      setXemTruoc(null);
      load(null);
      loadDetail(selected.khoanThu.id);
    } catch (e) {
      if (selection.current === source) setErr(e.message);
    }
  });

  const luuDieuChinh = (e) => {
    e.preventDefault();
    return motLan(async () => {
      setMsg('');
      setErr('');
      setFieldErr({});
      const source = selection.current;
      try {
        await apiFetch(`/api/phai-thu/${dieuChinh.id}/dieu-chinh`, {
          method: 'POST', body: JSON.stringify({ soPhaiThuMoi: dieuChinh.soPhaiThuMoi, lyDo: dieuChinh.lyDo, phienBan: dieuChinh.phienBan }),
        });
        if (selection.current !== source) return;
        setMsg(`Đã điều chỉnh số phải thu của hộ ${dieuChinh.maHo}`);
        setDieuChinh(null);
        changePage(kyPage);
      } catch (e2) {
        if (selection.current !== source) return;
        setErr(e2.message);
        setFieldErr(e2.loi || {});
      }
    });
  };

  const chotKy = (kyId) => motLan(async () => {
    setMsg('');
    setErr('');
    const source = selection.current;
    try {
      const ky = await apiFetch(`/api/ky-thu/${kyId}/chot`, { method: 'POST' });
      if (selection.current !== source) return;
      setMsg(`Đã chốt sổ kỳ tháng ${ky.thang}/${ky.nam} — khóa mọi thao tác ghi/hủy phiếu`);
      setDieuChinh(null);
      if (selected) loadDetail(selected.khoanThu.id);
      if (kyDetail?.kyThu?.id === kyId) loadKy(kyId);
    } catch (e) {
      if (selection.current === source) setErr(e.message);
    }
  });

  const moChotKy = (ky) => motLan(async () => {
    if (!window.confirm(`Mở lại sổ kỳ tháng ${ky.thang}/${ky.nam}? Phiếu thu của kỳ này sẽ sửa, hủy được trở lại. Việc này được ghi vào nhật ký.`)) return;
    setMsg('');
    setErr('');
    const source = selection.current;
    try {
      await apiFetch(`/api/ky-thu/${ky.id}/mo-chot`, { method: 'POST' });
      if (selection.current !== source) return;
      setMsg(`Đã mở lại sổ kỳ tháng ${ky.thang}/${ky.nam}`);
      loadDetail(selected.khoanThu.id);
      if (kyDetail?.kyThu?.id === ky.id) loadKy(ky.id);
    } catch (e) {
      if (selection.current === source) setErr(e.message);
    }
  });

  function xemDot(id) {
    setErr('');
    xacNhan.dong();
    setDotDetail(null);
    setDotDangXem(id == null ? null : { id });
  }

  useEffect(() => {
    if (!dotDangXem) return;
    const ctrl = new AbortController();
    apiFetch(`/api/dong-gop/dot/${dotDangXem.id}`, { signal: ctrl.signal })
      .then(data => { if (!ctrl.signal.aborted) setDotDetail(data); })
      .catch(e => { if (!ctrl.signal.aborted) setErr(e.message); });
    return () => ctrl.abort();
  }, [dotDangXem, liveTick]);

  const huyDongGop = (dgId, dotId) => motLan(async () => {
    const lyDo = window.prompt('Nhập lý do hủy phiếu đóng góp:');
    if (!lyDo || !lyDo.trim()) return;
    setErr('');
    setMsg('');
    try {
      await apiFetch(`/api/dong-gop/${dgId}/huy`, { method: 'POST', body: JSON.stringify({ lyDo }) });
      xacNhan.dongNeuLa('dong-gop', dgId);
      setMsg(`Đã hủy phiếu đóng góp DG-${String(dgId).padStart(6, '0')}`);
      setDotDangXem(current => current?.id === dotId ? { id: dotId } : current);
    } catch (e) {
      setErr(e.message);
    }
  });

  const xuatDotExcel = async (dotId) => {
    setErr('');
    try {
      await apiDownload(`/api/dong-gop/dot/${dotId}/xuat`, `dong-gop-dot-${dotId}.xlsx`);
    } catch (e) {
      setErr(e.message);
    }
  };

  const moDot = async (e) => {
    e.preventDefault();
    if (savingDot) return;
    setSavingDot(true);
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
    } finally {
      setSavingDot(false);
    }
  };

  const suaDuocKy = coQuyenPhaiThu && kyDetail && !kyDetail.kyThu.daChot;

  return (
    <div>
      <div className="page-header">
        <h1>Khoản thu &amp; Kỳ thu (US-008, US-009)</h1>
      </div>

      {msg && <div className="alert success">{msg}</div>}
      {err && <div className="alert error">{err}</div>}
      {xacNhan.khung}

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
              <button type="submit" disabled={dangGui}>Tạo khoản thu</button>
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
                <td>{k.tenKhoanThu}{k.ngungApDung && <> <span className="badge off">Đã ngừng</span></>}</td>
                <td><span className="badge">{k.tenLoai}</span></td>
                <td>{k.tenCachTinh || '—'}</td>
                <td>{k.donGia ? formatTien(k.donGia) : '—'}</td>
                <td>
                  {(k.loai === 'BAT_BUOC' ? coQuyenXemKy : coQuyenXemDot) && (
                    <button className="secondary sm" onClick={() => loadDetail(k.id)}>
                      Xem kỳ / đợt
                    </button>
                  )}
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

          <DonGiaKhoanThu key={selected.khoanThu.id} chiTiet={selected} coQuyenSua={coQuyenSua} coQuyenDoiGia={coQuyenDoiGia}
                          onXong={(thongBao) => { setErr(''); setMsg(thongBao); loadList(); loadDetail(selected.khoanThu.id); }} />

          {selected.khoanThu.loai === 'BAT_BUOC' ? (
            <>
              {coQuyenLapKy && !selected.khoanThu.ngungApDung && (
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
                    {coQuyenXemPhaiThu && <button type="button" className="secondary" onClick={soatKy}>Xem trước</button>}
                    <button type="submit" disabled={dangGui}>Lập kỳ thu (US-009)</button>
                  </div>
                  {xemTruoc && (
                    <div className="alert" style={{ background: '#f1f5f9', marginTop: 12 }}>
                      <strong>Dự kiến tháng {xemTruoc.thang}/{xemTruoc.nam}:</strong> đơn giá {formatTien(xemTruoc.donGia)},{' '}
                      {xemTruoc.soHoLapDuoc} hộ, tổng {formatTien(xemTruoc.tongDuKien)}.
                      {xemTruoc.kyTruoc && (
                        <> Tháng trước: đơn giá {formatTien(xemTruoc.kyTruoc.donGia)}, tổng {formatTien(xemTruoc.kyTruoc.phaiThu)}.</>
                      )}
                      {xemTruoc.soHoThieuDienTich > 0 && (
                        <div>
                          {xemTruoc.soHoThieuDienTich} hộ chưa lập được vì căn hộ thiếu diện tích: {xemTruoc.canThieuDienTich.join(', ')}
                          {xemTruoc.soHoThieuDienTich > xemTruoc.canThieuDienTich.length && '…'}
                        </div>
                      )}
                      {xemTruoc.daLap && <div>Kỳ này đã lập rồi. Lập nữa chỉ bổ sung hộ còn thiếu, hộ đã lập giữ nguyên.</div>}
                    </div>
                  )}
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
                      <td>
                        <strong>Tháng {ky.thang}/{ky.nam}</strong>
                        {ky.daChot && <span className="badge off" style={{ marginLeft: 6 }}>Đã chốt sổ</span>}
                      </td>
                      <td>{formatTien(ky.donGia)}</td>
                      <td>{ky.hanNop || '—'}</td>
                      <td>{ky.nguoiLap}</td>
                      <td style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        {coQuyenXemPhaiThu && <button className="secondary sm" onClick={() => loadKy(ky.id)}>Bảng phải thu</button>}
                        {ky.daChot && coQuyenMoChot && <button className="secondary sm" disabled={dangGui} onClick={() => moChotKy(ky)}>Mở chốt</button>}
                        {!ky.daChot && (
                          <>
                            {coQuyenLapLai && <button className="sm" disabled={dangGui} onClick={() => lapLai(ky.id)}>Lập lại</button>}
                            {coQuyenChotKy && <button className="secondary sm" disabled={dangGui} onClick={() => chotKy(ky.id)}>Chốt sổ</button>}
                            {coQuyenHuyKy && <button className="danger sm" disabled={dangGui} onClick={() => huyKy(ky)}>Hủy kỳ</button>}
                          </>
                        )}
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
              {coQuyenMoDot && !selected.khoanThu.ngungApDung && (
                <form onSubmit={moDot} style={{ marginBottom: 16 }}>
                  <div className="grid-2">
                    <div className="field">
                      <label>Tên đợt đóng góp *</label>
                      <input value={dotForm.tenDot} disabled={savingDot} onChange={(e) => setDotForm({ ...dotForm, tenDot: e.target.value })} placeholder="VD: Quỹ khuyến học 2026" />
                      {fieldErr.tenDot && <span className="err">{fieldErr.tenDot}</span>}
                    </div>
                    <div className="field">
                      <label>Từ ngày *</label>
                      <input type="date" value={dotForm.ngayBatDau} disabled={savingDot} onChange={(e) => setDotForm({ ...dotForm, ngayBatDau: e.target.value })} />
                      {fieldErr.ngayBatDau && <span className="err">{fieldErr.ngayBatDau}</span>}
                    </div>
                    <div className="field">
                      <label>Đến ngày *</label>
                      <input type="date" value={dotForm.ngayKetThuc} disabled={savingDot} onChange={(e) => setDotForm({ ...dotForm, ngayKetThuc: e.target.value })} />
                      {fieldErr.ngayKetThuc && <span className="err">{fieldErr.ngayKetThuc}</span>}
                    </div>
                  </div>
                  <div className="actions">
                    <button type="submit" disabled={savingDot}>Mở đợt đóng góp</button>
                  </div>
                </form>
              )}
              <table>
                <thead>
                  <tr>
                    <th>Tên đợt</th>
                    <th>Thời gian nhận</th>
                    <th>Người mở</th>
                    <th>Thao tác</th>
                  </tr>
                </thead>
                <tbody>
                  {selected.dsDot.map((d) => (
                    <tr key={d.id}>
                      <td><strong>{d.tenDot}</strong></td>
                      <td>{d.ngayBatDau} → {d.ngayKetThuc}</td>
                      <td>{d.nguoiMo}</td>
                      <td style={{ display: 'flex', gap: 6 }}>
                        {coQuyenXemDongGop && <button className="secondary sm" onClick={() => xemDot(d.id)}>Danh sách đóng góp</button>}
                        {coQuyenXuat && <button className="secondary sm" onClick={() => xuatDotExcel(d.id)}>Xuất Excel</button>}
                      </td>
                    </tr>
                  ))}
                  {selected.dsDot.length === 0 && (
                    <tr><td colSpan={4} style={{ color: '#64748b' }}>Chưa có đợt đóng góp nào.</td></tr>
                  )}
                </tbody>
              </table>

              {dotDetail && (
                <div style={{ marginTop: 16, paddingTop: 12, borderTop: '1px solid #e2e8f0' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
                    <h3 style={{ fontSize: 15 }}>Đợt: {dotDetail.dot.tenDot} — Tổng hợp lệ: {formatTien(dotDetail.tong)}</h3>
                    <button type="button" className="secondary sm" onClick={() => xemDot(null)}>Đóng</button>
                  </div>
                  <table>
                    <thead>
                      <tr><th>Thời điểm</th><th>Hộ</th><th>Số tiền</th><th>Hình thức</th><th>Trạng thái</th><th>Thao tác</th></tr>
                    </thead>
                    <tbody>
                      {dotDetail.ds.map((dg) => {
                        const daHuy = dg.trangThai === 'DA_HUY';
                        const nutSuaHuy = thuocTinhNutSuaHuy(dg);
                        return (
                          <tr key={dg.id} style={daHuy ? { opacity: 0.65 } : undefined}>
                            <td>{hienThoiDiem(dg.thoiDiem)}</td>
                            <td><strong>{dg.maHo}</strong> ({dg.maCanHo})</td>
                            <td style={daHuy ? { textDecoration: 'line-through' } : undefined}>{formatTien(dg.soTien)}</td>
                            <td>{dg.tenHinhThuc}</td>
                            <td>{daHuy ? <span className="badge off" title={dg.lyDoHuy}>Đã hủy</span> : <span className="badge ok">Hợp lệ</span>}</td>
                            <td style={{ display: 'flex', gap: 6 }}>
                              <button type="button" className="secondary sm" onClick={() => xacNhan.mo('dong-gop', dg.id)}>Giấy xác nhận</button>
                              {coQuyenDongGop && !daHuy && (
                                <button type="button" className="secondary sm" {...nutSuaHuy} onClick={() => huyDongGop(dg.id, dotDetail.dot.id)}>
                                  Hủy
                                </button>
                              )}
                            </td>
                          </tr>
                        );
                      })}
                      {dotDetail.ds.length === 0 && (
                        <tr><td colSpan={6} style={{ color: '#64748b' }}>Chưa có hộ nào đóng góp trong đợt này.</td></tr>
                      )}
                    </tbody>
                  </table>
                </div>
              )}
            </>
          )}
        </div>
      )}

      {kyDetail && (
        <div className="card">
          <h2>
            Bảng phải thu — {kyDetail.kyThu.tenKhoanThu} (Tháng {kyDetail.kyThu.thang}/{kyDetail.kyThu.nam})
          </h2>
          {suaDuocKy && dieuChinh && (
            <form onSubmit={luuDieuChinh} style={{ marginBottom: 16 }}>
              <h3 style={{ fontSize: 15 }}>Điều chỉnh số phải thu của hộ {dieuChinh.maHo}</h3>
              <div className="grid-2">
                <div className="field">
                  <label htmlFor="dc-so">Số phải thu mới (đồng) *</label>
                  <input id="dc-so" value={dieuChinh.soPhaiThuMoi} placeholder="0 nếu miễn toàn bộ"
                         onChange={(e) => setDieuChinh({ ...dieuChinh, soPhaiThuMoi: e.target.value })} />
                  {fieldErr.soPhaiThuMoi && <span className="err">{fieldErr.soPhaiThuMoi}</span>}
                </div>
                <div className="field">
                  <label htmlFor="dc-ly-do">Lý do *</label>
                  <input id="dc-ly-do" value={dieuChinh.lyDo} placeholder="VD: Miễn giảm theo quyết định của BQT"
                         onChange={(e) => setDieuChinh({ ...dieuChinh, lyDo: e.target.value })} />
                  {fieldErr.lyDo && <span className="err">{fieldErr.lyDo}</span>}
                </div>
              </div>
              <div className="actions">
                <button type="submit" disabled={dangGui}>Lưu điều chỉnh</button>
                <button type="button" className="secondary" onClick={() => setDieuChinh(null)}>Bỏ qua</button>
              </div>
            </form>
          )}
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
                {suaDuocKy && <th>Thao tác</th>}
              </tr>
            </thead>
            <tbody>
              {kyDetail.dsPhaiThu.map((p) => (
                <tr key={p.id}>
                  <td><strong>{p.maHo}</strong> ({p.nguoiDaiDien})</td>
                  <td>{p.maCanHo}</td>
                  <td>{p.dienTich ?? '—'}</td>
                  <td>
                    {formatTien(p.soPhaiThu)}
                    {p.soTinhBanDau != null && (
                      <div style={{ color: '#64748b', fontSize: 12 }}>Ban đầu {formatTien(p.soTinhBanDau)}. {p.lyDoDieuChinh}</div>
                    )}
                  </td>
                  <td>{formatTien(p.soDaThu)}</td>
                  <td><strong>{formatTien(p.soConThieu)}</strong></td>
                  <td>
                    <span className={`badge ${p.trangThai === 'DA_LAP' ? 'ok' : 'off'}`}>
                      {p.trangThai === 'DA_LAP' ? 'Đã lập' : (p.lyDoChuaLap || 'Chưa lập được')}
                    </span>
                  </td>
                  {suaDuocKy && (
                    <td>
                      {p.trangThai === 'DA_LAP' && (
                        <button type="button" className="secondary sm"
                                onClick={() => { setFieldErr({}); setDieuChinh({ id: p.id, maHo: p.maHo, soPhaiThuMoi: String(p.soPhaiThu), lyDo: '', phienBan: p.phienBan }); }}>
                          Điều chỉnh
                        </button>
                      )}
                    </td>
                  )}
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
