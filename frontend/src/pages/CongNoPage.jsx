import React, { useCallback, useEffect, useRef, useState } from 'react';
import { useTrangBaoCao } from '../PhanTrang.jsx';
import { apiDownload, apiFetch, formatTien } from '../api.js';

function pathFor(thang, nam, khoanThuId, chiQuaHan) {
  const params = new URLSearchParams({ thang, nam });
  if (khoanThuId) params.set('khoanThuId', khoanThuId);
  if (chiQuaHan) params.set('chiQuaHan', 'true');
  return `/api/cong-no?${params}`;
}

export default function CongNoPage({ coQuyenXuat, coQuyenThongBao = true, liveTick, khoanThuTick }) {
  const now = new Date();
  const [thang, setThang] = useState(now.getMonth() + 1);
  const [nam, setNam] = useState(now.getFullYear());
  const [khoanThuId, setKhoanThuId] = useState('');
  const [chiQuaHan, setChiQuaHan] = useState(false);
  const [khoanThus, setKhoanThus] = useState([]);
  const [thongBao, setThongBao] = useState(null);
  const [err, setErr] = useState('');
  const yeuCauPhieu = useRef(null);
  const { data, path, page, hasNext, load, changePage } =
    useTrangBaoCao(pathFor(thang, nam, khoanThuId, chiQuaHan), liveTick, 'ds', setErr);

  useEffect(() => {
    const ctrl = new AbortController();
    apiFetch('/api/khoan-thu', { signal: ctrl.signal })
      .then(ds => { if (!ctrl.signal.aborted) setKhoanThus(ds.filter(k => k.loai === 'BAT_BUOC')); })
      .catch(e => { if (!ctrl.signal.aborted) setErr(e.message); });
    return () => ctrl.abort();
  }, [khoanThuTick]);

  const dongThongBao = useCallback(() => {
    yeuCauPhieu.current?.abort();
    setThongBao(null);
  }, []);

  // Có thể tự lùi trang sau khi hộ cuối đã nộp đủ. Không giữ phiếu của bảng cũ.
  useEffect(() => {
    dongThongBao();
    return () => yeuCauPhieu.current?.abort();
  }, [data, dongThongBao]);

  const moThongBaoPhi = async (hoId) => {
    dongThongBao();
    const ctrl = new AbortController();
    yeuCauPhieu.current = ctrl;
    setErr('');
    try {
      const tb = await apiFetch(`/api/thong-bao-phi/ho/${hoId}?thang=${data.thang}&nam=${data.nam}`,
        { signal: ctrl.signal });
      if (ctrl.signal.aborted) return;
      if (tb?.hoId !== hoId || tb.thang !== data.thang || tb.nam !== data.nam)
        throw new Error('Thông báo phí không khớp với hộ và kỳ đang xem.');
      setThongBao(tb);
    } catch (e) {
      if (!ctrl.signal.aborted) setErr(e.message);
    }
  };

  const xuatExcel = async () => {
    setErr('');
    try {
      // Xuất đúng bảng đang hiện, kể cả khi người dùng đang chọn dở hoặc vừa lọc mà chưa có kết quả.
      const loc = new URLSearchParams(path.split('?')[1]);
      await apiDownload(`/api/cong-no/xuat?${loc}`, `cong-no-${loc.get('nam')}-${loc.get('thang')}.xlsx`);
    } catch (e) {
      setErr(e.message);
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1>Hộ còn thiếu theo kỳ (US-014)</h1>
        {coQuyenXuat && <button type="button" disabled={!path} onClick={xuatExcel}>Xuất Excel (.xlsx)</button>}
      </div>

      {err && <div className="alert error">{err}</div>}

      {thongBao && (
        <div className="card khung-in" style={{ border: '2px solid #0284c7' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
            <h2>Phiếu thông báo phí kỳ {thongBao.thang}/{thongBao.nam} — Hộ {thongBao.maHo} ({thongBao.maCanHo})</h2>
            <div className="khong-in" style={{ display: 'flex', gap: 8 }}>
              <button type="button" className="sm" onClick={() => window.print()}>In thông báo phí</button>
              <button type="button" className="secondary sm" onClick={dongThongBao}>Đóng</button>
            </div>
          </div>
          <p>
            <strong>Chủ hộ:</strong> {thongBao.chuHo}
            {thongBao.soDienThoai ? ` — SĐT: ${thongBao.soDienThoai}` : ''}
            {thongBao.dienTichCanHo ? ` | Diện tích căn hộ: ${thongBao.dienTichCanHo} m²` : ''}
          </p>
          <table>
            <thead>
              <tr>
                <th>Khoản phí bắt buộc</th>
                <th>Cách tính</th>
                <th>Hạn nộp</th>
                <th>Phải thu</th>
                <th>Đã nộp</th>
                <th>Còn thiếu</th>
              </tr>
            </thead>
            <tbody>
              {thongBao.khoanBatBuoc.map((k) => (
                <tr key={k.khoanPhaiThuId}>
                  <td><strong>{k.tenKhoanThu}</strong> ({k.maKhoanThu})</td>
                  <td>
                    {k.cachTinh === 'THEO_DIEN_TICH' && k.dienTich
                      ? `${k.dienTich} m² × ${formatTien(k.donGia)}`
                      : `${k.tenCachTinh}: ${formatTien(k.donGia)}`}
                    {k.soTinhBanDau != null && <div>Điều chỉnh từ {formatTien(k.soTinhBanDau)}: {k.lyDoDieuChinh}</div>}
                  </td>
                  <td>
                    {k.hanNop || '—'}
                    {k.quaHan && <span className="badge off" style={{ marginLeft: 6 }}>Quá hạn</span>}
                  </td>
                  <td>{k.soPhaiThu != null ? formatTien(k.soPhaiThu) : 'Chưa lập được'}</td>
                  <td>{formatTien(k.soDaThu)}</td>
                  <td><strong>{k.soConThieu != null ? formatTien(k.soConThieu) : '—'}</strong></td>
                </tr>
              ))}
              {thongBao.khoanBatBuoc.length === 0 && (
                <tr><td colSpan={6} style={{ color: '#64748b' }}>Chưa có khoản bắt buộc nào trong kỳ này.</td></tr>
              )}
            </tbody>
          </table>
          <p style={{ marginTop: 12 }}>
            <strong>Tổng còn phải nộp trong kỳ:</strong> <strong style={{ color: '#b91c1c' }}>{formatTien(thongBao.tongConThieu)}</strong>
            {' '}<em>({thongBao.tongConThieuBangChu})</em>
          </p>
          {thongBao.noKyTruoc?.length > 0 && (
            <div>
              <strong>Còn nợ các kỳ trước:</strong>
              <ul style={{ margin: '6px 0 6px 18px' }}>
                {thongBao.noKyTruoc.map((n) => (
                  <li key={n.khoanPhaiThuId}>
                    Tháng {n.thang}/{n.nam}, {n.tenKhoanThu} ({n.maKhoanThu}): {formatTien(n.soConThieu)}
                  </li>
                ))}
              </ul>
              <strong>Tổng cần nộp cả nợ cũ:</strong> <strong style={{ color: '#b91c1c' }}>{formatTien(thongBao.tongCanNop)}</strong>
              {' '}<em>({thongBao.tongCanNopBangChu})</em>
            </div>
          )}
          {thongBao.dotTuNguyen.length > 0 && (
            <div style={{ marginTop: 10, paddingTop: 10, borderTop: '1px dashed #cbd5e1' }}>
              <strong>Các đợt đóng góp tự nguyện đang mở (không tính nợ):</strong>
              <ul style={{ margin: '6px 0 0 18px' }}>
                {thongBao.dotTuNguyen.map((d) => (
                  <li key={d.dotId}>{d.tenKhoanThu} — {d.tenDot} ({d.ngayBatDau} đến {d.ngayKetThuc})</li>
                ))}
              </ul>
            </div>
          )}
        </div>
      )}

      <div className="card">
        <form onSubmit={(e) => { e.preventDefault(); dongThongBao(); load(pathFor(thang, nam, khoanThuId, chiQuaHan)); }}>
          <div className="grid-2">
            <div className="field">
              <label>Tháng</label>
              <input type="number" min="1" max="12" required value={thang} onChange={(e) => setThang(e.target.value)} />
            </div>
            <div className="field">
              <label>Năm</label>
              <input type="number" min="2000" max="2100" required value={nam} onChange={(e) => setNam(e.target.value)} />
            </div>
            <div className="field">
              <label>Khoản thu bắt buộc</label>
              <select value={khoanThuId} onChange={(e) => setKhoanThuId(e.target.value)}>
                <option value="">Tất cả khoản bắt buộc</option>
                {khoanThus.map((k) => <option key={k.id} value={k.id}>{k.maKhoanThu} — {k.tenKhoanThu}</option>)}
              </select>
            </div>
            <div className="field" style={{ justifyContent: 'flex-end' }}>
              <label style={{ display: 'flex', alignItems: 'center', gap: 8, cursor: 'pointer' }}>
                <input type="checkbox" checked={chiQuaHan} onChange={(e) => setChiQuaHan(e.target.checked)} style={{ width: 'auto' }} />
                Chỉ xem hộ đã quá hạn nộp
              </label>
            </div>
          </div>
          <div className="actions">
            <button type="submit">Lọc hộ còn thiếu</button>
          </div>
        </form>
      </div>

      {data && (
        <div className="card">
          <div style={{ display: 'flex', gap: 16, marginBottom: 12, flexWrap: 'wrap' }}>
            <span className="badge">Kỳ {data.thang}/{data.nam}</span>
            <span className="badge off">{data.soHo} hộ còn thiếu</span>
            {data.soHoQuaHan > 0 && (
              <span className="badge off" style={{ background: '#fee2e2', color: '#991b1b' }}>
                {data.soHoQuaHan} hộ quá hạn ({formatTien(data.tongQuaHan)})
              </span>
            )}
            {data.soChuaLapDuoc > 0 && (
              <span className="badge off">{data.soChuaLapDuoc} hộ chưa lập được</span>
            )}
            <span className="badge">Tổng còn thiếu: <strong>{formatTien(data.tongConThieu)}</strong></span>
          </div>

          {!data.coKy ? (
            <p style={{ color: '#64748b' }}>Chưa lập kỳ thu nào cho tháng {data.thang}/{data.nam}.</p>
          ) : data.ds.length === 0 && page === 0 ? (
            data.soChuaLapDuoc > 0 ? (
              <p style={{ color: '#b45309' }}>
                Chưa có hộ đã lập nào còn thiếu, nhưng còn <strong>{data.soChuaLapDuoc}</strong> hộ chưa lập được khoản thu trong kỳ tháng {data.thang}/{data.nam}.
              </p>
            ) : (
              <p style={{ color: '#16a34a' }}>Không có hộ nào còn thiếu trong kỳ tháng {data.thang}/{data.nam}.</p>
            )
          ) : (
            <>
              <table>
                <thead>
                  <tr>
                    <th>Hộ</th>
                    <th>Căn hộ</th>
                    <th>Điện thoại</th>
                    <th>Khoản thu</th>
                    <th>Hạn nộp</th>
                    <th>Phải thu</th>
                    <th>Đã thu</th>
                    <th>Còn thiếu</th>
                    {coQuyenThongBao && <th>Thông báo</th>}
                  </tr>
                </thead>
                <tbody>
                  {data.ds.map((p) => {
                    const quaHan = p.hanNop && p.hanNop < data.homNay;
                    return (
                      <tr key={p.id}>
                        <td><strong>{p.maHo}</strong> ({p.nguoiDaiDien})</td>
                        <td>{p.maCanHo}</td>
                        <td>{p.soDienThoai || '—'}</td>
                        <td>{p.tenKhoanThu}</td>
                        <td>
                          {p.hanNop || '—'}
                          {quaHan && <span className="badge off" style={{ marginLeft: 6 }}>Quá hạn</span>}
                        </td>
                        <td>{formatTien(p.soPhaiThu)}</td>
                        <td>{formatTien(p.soDaThu)}</td>
                        <td><strong>{formatTien(p.soConThieu)}</strong></td>
                        {coQuyenThongBao && (
                          <td>
                            <button type="button" className="secondary sm" onClick={() => moThongBaoPhi(p.hoId)}>
                              Thông báo phí
                            </button>
                          </td>
                        )}
                      </tr>
                    );
                  })}
                </tbody>
              </table>
              {(page > 0 || hasNext) && (
                <div className="actions" style={{ marginTop: 12 }}>
                  <button type="button" className="secondary sm" disabled={page === 0}
                          onClick={() => { dongThongBao(); changePage(page - 1); }}>
                    Trang trước
                  </button>
                  <span style={{ alignSelf: 'center', color: '#64748b' }}>Trang {page + 1}</span>
                  <button type="button" className="secondary sm" disabled={!hasNext}
                          onClick={() => { dongThongBao(); changePage(page + 1); }}>
                    Trang sau
                  </button>
                </div>
              )}
            </>
          )}
        </div>
      )}
    </div>
  );
}
