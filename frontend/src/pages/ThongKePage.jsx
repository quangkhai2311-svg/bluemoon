import React, { useEffect, useRef, useState } from 'react';
import { apiDownload, apiFetch, formatTien } from '../api.js';
import TinhHinhThu from './TinhHinhThu.jsx';

function formatLocalDate(d) {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

export default function ThongKePage({ coQuyenXuat, coQuyenTinhHinh, liveTick }) {
  const now = new Date();
  const dauThang = formatLocalDate(new Date(now.getFullYear(), now.getMonth(), 1));
  const homNay = formatLocalDate(now);

  const [tu, setTu] = useState(dauThang);
  const [den, setDen] = useState(homNay);
  const [data, setData] = useState(null);
  const [err, setErr] = useState('');
  const [range, setRange] = useState({ tu, den });
  const query = new URLSearchParams(range).toString();
  const lastRange = useRef(null);

  useEffect(() => {
    const ctrl = new AbortController();
    if (lastRange.current !== range) {
      lastRange.current = range;
      setErr('');
    }
    apiFetch(`/api/thong-ke?${query}`, { signal: ctrl.signal })
      .then(kq => { if (!ctrl.signal.aborted) setData(kq); })
      .catch(e => { if (!ctrl.signal.aborted) setErr(e.message); });
    return () => ctrl.abort();
  }, [range, query, liveTick]);

  const xuat = async () => {
    if (!data) return;
    setErr('');
    try {
      const kyDangXem = new URLSearchParams({ tu: data.tu, den: data.den });
      await apiDownload(`/api/thong-ke/xuat?${kyDangXem}`, 'thong-ke-thuc-thu.xlsx');
    } catch (e) {
      setErr(e.message);
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1>Thống kê thực thu (US-015)</h1>
        {coQuyenXuat && <button disabled={!data} onClick={xuat}>Xuất Excel (.xlsx)</button>}
      </div>

      {err && <div className="alert error">{err}</div>}

      <div className="card">
        <form onSubmit={(e) => { e.preventDefault(); setRange({ tu, den }); }}>
          <div className="grid-2">
            <div className="field">
              <label>Từ ngày</label>
              <input type="date" value={tu} onChange={(e) => setTu(e.target.value)} />
            </div>
            <div className="field">
              <label>Đến ngày</label>
              <input type="date" value={den} onChange={(e) => setDen(e.target.value)} />
            </div>
          </div>
          <div className="actions">
            <button type="submit">Xem thống kê</button>
          </div>
        </form>
      </div>

      {data && (
        <>
          <p>Kết quả từ {data.tu} đến {data.den}</p>
          <div className="stats">
            <div className="stat-card">
              <div className="label">Phí bắt buộc</div>
              <div className="value">{formatTien(data.tongBatBuoc)}</div>
            </div>
            <div className="stat-card">
              <div className="label">Đóng góp tự nguyện</div>
              <div className="value">{formatTien(data.tongTuNguyen)}</div>
            </div>
            <div className="stat-card">
              <div className="label">Tổng thực thu ({data.soGiaoDich} GD)</div>
              <div className="value">{formatTien(data.tongCong)}</div>
            </div>
            <div className="stat-card">
              <div className="label">Tiền mặt ({data.soGiaoDichTienMat || 0} GD)</div>
              <div className="value">{formatTien(data.tongTienMat || 0)}</div>
            </div>
            <div className="stat-card">
              <div className="label">Chuyển khoản ({data.soGiaoDichChuyenKhoan || 0} GD)</div>
              <div className="value">{formatTien(data.tongChuyenKhoan || 0)}</div>
            </div>
          </div>

          {Number(data.tongCong) > 0 && (
            <div className="card">
              <h2>Biểu đồ cơ cấu thực thu</h2>
              {[...data.batBuoc, ...data.tuNguyen].map((d) => {
                const pct = Math.max(1, Math.round((Number(d.tong) / Number(data.tongCong)) * 100));
                const color = d.loai === 'BAT_BUOC' ? '#2563eb' : '#16a34a';
                return (
                  <div key={d.maKhoanThu} style={{ marginBottom: 10 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13, marginBottom: 4 }}>
                      <span><strong>{d.tenKhoanThu}</strong> ({d.soGiaoDich} GD)</span>
                      <span><strong>{formatTien(d.tong)}</strong> ({pct}%)</span>
                    </div>
                    <div style={{ background: '#e2e8f0', borderRadius: 6, height: 10, overflow: 'hidden' }}>
                      <div style={{ width: `${pct}%`, background: color, height: '100%' }} />
                    </div>
                  </div>
                );
              })}
            </div>
          )}

          <div className="card">
            <h2>Phí bắt buộc</h2>
            <table>
              <thead>
                <tr><th>Mã</th><th>Tên khoản thu</th><th>Số giao dịch</th><th>Thực thu</th></tr>
              </thead>
              <tbody>
                {data.batBuoc.map((d) => (
                  <tr key={d.maKhoanThu}>
                    <td><strong>{d.maKhoanThu}</strong></td>
                    <td>{d.tenKhoanThu}</td>
                    <td>{d.soGiaoDich}</td>
                    <td><strong>{formatTien(d.tong)}</strong></td>
                  </tr>
                ))}
                {data.batBuoc.length === 0 && (
                  <tr><td colSpan={4} style={{ color: '#64748b' }}>Không có giao dịch phí bắt buộc trong khoảng này.</td></tr>
                )}
              </tbody>
            </table>
          </div>

          <div className="card">
            <h2>Đóng góp tự nguyện</h2>
            <table>
              <thead>
                <tr><th>Mã</th><th>Tên khoản thu</th><th>Số giao dịch</th><th>Thực thu</th></tr>
              </thead>
              <tbody>
                {data.tuNguyen.map((d) => (
                  <tr key={d.maKhoanThu}>
                    <td><strong>{d.maKhoanThu}</strong></td>
                    <td>{d.tenKhoanThu}</td>
                    <td>{d.soGiaoDich}</td>
                    <td><strong>{formatTien(d.tong)}</strong></td>
                  </tr>
                ))}
                {data.tuNguyen.length === 0 && (
                  <tr><td colSpan={4} style={{ color: '#64748b' }}>Không có giao dịch đóng góp tự nguyện trong khoảng này.</td></tr>
                )}
              </tbody>
            </table>
          </div>
        </>
      )}

      {coQuyenTinhHinh && <TinhHinhThu liveTick={liveTick} />}
    </div>
  );
}
