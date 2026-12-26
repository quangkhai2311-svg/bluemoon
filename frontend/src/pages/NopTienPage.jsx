import React, { useEffect, useState } from 'react';
import { PhanTrang, useDanhSach, ChiaTrang } from '../PhanTrang.jsx';
import ChonHo from '../ChonHo.jsx';
import { apiFetch, formatTien } from '../api.js';
import { DauTrang, Tabs, HienRa } from '../giaoDien.jsx';
import { useGuiChacChan } from '../choKetQua.js';
import { hienNgay, hienThoiDiem } from '../ngayGio.js';
import { usePhieuXacNhan } from '../PhieuXacNhan.jsx';
import { thuocTinhNutSuaHuy } from '../quyenPhieu.js';

function taoMaPhien() {
  return crypto.randomUUID ? crypto.randomUUID() : `${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

function mauNop() {
  return { khoanPhaiThuId: '', soTien: '', nguoiNop: '', ghiChu: '', hinhThuc: 'TIEN_MAT', maPhien: taoMaPhien() };
}

function mauDongGop(dotId = '', hoId = '') {
  return { dotId, hoId, soTien: '', nguoiDong: '', ghiChu: '', hinhThuc: 'TIEN_MAT', maPhien: taoMaPhien() };
}

const chuaDong = (h) => !h.ngayDong;

export default function NopTienPage({ nguoiDung, coQuyenGhi, coQuyenIn, coQuyenXemHo = true, coQuyenDongGop, liveTick, hoTick, dotTick }) {
  const [saving, setSaving] = useState(false);
  const [revision, setRevision] = useState(0);
  const [hoId, setHoId] = useState('');
  const [hoData, setHoData] = useState(null);
  const [dots, setDots] = useState([]);
  const [nopForm, setNopForm] = useState(mauNop);
  const [dgForm, setDgForm] = useState(() => mauDongGop());
  const [huyTarget, setHuyTarget] = useState(null);
  const [lyDoHuy, setLyDoHuy] = useState('');
  const [dcTarget, setDcTarget] = useState(null);
  const [dcForm, setDcForm] = useState({ soTienMoi: '', hinhThuc: 'TIEN_MAT', lyDo: '' });
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [loiNop, setLoiNop] = useState({}); // mỗi biểu mẫu giữ lỗi riêng, vì cả hai đều có ô số tiền
  const [loiDongGop, setLoiDongGop] = useState({});
  const xacNhan = usePhieuXacNhan({ coQuyenIn, onError: setErr });
  const { cho, gui, boQua } = useGuiChacChan(nguoiDung);

  const history = useDanhSach('/api/nop-tien', liveTick + hoTick + revision, setErr);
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
    setLoiNop({});
    setMsg('');
    setErr('');
    xacNhan.dong();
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

  const khoanDangNop = hoData?.phaiThu.find(p => String(p.id) === nopForm.khoanPhaiThuId);

  const submitNop = async (e) => {
    e.preventDefault();
    if (saving) return;
    if (!choGhiNop) {
      setErr('Vui lòng chọn lại khoản phải thu của hộ hiện tại.');
      return;
    }
    const p = khoanDangNop;
    await guiTien('/api/nop-tien', { ...nopForm, hoId: Number(hoId), khoanPhaiThuId: Number(nopForm.khoanPhaiThuId) },
      `Nộp ${p.tenKhoanThu}, kỳ ${p.thang}/${p.nam}, ${p.nguoiDaiDien || 'hộ đang chọn'}`);
  };

  /** Mọi lần ghi tiền, cả lần đầu lẫn gửi lại, đều đi qua đây. */
  const guiTien = async (path, body, moTa, laGuiLai = false) => {
    if (saving) return;
    setMsg('');
    setErr('');
    setLoiNop({});
    setLoiDongGop({});
    if (cho.length && !laGuiLai) {
      setErr('Còn lần lưu chưa rõ kết quả ở đầu trang. Hãy gửi lại hoặc bỏ qua lần đó trước.');
      return;
    }
    setSaving(true);
    try {
      const kq = await gui(path, body, moTa);
      const phieu = kq.lanNop || kq.dongGop;
      setMsg(kq.ghiTrung ? 'Giao dịch này đã được ghi nhận trước đó, không ghi thêm'
        : `${kq.dongGop ? 'Đã ghi đóng góp' : 'Đã ghi nhận nộp'} ${formatTien(phieu.soTien)}`);
      setNopForm(old => (old.maPhien === body.maPhien ? mauNop() : old));
      setDgForm(old => (old.maPhien === body.maPhien ? mauDongGop(old.dotId) : old));
      setRevision(v => v + 1);
    } catch (e2) {
      const tuChoi = e2.status >= 400 && e2.status < 500 && e2.status !== 401 && e2.status !== 408 && e2.status !== 429;
      setErr(!tuChoi ? `${e2.message} Chưa rõ giao dịch đã lưu chưa.`
        : laGuiLai ? `Lần này máy chủ từ chối: ${e2.message}. Lần trước có thể đã lưu, hãy xem lịch sử nộp tiền.` : e2.message);
      (path === '/api/dong-gop' ? setLoiDongGop : setLoiNop)(e2.loi || {});
    } finally {
      setSaving(false);
    }
  };

  const submitDongGop = async (e) => {
    e.preventDefault();
    const dot = dots.find(d => String(d.id) === String(dgForm.dotId));
    await guiTien('/api/dong-gop', {
      ...dgForm,
      dotId: dgForm.dotId ? Number(dgForm.dotId) : null,
      hoId: dgForm.hoId ? Number(dgForm.hoId) : null,
    }, `Đóng góp ${dot ? `${dot.tenKhoanThu}, ${dot.tenDot}` : ''}${dgForm.nguoiDong ? `, ${dgForm.nguoiDong}` : ''}`);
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
      xacNhan.dongNeuLa('nop-tien', huyTarget.id);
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
      xacNhan.dongNeuLa('nop-tien', dcTarget.id);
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
      <DauTrang ten="Nộp tiền" />

      {msg && <div className="alert success">{msg}</div>}
      {err && <div className="alert error">{err}</div>}
      {!saving && cho.map(({ path, body, moTa }) => (
        <div className="alert error" key={body.maPhien}>
          <strong>Chưa rõ đã lưu chưa:</strong> {moTa}, số tiền {body.soTien}. Gửi lại không bị ghi trùng.
          <div className="actions" style={{ marginTop: 8 }}>
            <button type="button" className="sm" onClick={() => guiTien(path, body, moTa, true)}>Gửi lại</button>
            <button type="button" className="secondary sm" onClick={() => {
              if (window.confirm('Chỉ bỏ qua khi đã xem lịch sử và chắc chắn không cần ghi khoản này nữa. Bỏ qua?')) boQua(body.maPhien);
            }}>Bỏ qua</button>
          </div>
        </div>
      ))}

      {xacNhan.khung}

      {choSuaHuy(huyTarget) && (
        <HienRa key={`huy-${huyTarget.id}`}><div className="khung-nhap">
          <h2>Hủy phiếu thu {`NT-${String(huyTarget.id).padStart(6, '0')}`}: hộ {huyTarget.maHo}, {formatTien(huyTarget.soTien)}</h2>
          <form onSubmit={xacNhanHuyPhieu}>
            <div className="field">
              <label>Lý do hủy *</label>
              <input value={lyDoHuy} onChange={(e) => setLyDoHuy(e.target.value)} placeholder="VD: Thủ quỹ nhập nhầm số tiền" required />
            </div>
            <div className="actions">
              <button type="submit" className="danger" disabled={saving}>Xác nhận hủy phiếu</button>
              <button type="button" className="secondary" onClick={() => { setHuyTarget(null); setLyDoHuy(''); }}>Đóng</button>
            </div>
          </form>
        </div></HienRa>
      )}

      {choSuaHuy(dcTarget) && (
        <HienRa key={`dc-${dcTarget.id}`}><div className="khung-nhap">
          <h2>Điều chỉnh phiếu thu {`NT-${String(dcTarget.id).padStart(6, '0')}`}: hộ {dcTarget.maHo}, {formatTien(dcTarget.soTien)}</h2>
          <p className="phu">Phiếu cũ được hủy và thay bằng một phiếu mới.</p>
          <form onSubmit={xacNhanDieuChinh}>
            <div className="grid-2">
              <div className="field">
                <label>Số tiền mới, đồng *</label>
                <input value={dcForm.soTienMoi} onChange={(e) => setDcForm({ ...dcForm, soTienMoi: e.target.value })} required />
              </div>
              <div className="field">
                <label>Hình thức</label>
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
        </div></HienRa>
      )}

      <Tabs nhan="Nộp tiền" ds={[
        { ma: 'nop', ten: 'Phí bắt buộc', noiDung: coQuyenXemHo && <div className="card">
        <div className="field" style={{ maxWidth: 420 }}>
          <label>Hộ gia đình</label>
          <ChonHo value={hoId} onChange={chonHo} liveTick={hoTick} disabled={saving} onError={setErr} />
        </div>

        {hoData && (
          <>
            {choGhiNop && (
              <HienRa key={`nop-${khoanDangNop.id}`}><form className="khung-nhap" style={{ margin: '20px 0 0' }} onSubmit={submitNop}>
                <h2>Ghi nộp {khoanDangNop.tenKhoanThu}, kỳ {khoanDangNop.thang}/{khoanDangNop.nam}</h2>
                <div className="grid-2">
                  <div className="field">
                    <label>Số tiền nộp, đồng *</label>
                    <input disabled={saving} value={nopForm.soTien} onChange={(e) => setNopForm({ ...nopForm, soTien: e.target.value })} />
                    {loiNop.soTien && <span className="err">{loiNop.soTien}</span>}
                  </div>
                  <div className="field">
                    <label>Người nộp</label>
                    <input disabled={saving} value={nopForm.nguoiNop} onChange={(e) => setNopForm({ ...nopForm, nguoiNop: e.target.value })} />
                    {loiNop.nguoiNop && <span className="err">{loiNop.nguoiNop}</span>}
                  </div>
                  <div className="field">
                    <label>Hình thức</label>
                    <select disabled={saving} value={nopForm.hinhThuc} onChange={(e) => setNopForm({ ...nopForm, hinhThuc: e.target.value })}>
                      <option value="TIEN_MAT">Tiền mặt</option>
                      <option value="CHUYEN_KHOAN">Chuyển khoản</option>
                    </select>
                  </div>
                  <div className="field">
                    <label>Ghi chú</label>
                    <input disabled={saving} value={nopForm.ghiChu} onChange={(e) => setNopForm({ ...nopForm, ghiChu: e.target.value })} />
                    {loiNop.ghiChu && <span className="err">{loiNop.ghiChu}</span>}
                  </div>
                </div>
                <div className="actions">
                  <button disabled={saving} type="submit">Lưu lần nộp</button>
                  <button type="button" className="secondary" disabled={saving} onClick={() => setNopForm({ ...nopForm, khoanPhaiThuId: '' })}>Hủy</button>
                </div>
              </form></HienRa>
            )}
            <ChiaTrang key={`bang-${hoId}`} ds={hoData.phaiThu}>{(dong) => (
<table style={{ marginTop: 20 }}>
              <thead>
                <tr>
                  <th>Khoản thu</th>
                  <th>Kỳ</th>
                  <th className="so">Phải thu</th>
                  <th className="so">Đã thu</th>
                  <th className="so">Còn thiếu</th>
                  {coQuyenGhi && <th aria-label="Thao tác" />}
                </tr>
              </thead>
              <tbody>
                {dong.map((p) => (
                  <tr key={p.id} className={choGhiNop && p === khoanDangNop ? 'dang-chon' : undefined}>
                    <td>{p.tenKhoanThu}</td>
                    <td>{p.thang}/{p.nam}</td>
                    <td className="so">{formatTien(p.soPhaiThu)}</td>
                    <td className="so">{formatTien(p.soDaThu)}</td>
                    <td className="so"><strong>{formatTien(p.soConThieu)}</strong></td>
                    {coQuyenGhi && (
                      <td className="viec">
                        {p.coTheNop ? (
                          <button
                            type="button"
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
                  <tr><td colSpan={coQuyenGhi ? 6 : 5} className="trong">Hộ chưa có khoản phải thu nào.</td></tr>
                )}
              </tbody>
            </table>
            )}</ChiaTrang>
          </>
        )}
      </div> },
        { ma: 'dg', ten: 'Đóng góp tự nguyện', noiDung: coQuyenDongGop && dots.length > 0 && (
        <div className="khung-nhap">
          <form onSubmit={submitDongGop}>
            <div className="grid-2">
              <div className="field">
                <label>Đợt đang mở *</label>
                <select disabled={saving} value={dgForm.dotId} onChange={(e) => {
                  setDgForm(old => mauDongGop(e.target.value, old.hoId));
                  setLoiDongGop({});
                  setErr('');
                  setMsg('');
                }}>
                  <option value="">Chọn đợt</option>
                  {dots.map((d) => <option key={d.id} value={d.id}>{d.tenKhoanThu}, {d.tenDot}, đến {hienNgay(d.ngayKetThuc)}</option>)}
                </select>
                {loiDongGop.dotId && <span className="err">{loiDongGop.dotId}</span>}
              </div>
              <div className="field">
                <label>Hộ đóng góp *</label>
                <ChonHo value={dgForm.hoId} loc={chuaDong} liveTick={hoTick} disabled={saving} onError={setErr}
                        onChange={id => {
                          setDgForm(old => mauDongGop(old.dotId, id));
                          setLoiDongGop({});
                          setErr('');
                          setMsg('');
                        }} />
                {loiDongGop.hoId && <span className="err">{loiDongGop.hoId}</span>}
              </div>
              <div className="field">
                <label>Số tiền, đồng *</label>
                <input disabled={saving} value={dgForm.soTien} onChange={(e) => setDgForm({ ...dgForm, soTien: e.target.value })} placeholder="VD: 200.000" />
                {loiDongGop.soTien && <span className="err">{loiDongGop.soTien}</span>}
              </div>
              <div className="field">
                <label>Người đóng góp</label>
                <input disabled={saving} value={dgForm.nguoiDong} onChange={(e) => setDgForm({ ...dgForm, nguoiDong: e.target.value })} />
                {loiDongGop.nguoiDong && <span className="err">{loiDongGop.nguoiDong}</span>}
              </div>
              <div className="field">
                <label>Hình thức</label>
                <select disabled={saving} value={dgForm.hinhThuc} onChange={(e) => setDgForm({ ...dgForm, hinhThuc: e.target.value })}>
                  <option value="TIEN_MAT">Tiền mặt</option>
                  <option value="CHUYEN_KHOAN">Chuyển khoản</option>
                </select>
              </div>
              <div className="field">
                <label>Ghi chú</label>
                <input disabled={saving} value={dgForm.ghiChu} onChange={(e) => setDgForm({ ...dgForm, ghiChu: e.target.value })} />
                {loiDongGop.ghiChu && <span className="err">{loiDongGop.ghiChu}</span>}
              </div>
            </div>
            <div className="actions">
              <button disabled={saving} type="submit">Lưu đóng góp</button>
            </div>
          </form>
        </div>
      ) },
        { ma: 'ls', ten: 'Lịch sử nộp', noiDung: <div className="card">
        <table>
          <thead>
            <tr>
              <th>Thời điểm</th>
              <th>Hộ</th>
              <th>Khoản thu</th>
              <th className="so">Số tiền</th>
              <th>Hình thức</th>
              <th>Người thu</th>
              <th aria-label="Thao tác" />
            </tr>
          </thead>
          <tbody>
            {lichSu.map((l) => {
              const daHuy = l.trangThai === 'DA_HUY';
              const nutSuaHuy = thuocTinhNutSuaHuy(l);
              return (
                <tr key={l.id} className={daHuy ? 'da-huy' : l.id === huyTarget?.id || l.id === dcTarget?.id ? 'dang-chon' : undefined}>
                  <td>{hienThoiDiem(l.thoiDiem)}</td>
                  <td><strong>{l.maHo}</strong> căn {l.maCanHo}</td>
                  <td>
                    {l.tenKhoanThu}, kỳ {l.thang}/{l.nam}
                    {daHuy && <>, <span className="badge off" title={l.lyDoHuy}>Đã hủy</span></>}
                  </td>
                  <td className="so">{formatTien(l.soTien)}</td>
                  <td>{l.tenHinhThuc || 'Tiền mặt'}</td>
                  <td>{l.nguoiThu}</td>
                  <td className="viec">
                    <button type="button" onClick={() => xacNhan.mo('nop-tien', l.id)}>
                      Phiếu thu
                    </button>
                    {coQuyenGhi && !daHuy && (
                      <>
                        <button type="button" {...nutSuaHuy} onClick={() => { setDcTarget(l); setDcForm({ soTienMoi: String(l.soTien), hinhThuc: l.hinhThuc || 'TIEN_MAT', lyDo: '' }); setHuyTarget(null); }}>
                          Điều chỉnh
                        </button>
                        <button type="button" className="danger" {...nutSuaHuy} onClick={() => { setHuyTarget(l); setLyDoHuy(''); setDcTarget(null); }}>
                          Hủy
                        </button>
                      </>
                    )}
                  </td>
                </tr>
              );
            })}
            {history.trong && (
              <tr><td colSpan={7} className="trong">Chưa có giao dịch nộp tiền nào.</td></tr>
            )}
          </tbody>
        </table>
        <PhanTrang data={history} />
      </div> },
      ]} />
    </div>
  );
}
