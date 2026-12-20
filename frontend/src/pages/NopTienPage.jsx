import React, { useCallback, useEffect, useState } from 'react';
import { apiFetch, formatTien } from '../api.js';

function taoMaPhien() {
  return crypto.randomUUID ? crypto.randomUUID() : `${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

export default function NopTienPage({ coQuyenGhi, liveTick }) {
  const [hos, setHos] = useState([]);
  const [hoId, setHoId] = useState('');
  const [hoData, setHoData] = useState(null);
  const [lichSu, setLichSu] = useState([]);
  const [dots, setDots] = useState([]);
  const [nopForm, setNopForm] = useState({ khoanPhaiThuId: '', soTien: '', nguoiNop: '', ghiChu: '', maPhien: taoMaPhien() });
  const [dgForm, setDgForm] = useState({ dotId: '', hoId: '', soTien: '', nguoiDong: '', ghiChu: '', maPhien: taoMaPhien() });
  const [xacNhan, setXacNhan] = useState(null);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [fieldErr, setFieldErr] = useState({});

  const loadBase = useCallback(async () => {
    try {
      const [dsHo, dsLan, dsDot] = await Promise.all([
        apiFetch('/api/ho?size=200').catch(() => []),
        apiFetch('/api/nop-tien'),
        apiFetch('/api/dong-gop/dot-dang-mo').catch(() => []),
      ]);
      setHos(dsHo);
      setLichSu(dsLan);
      setDots(dsDot);
    } catch (e) {
      setErr(e.message);
    }
  }, []);

  const loadHo = useCallback(async (id) => {
    if (!id) { setHoData(null); return; }
    try {
      setHoData(await apiFetch(`/api/nop-tien/ho/${id}`));
    } catch (e) {
      setErr(e.message);
    }
  }, []);

  useEffect(() => {
    loadBase();
    if (hoId) loadHo(hoId);
  }, [liveTick]); // eslint-disable-line react-hooks/exhaustive-deps

  const submitNop = async (e) => {
    e.preventDefault();
    setMsg('');
    setErr('');
    setFieldErr({});
    try {
      const kq = await apiFetch('/api/nop-tien', {
        method: 'POST',
        body: JSON.stringify({ ...nopForm, khoanPhaiThuId: nopForm.khoanPhaiThuId ? Number(nopForm.khoanPhaiThuId) : null }),
      });
      setMsg(kq.ghiTrung ? 'Giao dịch này đã được ghi nhận trước đó (chống ghi trùng US-011)' : `Đã ghi nhận nộp ${formatTien(kq.lanNop.soTien)}`);
      setNopForm({ khoanPhaiThuId: '', soTien: '', nguoiNop: '', ghiChu: '', maPhien: taoMaPhien() });
      loadBase();
      if (hoId) loadHo(hoId);
    } catch (e2) {
      setErr(e2.message);
      setFieldErr(e2.loi || {});
    }
  };

  const submitDongGop = async (e) => {
    e.preventDefault();
    setMsg('');
    setErr('');
    setFieldErr({});
    try {
      const kq = await apiFetch('/api/dong-gop', {
        method: 'POST',
        body: JSON.stringify({
          ...dgForm,
          dotId: dgForm.dotId ? Number(dgForm.dotId) : null,
          hoId: dgForm.hoId ? Number(dgForm.hoId) : null,
        }),
      });
      setMsg(kq.ghiTrung ? 'Khoản đóng góp này đã được ghi nhận trước đó' : `Đã ghi đóng góp ${formatTien(kq.dongGop.soTien)}`);
      setDgForm({ dotId: dgForm.dotId, hoId: '', soTien: '', nguoiDong: '', ghiChu: '', maPhien: taoMaPhien() });
      loadBase();
      if (hoId) loadHo(hoId);
    } catch (e2) {
      setErr(e2.message);
      setFieldErr(e2.loi || {});
    }
  };

  const moXacNhan = async (loai, id) => {
    try {
      setXacNhan(await apiFetch(`/api/xac-nhan/${loai}/${id}`));
    } catch (e) {
      setErr(e.message);
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1>Nộp tiền &amp; Đóng góp tự nguyện (US-010 → US-013)</h1>
      </div>

      {msg && <div className="alert success">{msg}</div>}
      {err && <div className="alert error">{err}</div>}

      {xacNhan && (
        <div className="card" style={{ border: '2px solid #2563eb' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <h2>Giấy xác nhận thu tiền — {xacNhan.maPhieu} (US-013)</h2>
            <div style={{ display: 'flex', gap: 8 }}>
              <button className="sm" onClick={() => window.print()}>In phiếu</button>
              <button className="secondary sm" onClick={() => setXacNhan(null)}>Đóng</button>
            </div>
          </div>
          <p><strong>Hộ / Căn hộ:</strong> {xacNhan.maHo} ({xacNhan.maCanHo}) — Chủ hộ: {xacNhan.chuHo}</p>
          <p><strong>Nội dung:</strong> {xacNhan.noiDung}</p>
          <p><strong>Số tiền:</strong> {formatTien(xacNhan.soTien)}</p>
          <p><strong>Người nộp:</strong> {xacNhan.nguoiNop || xacNhan.chuHo} &nbsp;|&nbsp; <strong>Người thu:</strong> {xacNhan.nguoiThu}</p>
          <p><strong>Thời điểm:</strong> {xacNhan.thoiDiem} {xacNhan.ghiChu ? `| Ghi chú: ${xacNhan.ghiChu}` : ''}</p>
        </div>
      )}

      <div className="card">
        <h2>Chọn hộ để xem công nợ &amp; ghi nộp phí bắt buộc (US-010, US-011)</h2>
        <div className="field" style={{ maxWidth: 420 }}>
          <label>Hộ gia đình</label>
          <select
            value={hoId}
            onChange={(e) => {
              setHoId(e.target.value);
              loadHo(e.target.value);
            }}
          >
            <option value="">-- Chọn hộ --</option>
            {hos.map((h) => <option key={h.id} value={h.id}>{h.maHo} — {h.maCanHo} ({h.nguoiDaiDien})</option>)}
          </select>
        </div>

        {hoData && (
          <>
            <table style={{ marginTop: 12 }}>
              <thead>
                <tr>
                  <th>Khoản / Kỳ</th>
                  <th>Phải thu</th>
                  <th>Đã thu</th>
                  <th>Còn thiếu</th>
                  {coQuyenGhi && <th>Thao tác</th>}
                </tr>
              </thead>
              <tbody>
                {hoData.phaiThu.map((p) => (
                  <tr key={p.id}>
                    <td><strong>{p.tenKhoanThu}</strong> (T{p.thang}/{p.nam})</td>
                    <td>{formatTien(p.soPhaiThu)}</td>
                    <td>{formatTien(p.soDaThu)}</td>
                    <td><strong>{formatTien(p.soConThieu)}</strong></td>
                    {coQuyenGhi && (
                      <td>
                        {p.trangThai === 'DA_LAP' && Number(p.soConThieu) > 0 ? (
                          <button
                            className="sm"
                            onClick={() => setNopForm({
                              khoanPhaiThuId: String(p.id),
                              soTien: String(p.soConThieu),
                              nguoiNop: p.nguoiDaiDien,
                              ghiChu: '',
                              maPhien: taoMaPhien(),
                            })}
                          >
                            Ghi nộp
                          </button>
                        ) : (
                          <span className="badge ok">Đã đủ</span>
                        )}
                      </td>
                    )}
                  </tr>
                ))}
                {hoData.phaiThu.length === 0 && (
                  <tr><td colSpan={coQuyenGhi ? 5 : 4} style={{ color: '#64748b' }}>Hộ chưa có khoản phải thu nào.</td></tr>
                )}
              </tbody>
            </table>

            {coQuyenGhi && nopForm.khoanPhaiThuId && (
              <form onSubmit={submitNop} style={{ marginTop: 16, paddingTop: 12, borderTop: '1px solid #e2e8f0' }}>
                <h3>Ghi nhận lần nộp (mã phiên chống trùng: <code>{nopForm.maPhien.slice(0, 8)}</code>)</h3>
                <div className="grid-2">
                  <div className="field">
                    <label>Số tiền nộp (đồng) *</label>
                    <input value={nopForm.soTien} onChange={(e) => setNopForm({ ...nopForm, soTien: e.target.value })} />
                    {fieldErr.soTien && <span className="err">{fieldErr.soTien}</span>}
                  </div>
                  <div className="field">
                    <label>Người nộp</label>
                    <input value={nopForm.nguoiNop} onChange={(e) => setNopForm({ ...nopForm, nguoiNop: e.target.value })} />
                  </div>
                  <div className="field">
                    <label>Ghi chú</label>
                    <input value={nopForm.ghiChu} onChange={(e) => setNopForm({ ...nopForm, ghiChu: e.target.value })} />
                  </div>
                </div>
                <div className="actions">
                  <button type="submit">Lưu giao dịch nộp tiền</button>
                  <button type="button" className="secondary" onClick={() => setNopForm({ ...nopForm, khoanPhaiThuId: '' })}>Hủy</button>
                </div>
              </form>
            )}
          </>
        )}
      </div>

      {coQuyenGhi && dots.length > 0 && (
        <div className="card">
          <h2>Ghi đóng góp tự nguyện (US-012)</h2>
          <form onSubmit={submitDongGop}>
            <div className="grid-2">
              <div className="field">
                <label>Đợt đang mở *</label>
                <select value={dgForm.dotId} onChange={(e) => setDgForm({ ...dgForm, dotId: e.target.value })}>
                  <option value="">-- Chọn đợt --</option>
                  {dots.map((d) => <option key={d.id} value={d.id}>{d.tenKhoanThu} — {d.tenDot} (đến {d.ngayKetThuc})</option>)}
                </select>
              </div>
              <div className="field">
                <label>Hộ đóng góp *</label>
                <select value={dgForm.hoId} onChange={(e) => setDgForm({ ...dgForm, hoId: e.target.value })}>
                  <option value="">-- Chọn hộ --</option>
                  {hos.map((h) => <option key={h.id} value={h.id}>{h.maHo} ({h.maCanHo}) — {h.nguoiDaiDien}</option>)}
                </select>
                {fieldErr.hoId && <span className="err">{fieldErr.hoId}</span>}
              </div>
              <div className="field">
                <label>Số tiền (đồng) *</label>
                <input value={dgForm.soTien} onChange={(e) => setDgForm({ ...dgForm, soTien: e.target.value })} placeholder="VD: 200.000" />
                {fieldErr.soTien && <span className="err">{fieldErr.soTien}</span>}
              </div>
              <div className="field">
                <label>Người đóng</label>
                <input value={dgForm.nguoiDong} onChange={(e) => setDgForm({ ...dgForm, nguoiDong: e.target.value })} />
              </div>
            </div>
            <div className="actions">
              <button type="submit">Lưu đóng góp</button>
            </div>
          </form>
        </div>
      )}

      <div className="card">
        <h2>Lịch sử nộp tiền gần đây ({lichSu.length})</h2>
        <table>
          <thead>
            <tr>
              <th>Thời điểm</th>
              <th>Hộ / Căn hộ</th>
              <th>Khoản / Kỳ</th>
              <th>Số tiền</th>
              <th>Người thu</th>
              <th>Xác nhận</th>
            </tr>
          </thead>
          <tbody>
            {lichSu.map((l) => (
              <tr key={l.id}>
                <td>{l.thoiDiem}</td>
                <td><strong>{l.maHo}</strong> ({l.maCanHo})</td>
                <td>{l.tenKhoanThu} (T{l.thang}/{l.nam})</td>
                <td><strong>{formatTien(l.soTien)}</strong></td>
                <td>{l.nguoiThu}</td>
                <td>
                  <button className="secondary sm" onClick={() => moXacNhan('nop-tien', l.id)}>
                    Phiếu thu
                  </button>
                </td>
              </tr>
            ))}
            {lichSu.length === 0 && (
              <tr><td colSpan={6} style={{ color: '#64748b' }}>Chưa có giao dịch nộp tiền nào.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
