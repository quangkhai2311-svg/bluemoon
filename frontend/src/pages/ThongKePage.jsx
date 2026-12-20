import React, { useCallback, useEffect, useState } from 'react';
import { apiDownload, apiFetch, formatTien } from '../api.js';

export default function ThongKePage({ liveTick }) {
  const now = new Date();
  const dauThang = new Date(now.getFullYear(), now.getMonth(), 1).toISOString().slice(0, 10);
  const homNay = now.toISOString().slice(0, 10);

  const [tu, setTu] = useState(dauThang);
  const [den, setDen] = useState(homNay);
  const [data, setData] = useState(null);
  const [err, setErr] = useState('');

  const load = useCallback(async (t = tu, d = den) => {
    setErr('');
    try {
      setData(await apiFetch(`/api/thong-ke?tu=${encodeURIComponent(t)}&den=${encodeURIComponent(d)}`));
    } catch (e) {
      setErr(e.message);
    }
  }, [tu, den]);

  useEffect(() => {
    load();
  }, [liveTick]); // eslint-disable-line react-hooks/exhaustive-deps

  const xuat = async () => {
    setErr('');
    try {
      await apiDownload(`/api/thong-ke/xuat?tu=${encodeURIComponent(tu)}&den=${encodeURIComponent(den)}`, 'thong-ke-thuc-thu.xlsx');
    } catch (e) {
      setErr(e.message);
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1>Thống kê thực thu (US-015)</h1>
        <button onClick={xuat}>Xuất Excel (.xlsx)</button>
      </div>

      {err && <div className="alert error">{err}</div>}

      <div className="card">
        <form onSubmit={(e) => { e.preventDefault(); load(tu, den); }}>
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
              <div className="label">Tổng thực thu</div>
              <div className="value">{formatTien(data.tongCong)}</div>
            </div>
            <div className="stat-card">
              <div className="label">Số giao dịch</div>
              <div className="value">{data.soGiaoDich}</div>
            </div>
          </div>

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
    </div>
  );
}
