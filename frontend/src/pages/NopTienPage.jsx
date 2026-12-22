import React, { useEffect, useState } from 'react';
import { PhanTrang, useDanhSach } from '../PhanTrang.jsx';
import { apiFetch, formatTien } from '../api.js';
import { thuocTinhNutSuaHuy } from '../quyenPhieu.js';

function taoMaPhien() {
  return crypto.randomUUID ? crypto.randomUUID() : `${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

function ChonHo({ value, onChange, liveTick, disabled, onError }) {
  const [q, setQ] = useState('');
  const [query, setQuery] = useState('');
  useEffect(() => {
    const timer = setTimeout(() => setQuery(q.trim()), 220);
    return () => clearTimeout(timer);
  }, [q]);
  const data = useDanhSach('/api/ho?q=' + encodeURIComponent(query), liveTick, onError);
  useEffect(() => {
    if (!disabled && value && data.ready && !data.list.some(h => String(h.id) === value)) onChange('');
  }, [data.list, data.ready, value, disabled, onChange]);
  return (
    <>
      <input aria-label="Tìm hộ" placeholder="Tìm mã hộ, căn hộ hoặc tên" value={q}
             disabled={disabled} onChange={e => {
               setQ(e.target.value);
               onChange('');
               if (data.page) data.changePage(0);
             }} />
      <select value={value} disabled={disabled || !data.ready || q.trim() !== query} onChange={e => onChange(e.target.value)}>
        <option value="">-- Chọn hộ --</option>
        {data.list.map(h => <option key={h.id} value={h.id}>{h.maHo} — {h.maCanHo} ({h.nguoiDaiDien}){h.ngayDong ? ' — đã đóng' : ''}</option>)}
      </select>
      <PhanTrang data={data} disabled={disabled} onChange={onChange} />
    </>
  );
}

function mauNop() {
  return { khoanPhaiThuId: '', soTien: '', nguoiNop: '', ghiChu: '', hinhThuc: 'TIEN_MAT', maPhien: taoMaPhien() };
}

function mauDongGop(dotId = '', hoId = '') {
  return { dotId, hoId, soTien: '', nguoiDong: '', ghiChu: '', hinhThuc: 'TIEN_MAT', maPhien: taoMaPhien() };
}

export default function NopTienPage({ coQuyenGhi, coQuyenIn, coQuyenDongGop, liveTick, hoTick, dotTick }) {
  const [saving, setSaving] = useState(false);
  const [revision, setRevision] = useState(0);
  const [hoId, setHoId] = useState('');
  const [hoData, setHoData] = useState(null);
  const [dots, setDots] = useState([]);
  const [nopForm, setNopForm] = useState(mauNop);
  const [dgForm, setDgForm] = useState(() => mauDongGop());
  const [xacNhan, setXacNhan] = useState(null);
  const [xacNhanMeta, setXacNhanMeta] = useState(null);
  const [huyTarget, setHuyTarget] = useState(null);
  const [lyDoHuy, setLyDoHuy] = useState('');
  const [dcTarget, setDcTarget] = useState(null);
  const [dcForm, setDcForm] = useState({ soTienMoi: '', hinhThuc: 'TIEN_MAT', lyDo: '' });
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [fieldErr, setFieldErr] = useState({});

  const history = useDanhSach('/api/nop-tien', liveTick + revision, setErr);
  const lichSu = history.list;
  // Phiếu có thể bị đẩy sang trang khác khi đang nhập lý do: chỉ đóng form khi máy chủ báo không sửa được nữa.
  const choSuaHuy = (phieu) => phieu && coQuyenGhi && lichSu.find(l => l.id === phieu.id)?.coTheSuaHuy !== false;

  useEffect(() => {
    if (!coQuyenDongGop) return;
    const ctrl = new AbortController();
    apiFetch('/api/dong-gop/dot-dang-mo', { signal: ctrl.signal })
      .then(rows => { if (!ctrl.signal.aborted) setDots(rows); }).catch(e => { if (!ctrl.signal.aborted) setErr(e.message); });
    return () => ctrl.abort();
  }, [dotTick, coQuyenDongGop]);

  function chonHo(id) {
    setHoId(id);
    setHoData(null);
    setNopForm(mauNop());
    setFieldErr({});
    setMsg('');
    setErr('');
    setXacNhan(null);
  }

  useEffect(() => {
    if (!hoId) return;
    const ctrl = new AbortController();
    apiFetch(`/api/nop-tien/ho/${hoId}?chiPhaiThu=true`, { signal: ctrl.signal })
      .then(data => { if (!ctrl.signal.aborted) setHoData(data); })
      .catch(e => { if (!ctrl.signal.aborted) setErr(e.message); });
    return () => ctrl.abort();
  }, [hoId, hoTick, liveTick, revision]);

  const choGhiNop = coQuyenGhi && hoId && hoData?.phaiThu.some(p =>
    p.coTheNop && String(p.id) === nopForm.khoanPhaiThuId && String(p.hoId) === hoId);

  const submitNop = async (e) => {
    e.preventDefault();
    if (saving) return;
    if (!choGhiNop) {
      setErr('Vui lòng chọn lại khoản phải thu của hộ hiện tại.');
      return;
    }
    setSaving(true);
    setMsg('');
    setErr('');
    setFieldErr({});
    try {
      const kq = await apiFetch('/api/nop-tien', {
        method: 'POST',
        body: JSON.stringify({ ...nopForm, hoId: Number(hoId), khoanPhaiThuId: nopForm.khoanPhaiThuId ? Number(nopForm.khoanPhaiThuId) : null }),
      });
      setMsg(kq.ghiTrung ? 'Giao dịch này đã được ghi nhận trước đó (chống ghi trùng US-011)' : `Đã ghi nhận nộp ${formatTien(kq.lanNop.soTien)}`);
      setNopForm(mauNop());
      setRevision(v => v + 1);
    } catch (e2) {
      setErr(e2.message);
      setFieldErr(e2.loi || {});
    } finally {
      setSaving(false);
    }
  };

  const submitDongGop = async (e) => {
    e.preventDefault();
    if (saving) return;
    setSaving(true);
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
      setRevision(v => v + 1);
    } catch (e2) {
      setErr(e2.message);
      setFieldErr(e2.loi || {});
    } finally {
      setSaving(false);
    }
  };

  const moXacNhan = async (loai, id) => {
    try {
      setXacNhan(await apiFetch(`/api/xac-nhan/${loai}/${id}`));
      setXacNhanMeta({ loai, id });
    } catch (e) {
      setErr(e.message);
    }
  };

  const inXacNhan = async () => {
    if (coQuyenIn && xacNhanMeta) {
      try {
        const kq = await apiFetch(`/api/xac-nhan/${xacNhanMeta.loai}/${xacNhanMeta.id}/in`, { method: 'POST' });
        setXacNhan((old) => (old ? { ...old, soLanIn: kq.soLanIn, laBanSao: kq.laBanSao } : old));
      } catch {
        // vẫn cho in nếu chỉ có quyền xem
      }
    }
    window.print();
  };

  const xacNhanHuyPhieu = async (e) => {
    e.preventDefault();
    if (!choSuaHuy(huyTarget) || saving) return;
    setSaving(true);
    setErr('');
    setMsg('');
    try {
      await apiFetch(`/api/nop-tien/${huyTarget.id}/huy`, {
        method: 'POST',
        body: JSON.stringify({ lyDo: lyDoHuy }),
      });
      setMsg(`Đã hủy phiếu thu NT-${String(huyTarget.id).padStart(6, '0')} và hoàn lại công nợ của hộ ${huyTarget.maHo}`);
      setHuyTarget(null);
      setLyDoHuy('');
      setRevision((v) => v + 1);
    } catch (e2) {
      setErr(e2.message);
    } finally {
      setSaving(false);
    }
  };

  const xacNhanDieuChinh = async (e) => {
    e.preventDefault();
    if (!choSuaHuy(dcTarget) || saving) return;
    setSaving(true);
    setErr('');
    setMsg('');
    try {
      const moi = await apiFetch(`/api/nop-tien/${dcTarget.id}/dieu-chinh`, {
        method: 'POST',
        body: JSON.stringify(dcForm),
      });
      setMsg(`Đã điều chỉnh phiếu NT-${String(dcTarget.id).padStart(6, '0')} sang phiếu mới NT-${String(moi.id).padStart(6, '0')} (${formatTien(moi.soTien)})`);
      setDcTarget(null);
      setDcForm({ soTienMoi: '', hinhThuc: 'TIEN_MAT', lyDo: '' });
      setRevision((v) => v + 1);
    } catch (e2) {
      setErr(e2.message);
    } finally {
      setSaving(false);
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
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
            <h2>
              Giấy xác nhận thu tiền — {xacNhan.maGiaoDich || xacNhan.maPhieu} (US-013)
              {xacNhan.laBanSao && <span className="badge" style={{ marginLeft: 8 }}>BẢN SAO (Lần in #{xacNhan.soLanIn})</span>}
              {xacNhan.trangThai === 'DA_HUY' && <span className="badge off" style={{ marginLeft: 8 }}>ĐÃ HỦY</span>}
            </h2>
            <div style={{ display: 'flex', gap: 8 }}>
              <button className="sm" onClick={inXacNhan}>In phiếu</button>
              <button className="secondary sm" onClick={() => setXacNhan(null)}>Đóng</button>
            </div>
          </div>
          <p><strong>Hộ / Căn hộ:</strong> {xacNhan.maHo} ({xacNhan.maCanHo}) — Chủ hộ: {xacNhan.chuHo}</p>
          <p><strong>Nội dung:</strong> {xacNhan.noiDung}</p>
          <p>
            <strong>Số tiền:</strong> {formatTien(xacNhan.soTien)} <em>({xacNhan.soTienBangChu})</em>
            {' '}| <strong>Hình thức:</strong> {xacNhan.tenHinhThuc || 'Tiền mặt'}
          </p>
          <p><strong>Người nộp:</strong> {xacNhan.nguoiNop || xacNhan.chuHo} &nbsp;|&nbsp; <strong>Người thu:</strong> {xacNhan.nguoiThu}</p>
          <p><strong>Thời điểm:</strong> {xacNhan.thoiDiem} {xacNhan.ghiChu ? `| Ghi chú: ${xacNhan.ghiChu}` : ''}</p>
          {xacNhan.trangThai === 'DA_HUY' && (
            <p style={{ color: '#b91c1c' }}><strong>Lý do hủy:</strong> {xacNhan.lyDoHuy}</p>
          )}
        </div>
      )}

      {choSuaHuy(huyTarget) && (
        <div className="card" style={{ border: '2px solid #dc2626' }}>
          <h2>Hủy phiếu thu {`NT-${String(huyTarget.id).padStart(6, '0')}`} — Hộ {huyTarget.maHo} ({formatTien(huyTarget.soTien)})</h2>
          <p style={{ color: '#64748b', marginTop: 0 }}>
            Phiếu sẽ chuyển sang trạng thái <strong>Đã hủy</strong> (không xóa cứng), tự động cộng lại số còn thiếu của hộ và lưu vào nhật ký kiểm toán.
          </p>
          <form onSubmit={xacNhanHuyPhieu}>
            <div className="field">
              <label>Lý do hủy *</label>
              <input value={lyDoHuy} onChange={(e) => setLyDoHuy(e.target.value)} placeholder="VD: Thủ quỹ nhập nhầm số tiền" required />
            </div>
            <div className="actions">
              <button type="submit" disabled={saving}>Xác nhận hủy phiếu</button>
              <button type="button" className="secondary" onClick={() => { setHuyTarget(null); setLyDoHuy(''); }}>Đóng</button>
            </div>
          </form>
        </div>
      )}

      {choSuaHuy(dcTarget) && (
        <div className="card" style={{ border: '2px solid #d97706' }}>
          <h2>Điều chỉnh phiếu thu {`NT-${String(dcTarget.id).padStart(6, '0')}`} — Hộ {dcTarget.maHo} (hiện tại: {formatTien(dcTarget.soTien)})</h2>
          <p style={{ color: '#64748b', marginTop: 0 }}>
            Hệ thống sẽ tự động hủy mềm phiếu cũ và sinh phiếu mới trong cùng 1 giao dịch nguyên tử, giữ nguyên nhật ký kiểm toán.
          </p>
          <form onSubmit={xacNhanDieuChinh}>
            <div className="grid-2">
              <div className="field">
                <label>Số tiền mới (đồng) *</label>
                <input value={dcForm.soTienMoi} onChange={(e) => setDcForm({ ...dcForm, soTienMoi: e.target.value })} required />
              </div>
              <div className="field">
                <label>Hình thức thanh toán</label>
                <select value={dcForm.hinhThuc} onChange={(e) => setDcForm({ ...dcForm, hinhThuc: e.target.value })}>
                  <option value="TIEN_MAT">Tiền mặt</option>
                  <option value="CHUYEN_KHOAN">Chuyển khoản</option>
                </select>
              </div>
              <div className="field">
                <label>Lý do điều chỉnh *</label>
                <input value={dcForm.lyDo} onChange={(e) => setDcForm({ ...dcForm, lyDo: e.target.value })} placeholder="VD: Sửa số tiền theo biên lai thực tế" required />
              </div>
            </div>
            <div className="actions">
              <button type="submit" disabled={saving}>Xác nhận điều chỉnh</button>
              <button type="button" className="secondary" onClick={() => setDcTarget(null)}>Đóng</button>
            </div>
          </form>
        </div>
      )}

      <div className="card">
        <h2>Chọn hộ để xem công nợ &amp; ghi nộp phí bắt buộc (US-010, US-011)</h2>
        <div className="field" style={{ maxWidth: 420 }}>
          <label>Hộ gia đình</label>
          <ChonHo value={hoId} onChange={chonHo} liveTick={hoTick} disabled={saving} onError={setErr} />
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
                        {p.coTheNop ? (
                          <button
                            className="sm"
                            disabled={saving} onClick={() => setNopForm({
                              khoanPhaiThuId: String(p.id),
                              soTien: String(p.soConThieu),
                              nguoiNop: p.nguoiDaiDien,
                              ghiChu: '',
                              hinhThuc: 'TIEN_MAT',
                              maPhien: taoMaPhien(),
                            })}
                          >
                            Ghi nộp
                          </button>
                        ) : (
                          <span className="badge">{p.kyDaChot ? 'Đã chốt sổ' : p.trangThai === 'DA_LAP' ? 'Đã đủ' : 'Chưa lập được'}</span>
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

            {choGhiNop && (
              <form onSubmit={submitNop} style={{ marginTop: 16, paddingTop: 12, borderTop: '1px solid #e2e8f0' }}>
                <h3>Ghi nhận lần nộp (mã phiên chống trùng: <code>{nopForm.maPhien.slice(0, 8)}</code>)</h3>
                <div className="grid-2">
                  <div className="field">
                    <label>Số tiền nộp (đồng) *</label>
                    <input disabled={saving} value={nopForm.soTien} onChange={(e) => setNopForm({ ...nopForm, soTien: e.target.value })} />
                    {fieldErr.soTien && <span className="err">{fieldErr.soTien}</span>}
                  </div>
                  <div className="field">
                    <label>Người nộp</label>
                    <input disabled={saving} value={nopForm.nguoiNop} onChange={(e) => setNopForm({ ...nopForm, nguoiNop: e.target.value })} />
                  </div>
                  <div className="field">
                    <label>Hình thức thanh toán</label>
                    <select disabled={saving} value={nopForm.hinhThuc} onChange={(e) => setNopForm({ ...nopForm, hinhThuc: e.target.value })}>
                      <option value="TIEN_MAT">Tiền mặt</option>
                      <option value="CHUYEN_KHOAN">Chuyển khoản</option>
                    </select>
                  </div>
                  <div className="field">
                    <label>Ghi chú</label>
                    <input disabled={saving} value={nopForm.ghiChu} onChange={(e) => setNopForm({ ...nopForm, ghiChu: e.target.value })} />
                  </div>
                </div>
                <div className="actions">
                  <button disabled={saving} type="submit">Lưu giao dịch nộp tiền</button>
                  <button type="button" className="secondary" disabled={saving} onClick={() => setNopForm({ ...nopForm, khoanPhaiThuId: '' })}>Hủy</button>
                </div>
              </form>
            )}
          </>
        )}
      </div>

      {coQuyenDongGop && dots.length > 0 && (
        <div className="card">
          <h2>Ghi đóng góp tự nguyện (US-012)</h2>
          <form onSubmit={submitDongGop}>
            <div className="grid-2">
              <div className="field">
                <label>Đợt đang mở *</label>
                <select disabled={saving} value={dgForm.dotId} onChange={(e) => {
                  setDgForm(old => mauDongGop(e.target.value, old.hoId));
                  setFieldErr({});
                  setErr('');
                  setMsg('');
                }}>
                  <option value="">-- Chọn đợt --</option>
                  {dots.map((d) => <option key={d.id} value={d.id}>{d.tenKhoanThu} — {d.tenDot} (đến {d.ngayKetThuc})</option>)}
                </select>
              </div>
              <div className="field">
                <label>Hộ đóng góp *</label>
                <ChonHo value={dgForm.hoId} liveTick={hoTick} disabled={saving} onError={setErr}
                        onChange={id => {
                          setDgForm(old => mauDongGop(old.dotId, id));
                          setFieldErr({});
                          setErr('');
                          setMsg('');
                        }} />
                {fieldErr.hoId && <span className="err">{fieldErr.hoId}</span>}
              </div>
              <div className="field">
                <label>Số tiền (đồng) *</label>
                <input disabled={saving} value={dgForm.soTien} onChange={(e) => setDgForm({ ...dgForm, soTien: e.target.value })} placeholder="VD: 200.000" />
                {fieldErr.soTien && <span className="err">{fieldErr.soTien}</span>}
              </div>
              <div className="field">
                <label>Người đóng</label>
                <input disabled={saving} value={dgForm.nguoiDong} onChange={(e) => setDgForm({ ...dgForm, nguoiDong: e.target.value })} />
              </div>
              <div className="field">
                <label>Hình thức thanh toán</label>
                <select disabled={saving} value={dgForm.hinhThuc} onChange={(e) => setDgForm({ ...dgForm, hinhThuc: e.target.value })}>
                  <option value="TIEN_MAT">Tiền mặt</option>
                  <option value="CHUYEN_KHOAN">Chuyển khoản</option>
                </select>
              </div>
            </div>
            <div className="actions">
              <button disabled={saving} type="submit">Lưu đóng góp</button>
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
              <th>Hình thức</th>
              <th>Người thu</th>
              <th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {lichSu.map((l) => {
              const daHuy = l.trangThai === 'DA_HUY';
              const nutSuaHuy = thuocTinhNutSuaHuy(l);
              return (
                <tr key={l.id} style={daHuy ? { opacity: 0.65 } : undefined}>
                  <td>{l.thoiDiem}</td>
                  <td><strong>{l.maHo}</strong> ({l.maCanHo})</td>
                  <td>
                    {l.tenKhoanThu} (T{l.thang}/{l.nam})
                    {daHuy && <span className="badge off" style={{ marginLeft: 6 }} title={l.lyDoHuy}>Đã hủy</span>}
                  </td>
                  <td style={daHuy ? { textDecoration: 'line-through' } : undefined}>
                    <strong>{formatTien(l.soTien)}</strong>
                  </td>
                  <td>{l.tenHinhThuc || 'Tiền mặt'}</td>
                  <td>{l.nguoiThu}</td>
                  <td style={{ display: 'flex', gap: 6 }}>
                    <button className="secondary sm" onClick={() => moXacNhan('nop-tien', l.id)}>
                      Phiếu thu
                    </button>
                    {coQuyenGhi && !daHuy && (
                      <>
                        <button className="secondary sm" {...nutSuaHuy} onClick={() => { setDcTarget(l); setDcForm({ soTienMoi: String(l.soTien), hinhThuc: l.hinhThuc || 'TIEN_MAT', lyDo: '' }); setHuyTarget(null); }}>
                          Điều chỉnh
                        </button>
                        <button className="secondary sm" {...nutSuaHuy} onClick={() => { setHuyTarget(l); setLyDoHuy(''); setDcTarget(null); }}>
                          Hủy
                        </button>
                      </>
                    )}
                  </td>
                </tr>
              );
            })}
            {lichSu.length === 0 && (
              <tr><td colSpan={7} style={{ color: '#64748b' }}>Chưa có giao dịch nộp tiền nào.</td></tr>
            )}
          </tbody>
        </table>
        <PhanTrang data={history} />
      </div>
    </div>
  );
}
