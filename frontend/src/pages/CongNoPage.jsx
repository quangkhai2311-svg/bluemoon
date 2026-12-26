import React, { useCallback, useEffect, useLayoutEffect, useRef, useState } from 'react';
import { ChuyenTrang, useTrangBaoCao } from '../PhanTrang.jsx';
import { DauTrang, HienRa } from '../giaoDien.jsx';
import { hienNgay } from '../ngayGio.js';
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
  // Phải xong trước khi bảng mới hiện ra: chạy sau một nhịp (useEffect) thì hủy nhầm phiếu người dùng vừa bấm mở ở bảng mới.
  useLayoutEffect(() => {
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
      <DauTrang ten="Công nợ" />

      {err && <div className="alert error">{err}</div>}

      {thongBao && (
        <HienRa key={thongBao.hoId}>
        <div className="khung-nhap khung-in">
          <div className="dau-khoi">
            <h2>Phiếu thông báo phí kỳ {thongBao.thang}/{thongBao.nam}</h2>
            <div className="actions khong-in" style={{ margin: 0 }}>
              <button type="button" className="sm" onClick={() => window.print()}>In thông báo phí</button>
              <button type="button" className="secondary sm" onClick={dongThongBao}>Đóng</button>
            </div>
          </div>
          <dl className="thong-tin">
            <div><dt>Hộ</dt><dd>{thongBao.maHo}</dd></div>
            <div><dt>Căn hộ</dt><dd>{thongBao.maCanHo}{thongBao.dienTichCanHo ? `, ${thongBao.dienTichCanHo} m²` : ''}</dd></div>
            <div><dt>Chủ hộ</dt><dd>{thongBao.chuHo}</dd></div>
            {thongBao.soDienThoai && <div><dt>Điện thoại</dt><dd>{thongBao.soDienThoai}</dd></div>}
          </dl>
          <table>
            <thead>
              <tr>
                <th>Khoản phí</th>
                <th>Cách tính</th>
                <th>Hạn nộp</th>
                <th className="so">Phải thu</th>
                <th className="so">Đã nộp</th>
                <th className="so">Còn thiếu</th>
              </tr>
            </thead>
            <tbody>
              {thongBao.khoanBatBuoc.map((k) => (
                <tr key={k.khoanPhaiThuId}>
                  <td>{k.tenKhoanThu} ({k.maKhoanThu})</td>
                  <td>
                    {k.cachTinh === 'THEO_DIEN_TICH' && k.dienTich
                      ? `${k.dienTich} m² × ${formatTien(k.donGia)}`
                      : `${k.tenCachTinh}: ${formatTien(k.donGia)}`}
                    {k.soTinhBanDau != null && <div>Điều chỉnh từ {formatTien(k.soTinhBanDau)}: {k.lyDoDieuChinh}</div>}
                  </td>
                  <td>
                    {hienNgay(k.hanNop)}{k.quaHan && <span className="badge off">, quá hạn</span>}
                  </td>
                  <td className="so">{k.soPhaiThu != null ? formatTien(k.soPhaiThu) : 'Chưa lập được'}</td>
                  <td className="so">{formatTien(k.soDaThu)}</td>
                  <td className="so"><strong>{k.soConThieu != null ? formatTien(k.soConThieu) : '—'}</strong></td>
                </tr>
              ))}
              {thongBao.khoanBatBuoc.length === 0 && (
                <tr><td colSpan={6} className="trong">Chưa có khoản bắt buộc nào trong kỳ này.</td></tr>
              )}
            </tbody>
          </table>
          <p>
            Tổng còn phải nộp trong kỳ: <strong>{formatTien(thongBao.tongConThieu)}</strong>
            <br /><span className="phu">Bằng chữ: {thongBao.tongConThieuBangChu}</span>
          </p>
          {thongBao.noKyTruoc?.length > 0 && (
            <div>
              Còn nợ các kỳ trước:
              <ul style={{ margin: '6px 0 6px 18px' }}>
                {thongBao.noKyTruoc.map((n) => (
                  <li key={n.khoanPhaiThuId}>
                    Tháng {n.thang}/{n.nam}, {n.tenKhoanThu} ({n.maKhoanThu}): {formatTien(n.soConThieu)}
                  </li>
                ))}
              </ul>
              Tổng cần nộp cả nợ cũ: <strong>{formatTien(thongBao.tongCanNop)}</strong>
              <br /><span className="phu">Bằng chữ: {thongBao.tongCanNopBangChu}</span>
            </div>
          )}
          {thongBao.dotTuNguyen.length > 0 && (
            <div style={{ marginTop: 14 }}>
              Đóng góp tự nguyện đang mở, không tính nợ:
              <ul style={{ margin: '6px 0 0 18px' }}>
                {thongBao.dotTuNguyen.map((d) => (
                  <li key={d.dotId}>{d.tenKhoanThu}, {d.tenDot}: {hienNgay(d.ngayBatDau)} đến {hienNgay(d.ngayKetThuc)}</li>
                ))}
              </ul>
            </div>
          )}
        </div>
        </HienRa>
      )}

      <div className="khung-nhap">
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
              <label>Khoản thu</label>
              <select value={khoanThuId} onChange={(e) => setKhoanThuId(e.target.value)}>
                <option value="">Tất cả khoản bắt buộc</option>
                {khoanThus.map((k) => <option key={k.id} value={k.id}>{k.maKhoanThu} — {k.tenKhoanThu}</option>)}
              </select>
            </div>
          </div>
          <div className="actions">
            <button type="submit">Lọc hộ còn thiếu</button>
            <label className="o-tick">
              <input type="checkbox" checked={chiQuaHan} onChange={(e) => setChiQuaHan(e.target.checked)} />
              Chỉ hộ quá hạn
            </label>
          </div>
        </form>
      </div>

      {data && (
        <div className="card">
          <div className="dau-khoi">
            <h2>Kỳ {data.thang}/{data.nam}</h2>
            {coQuyenXuat && <button type="button" className="secondary sm" disabled={!path} onClick={xuatExcel}>Xuất Excel</button>}
          </div>
          {data.coKy && (
            <dl className="thong-tin">
              <div><dt>Hộ còn thiếu</dt><dd>{data.soHo}</dd></div>
              <div><dt>Tổng còn thiếu</dt><dd>{formatTien(data.tongConThieu)}</dd></div>
              {data.soHoQuaHan > 0 && <div><dt>Quá hạn</dt><dd className="loi-chu">{data.soHoQuaHan} hộ, {formatTien(data.tongQuaHan)}</dd></div>}
              {data.soChuaLapDuoc > 0 && <div><dt>Chưa lập được</dt><dd className="loi-chu">{data.soChuaLapDuoc} hộ</dd></div>}
            </dl>
          )}

          {!data.coKy ? (
            <p className="phu">Chưa lập kỳ thu nào cho tháng {data.thang}/{data.nam}.</p>
          ) : data.ds.length === 0 && page === 0 ? (
            data.soChuaLapDuoc > 0 ? (
              <p>
                Chưa có hộ đã lập nào còn thiếu, nhưng còn <strong>{data.soChuaLapDuoc}</strong> hộ chưa lập được khoản thu trong kỳ tháng {data.thang}/{data.nam}.
              </p>
            ) : (
              <p>Không có hộ nào còn thiếu trong kỳ tháng {data.thang}/{data.nam}.</p>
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
                    <th className="so">Phải thu</th>
                    <th className="so">Đã thu</th>
                    <th className="so">Còn thiếu</th>
                    {coQuyenThongBao && <th aria-label="Thao tác" />}
                  </tr>
                </thead>
                <tbody>
                  {data.ds.map((p) => {
                    const quaHan = p.hanNop && p.hanNop < data.homNay;
                    return (
                      <tr key={p.id}>
                        <td><strong>{p.maHo}</strong> {p.nguoiDaiDien}</td>
                        <td>{p.maCanHo}</td>
                        <td>{p.soDienThoai || '—'}</td>
                        <td>{p.tenKhoanThu}</td>
                        <td>
                          {hienNgay(p.hanNop)}{quaHan && <span className="badge off">, quá hạn</span>}
                        </td>
                        <td className="so">{formatTien(p.soPhaiThu)}</td>
                        <td className="so">{formatTien(p.soDaThu)}</td>
                        <td className="so"><strong>{formatTien(p.soConThieu)}</strong></td>
                        {coQuyenThongBao && (
                          <td className="viec">
                            <button type="button" onClick={() => moThongBaoPhi(p.hoId)}>
                              Thông báo phí
                            </button>
                          </td>
                        )}
                      </tr>
                    );
                  })}
                </tbody>
              </table>
              <ChuyenTrang trang={page} con={hasNext} onDoi={(t) => { dongThongBao(); changePage(t); }} />
            </>
          )}
        </div>
      )}
    </div>
  );
}
