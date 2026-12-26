import React, { useEffect, useState } from 'react';
import { apiFetch, formatTien } from '../api.js';

/** Phải thu, đã thu và tỷ lệ của từng kỳ trong năm. */
export default function TinhHinhThu({ liveTick }) {
  const [nam, setNam] = useState(new Date().getFullYear());
  const [kq, setKq] = useState(null); // { nam, ds }: năm của bảng đang hiện, có thể khác ô đang gõ dở
  const [err, setErr] = useState('');

  useEffect(() => {
    if (!(nam >= 2000 && nam <= 2100)) return undefined;
    const ctrl = new AbortController();
    apiFetch(`/api/thong-ke/tinh-hinh?nam=${nam}`, { signal: ctrl.signal })
      .then((ds) => { if (!ctrl.signal.aborted) { setKq({ nam, ds }); setErr(''); } })
      .catch((e) => { if (!ctrl.signal.aborted) setErr(e.message); });
    return () => ctrl.abort();
  }, [nam, liveTick]);

  return (
    <div className="card">
      <h2>Tình hình thu theo kỳ</h2>
      <div className="field" style={{ maxWidth: 120, marginBottom: 10 }}>
        <label htmlFor="tinh-hinh-nam">Năm</label>
        <input id="tinh-hinh-nam" type="number" min="2000" max="2100" value={nam}
               onChange={(e) => setNam(e.target.value)} />
      </div>
      {err && <div className="alert error">{err}</div>}
      <table>
        <thead>
          <tr><th>Kỳ</th><th>Khoản thu</th><th>Số hộ nộp đủ</th><th className="so">Phải thu</th><th className="so">Đã thu</th><th className="so">Còn thiếu</th><th className="so">Tỷ lệ</th></tr>
        </thead>
        <tbody>
          {(kq?.ds || []).map((k) => (
            <tr key={k.kyThuId}>
              <td>Tháng {k.thang}/{k.nam}{k.daChot && <span className="badge">, đã chốt</span>}</td>
              <td>{k.tenKhoanThu}</td>
              <td>
                {k.soHoNopDu}/{k.soHo}
                {k.soHoChuaLap > 0 && <>, <span className="badge off">{k.soHoChuaLap} chưa lập được</span></>}
              </td>
              <td className="so">{formatTien(k.phaiThu)}</td>
              <td className="so">{formatTien(k.daThu)}</td>
              <td className="so"><strong>{formatTien(k.conThieu)}</strong></td>
              <td className="so">{k.tyLe == null ? '—' : `${Number(k.tyLe).toLocaleString('vi-VN')}%`}</td>
            </tr>
          ))}
          {kq?.ds.length === 0 && (
            <tr><td colSpan={7} className="trong">Năm {kq.nam} chưa lập kỳ thu nào.</td></tr>
          )}
        </tbody>
      </table>
    </div>
  );
}
