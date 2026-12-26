import React, { useCallback, useEffect, useRef, useState } from 'react';
import { apiFetch, formatTien } from '../api.js';
import { useTrangBaoCao } from '../PhanTrang.jsx';
import { useMotLan } from '../motLan.js';
import { useThaoTac } from '../thaoTac.js';
import { usePhieuXacNhan } from '../PhieuXacNhan.jsx';
import BangPhaiThu from './BangPhaiThu.jsx';
import DonGiaKhoanThu from './DonGiaKhoanThu.jsx';
import DotDongGop from './DotDongGop.jsx';
import KyCuaKhoanThu from './KyCuaKhoanThu.jsx';
import TaoKhoanThu from './TaoKhoanThu.jsx';

/** Danh mục khoản thu, và kỳ thu hoặc đợt đóng góp của khoản đang chọn. Trang giữ khoản đang chọn; mỗi khối tự gọi máy chủ. */
export default function KhoanThuPage({
  coQuyenXuat,
  coQuyenSua,
  coQuyenPhaiThu,
  coQuyenDongGop,
  coQuyenLapKy = coQuyenSua && coQuyenPhaiThu,
  coQuyenLapLai = coQuyenSua && coQuyenPhaiThu,
  coQuyenChotKy = coQuyenSua && coQuyenPhaiThu,
  coQuyenHuyKy = coQuyenSua && coQuyenPhaiThu,
  coQuyenMoDot = coQuyenSua,
  coQuyenMoChot = false,
  coQuyenDoiGia = coQuyenSua,
  coQuyenXemKy = true,
  coQuyenXemPhaiThu = true,
  coQuyenXemDot = true,
  coQuyenXemDongGop = true,
  liveTick,
}) {
  const [list, setList] = useState([]);
  const [selected, setSelected] = useState(null);
  const [detail, setDetail] = useState(null);
  const now = new Date();
  // Ở đây chứ không ở khối con: chuyển sang khoản khác thì khối con mất, còn chữ đang gõ phải còn.
  const [kyForm, setKyForm] = useState({ thang: now.getMonth() + 1, nam: now.getFullYear(), hanNop: '' });
  const [dotForm, setDotForm] = useState({ tenDot: '', ngayBatDau: '', ngayKetThuc: '' });
  const [dangMoDot, motLanMoDot] = useMotLan();
  const [kyIdDangChon, setKyIdDangChon] = useState(null);
  const [dieuChinh, setDieuChinh] = useState(null);
  const listAbortRef = useRef(null);
  const thaoTac = useThaoTac();
  const { msg, setMsg, err, setErr, dangChon } = thaoTac;
  const xacNhan = usePhieuXacNhan({ coQuyenIn: coQuyenDongGop, onError: setErr });
  const bangPhaiThu = useTrangBaoCao(null, liveTick, 'dsPhaiThu', setErr);
  const { data: kyDetail, load } = bangPhaiThu;

  const loadList = useCallback(async () => {
    listAbortRef.current?.abort();
    const ctrl = new AbortController();
    listAbortRef.current = ctrl;
    try {
      const rows = await apiFetch('/api/khoan-thu', { signal: ctrl.signal });
      if (!ctrl.signal.aborted) setList(rows);
    } catch (e) {
      if (!ctrl.signal.aborted) setErr(e.message);
    }
  }, []);

  function loadDetail(id) {
    if (dangChon.current?.id !== id) {
      dangChon.current = { id };
      setSelected(null);
      xacNhan.dong();
      setDieuChinh(null);
      setKyIdDangChon(null);
      load(null);
    }
    setDetail({ id });
  }

  function loadKy(id) {
    // Hết hiệu lực cả phản hồi của thao tác điều chỉnh đã gửi ở kỳ trước.
    dangChon.current = { ...dangChon.current, kyId: id };
    setKyIdDangChon(id);
    setDieuChinh(null);
    load(`/api/ky-thu/${id}`);
  }

  useEffect(() => {
    loadList();
    return () => listAbortRef.current?.abort();
  }, [loadList, liveTick]);

  useEffect(() => {
    if (!detail) return;
    const ctrl = new AbortController();
    apiFetch(`/api/khoan-thu/${detail.id}`, { signal: ctrl.signal })
      .then(data => { if (!ctrl.signal.aborted) setSelected(data); })
      .catch(e => { if (!ctrl.signal.aborted) setErr(e.message); });
    return () => ctrl.abort();
  }, [detail, liveTick]);

  const taiLai = () => loadDetail(selected.khoanThu.id);
  const daDoiChot = (kyId, daChot) => {
    if (daChot) setDieuChinh(null);
    taiLai();
    if (kyDetail?.kyThu?.id === kyId) loadKy(kyId);
  };

  return (
    <div>
      <div className="page-header">
        <h1>Khoản thu &amp; Kỳ thu (US-008, US-009)</h1>
      </div>

      {msg && <div className="alert success">{msg}</div>}
      {err && <div className="alert error">{err}</div>}
      {xacNhan.khung}

      {coQuyenSua && <TaoKhoanThu thaoTac={thaoTac} onDaTao={loadList} onChon={loadDetail} />}

      <div className="card">
        <h2>Danh mục khoản thu ({list.length})</h2>
        <table>
          <thead>
            <tr>
              <th>Mã</th>
              <th>Tên khoản thu</th>
              <th>Loại</th>
              <th>Cách tính</th>
              <th>Đơn giá</th>
              <th>Chi tiết</th>
            </tr>
          </thead>
          <tbody>
            {list.map((k) => (
              <tr key={k.id}>
                <td><strong>{k.maKhoanThu}</strong></td>
                <td>{k.tenKhoanThu}{k.ngungApDung && <> <span className="badge off">Đã ngừng</span></>}</td>
                <td><span className="badge">{k.tenLoai}</span></td>
                <td>{k.tenCachTinh || '—'}</td>
                <td>{k.donGia ? formatTien(k.donGia) : '—'}</td>
                <td>
                  {(k.loai === 'BAT_BUOC' ? coQuyenXemKy : coQuyenXemDot) && (
                    <button className="secondary sm" onClick={() => loadDetail(k.id)}>
                      Xem kỳ / đợt
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {selected && (
        <div className="card">
          <h2>
            {selected.khoanThu.maKhoanThu} — {selected.khoanThu.tenKhoanThu} ({selected.khoanThu.tenLoai})
          </h2>

          <DonGiaKhoanThu key={`DonGiaKhoanThu-${selected.khoanThu.id}`} chiTiet={selected} coQuyenSua={coQuyenSua} coQuyenDoiGia={coQuyenDoiGia}
                          onXong={(thongBao) => { setErr(''); setMsg(thongBao); loadList(); taiLai(); }} />

          {selected.khoanThu.loai === 'BAT_BUOC' ? (
            <KyCuaKhoanThu key={`KyCuaKhoanThu-${selected.khoanThu.id}`} chiTiet={selected} kyForm={kyForm} setKyForm={setKyForm} thaoTac={thaoTac}
                           onTaiLai={taiLai} onXemKy={loadKy} onDaHuy={() => { load(null); taiLai(); }} onDaDoiChot={daDoiChot}
                           coQuyenLapKy={coQuyenLapKy} coQuyenLapLai={coQuyenLapLai} coQuyenChotKy={coQuyenChotKy}
                           coQuyenMoChot={coQuyenMoChot} coQuyenHuyKy={coQuyenHuyKy} coQuyenXemPhaiThu={coQuyenXemPhaiThu} />
          ) : (
            <DotDongGop key={`DotDongGop-${selected.khoanThu.id}`} chiTiet={selected} dotForm={dotForm} setDotForm={setDotForm}
                        dangMo={dangMoDot} motLanMo={motLanMoDot} thaoTac={thaoTac} xacNhan={xacNhan} liveTick={liveTick} onTaiLai={taiLai}
                        coQuyenMoDot={coQuyenMoDot} coQuyenXuat={coQuyenXuat} coQuyenDongGop={coQuyenDongGop} coQuyenXemDongGop={coQuyenXemDongGop} />
          )}
        </div>
      )}

      {kyDetail && kyDetail.kyThu.id === kyIdDangChon && (
        <BangPhaiThu du={bangPhaiThu} dieuChinh={dieuChinh} setDieuChinh={setDieuChinh} thaoTac={thaoTac} coQuyenPhaiThu={coQuyenPhaiThu} />
      )}
    </div>
  );
}
