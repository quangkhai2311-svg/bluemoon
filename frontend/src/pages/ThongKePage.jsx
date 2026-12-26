import React, { useEffect, useRef, useState } from 'react';
import { apiDownload, apiFetch, formatTien } from '../api.js';
import { DauTrang } from '../giaoDien.jsx';
import { hienNgay } from '../ngayGio.js';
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
      <DauTrang ten="Thống kê" />

      {err && <div className="alert error">{err}</div>}

      <div className="khung-nhap">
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
          <div className="dau-khoi">
            <h2>Thực thu từ {hienNgay(data.tu)} đến {hienNgay(data.den)}</h2>
            {coQuyenXuat && <button type="button" className="secondary sm" onClick={xuat}>Xuất Excel</button>}
          </div>
          <dl className="thong-tin so-lon">
            <div><dt>Tổng thực thu</dt><dd>{formatTien(data.tongCong)}</dd><dd className="phu">{data.soGiaoDich} giao dịch</dd></div>
            <div><dt>Phí bắt buộc</dt><dd>{formatTien(data.tongBatBuoc)}</dd></div>
            <div><dt>Đóng góp tự nguyện</dt><dd>{formatTien(data.tongTuNguyen)}</dd></div>
            <div><dt>Tiền mặt</dt><dd>{formatTien(data.tongTienMat || 0)}</dd><dd className="phu">{data.soGiaoDichTienMat || 0} giao dịch</dd></div>
            <div><dt>Chuyển khoản</dt><dd>{formatTien(data.tongChuyenKhoan || 0)}</dd><dd className="phu">{data.soGiaoDichChuyenKhoan || 0} giao dịch</dd></div>
          </dl>

          {Number(data.tongCong) > 0 && (
            <div className="card">
              <h2>Cơ cấu thực thu</h2>
              {[...data.batBuoc, ...data.tuNguyen].map((d) => {
                const pct = Math.max(1, Math.round((Number(d.tong) / Number(data.tongCong)) * 100));
                return (
                  <div key={d.maKhoanThu} style={{ marginBottom: 14 }}>
                    <div className="dau-khoi" style={{ margin: 0 }}>
                      <span>{d.tenKhoanThu}</span>
                      <span className="so">{formatTien(d.tong)}, {pct}%</span>
                    </div>
                    <div className="thanh-ty-le"><div style={{ width: `${pct}%` }} /></div>
                  </div>
                );
              })}
            </div>
          )}

          <div className="card">
            <h2>Phí bắt buộc</h2>
            <table>
              <thead>
                <tr><th>Mã</th><th>Tên khoản thu</th><th className="so">Số giao dịch</th><th className="so">Thực thu</th></tr>
              </thead>
              <tbody>
                {data.batBuoc.map((d) => (
                  <tr key={d.maKhoanThu}>
                    <td>{d.maKhoanThu}</td>
                    <td>{d.tenKhoanThu}</td>
                    <td className="so">{d.soGiaoDich}</td>
                    <td className="so"><strong>{formatTien(d.tong)}</strong></td>
                  </tr>
                ))}
                {data.batBuoc.length === 0 && (
                  <tr><td colSpan={4} className="trong">Không có giao dịch phí bắt buộc trong khoảng này.</td></tr>
                )}
              </tbody>
            </table>
          </div>

          <div className="card">
            <h2>Đóng góp tự nguyện</h2>
            <table>
              <thead>
                <tr><th>Mã</th><th>Tên khoản thu</th><th className="so">Số giao dịch</th><th className="so">Thực thu</th></tr>
              </thead>
              <tbody>
                {data.tuNguyen.map((d) => (
                  <tr key={d.maKhoanThu}>
                    <td>{d.maKhoanThu}</td>
                    <td>{d.tenKhoanThu}</td>
                    <td className="so">{d.soGiaoDich}</td>
                    <td className="so"><strong>{formatTien(d.tong)}</strong></td>
                  </tr>
                ))}
                {data.tuNguyen.length === 0 && (
                  <tr><td colSpan={4} className="trong">Không có giao dịch đóng góp tự nguyện trong khoảng này.</td></tr>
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
