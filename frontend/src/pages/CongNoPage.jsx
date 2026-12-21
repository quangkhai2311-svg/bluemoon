import React, { useEffect, useState } from 'react';
import { useTrangBaoCao } from '../PhanTrang.jsx';
import { apiFetch, formatTien } from '../api.js';

function pathFor(thang, nam, khoanThuId) {
  const params = new URLSearchParams({ thang, nam });
  if (khoanThuId) params.set('khoanThuId', khoanThuId);
  return `/api/cong-no?${params}`;
}

export default function CongNoPage({ liveTick, khoanThuTick }) {
  const now = new Date();
  const [thang, setThang] = useState(now.getMonth() + 1);
  const [nam, setNam] = useState(now.getFullYear());
  const [khoanThuId, setKhoanThuId] = useState('');
  const [khoanThus, setKhoanThus] = useState([]);
  const [err, setErr] = useState('');
  const { data, page, hasNext, load, changePage } =
    useTrangBaoCao(pathFor(thang, nam, khoanThuId), liveTick, 'ds', setErr);

  useEffect(() => {
    const ctrl = new AbortController();
    apiFetch('/api/khoan-thu', { signal: ctrl.signal })
      .then(ds => { if (!ctrl.signal.aborted) setKhoanThus(ds.filter(k => k.loai === 'BAT_BUOC')); })
      .catch(e => { if (!ctrl.signal.aborted) setErr(e.message); });
    return () => ctrl.abort();
  }, [khoanThuTick]);

  return (
    <div>
      <div className="page-header">
        <h1>Hộ còn thiếu theo kỳ (US-014)</h1>
      </div>

      {err && <div className="alert error">{err}</div>}

      <div className="card">
        <form onSubmit={(e) => { e.preventDefault(); load(pathFor(thang, nam, khoanThuId)); }}>
          <div className="grid-2">
            <div className="field">
              <label>Tháng</label>
              <input type="number" min="1" max="12" value={thang} onChange={(e) => setThang(Number(e.target.value))} />
            </div>
            <div className="field">
              <label>Năm</label>
              <input type="number" min="2000" max="2100" value={nam} onChange={(e) => setNam(Number(e.target.value))} />
            </div>
            <div className="field">
              <label>Khoản thu bắt buộc</label>
              <select value={khoanThuId} onChange={(e) => setKhoanThuId(e.target.value)}>
                <option value="">Tất cả khoản bắt buộc</option>
                {khoanThus.map((k) => <option key={k.id} value={k.id}>{k.maKhoanThu} — {k.tenKhoanThu}</option>)}
              </select>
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
                    <th>Khoản thu</th>
                    <th>Phải thu</th>
                    <th>Đã thu</th>
                    <th>Còn thiếu</th>
                  </tr>
                </thead>
                <tbody>
                  {data.ds.map((p) => (
                    <tr key={p.id}>
                      <td><strong>{p.maHo}</strong> ({p.nguoiDaiDien})</td>
                      <td>{p.maCanHo}</td>
                      <td>{p.tenKhoanThu}</td>
                      <td>{formatTien(p.soPhaiThu)}</td>
                      <td>{formatTien(p.soDaThu)}</td>
                      <td><strong>{formatTien(p.soConThieu)}</strong></td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {(page > 0 || hasNext) && (
                <div className="actions" style={{ marginTop: 12 }}>
                  <button type="button" className="secondary sm" disabled={page === 0}
                          onClick={() => changePage(page - 1)}>
                    Trang trước
                  </button>
                  <span style={{ alignSelf: 'center', color: '#64748b' }}>Trang {page + 1}</span>
                  <button type="button" className="secondary sm" disabled={!hasNext}
                          onClick={() => changePage(page + 1)}>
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
