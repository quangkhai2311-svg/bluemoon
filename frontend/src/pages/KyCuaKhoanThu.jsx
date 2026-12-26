import { useLanCuoi, ChiaTrang } from '../PhanTrang.jsx';
import React, { useLayoutEffect, useState } from 'react';
import { apiFetch, formatTien } from '../api.js';
import { hienNgay } from '../ngayGio.js';

/**
 * Lập, lập lại, chốt, mở chốt và hủy kỳ của một khoản bắt buộc.
 * Tháng, năm đang gõ do trang giữ, để chuyển sang khoản khác vẫn còn mà lập tiếp.
 */
export default function KyCuaKhoanThu({
  chiTiet, kyForm, setKyForm, thaoTac, onTaiLai, onXemKy, onDaHuy, onDaDoiChot,
  coQuyenLapKy, coQuyenLapLai, coQuyenChotKy, coQuyenMoChot, coQuyenHuyKy, coQuyenXemPhaiThu,
}) {
  const { fieldErr, dangGui, setMsg, setErr, setFieldErr, danhDau, chay } = thaoTac;
  const [xemTruoc, setXemTruoc] = useState(null);

  const hoi = useLanCuoi();
  // useLayoutEffect: xong trước khi kỳ mới hiện ra, không hủy nhầm lần "Xem trước" vừa bấm.
  useLayoutEffect(() => {
    hoi();
    setXemTruoc(null);
  }, [hoi, chiTiet, kyForm.thang, kyForm.nam]);
  const daChot = xemTruoc?.daLap && chiTiet.dsKy.some(ky =>
    ky.thang === xemTruoc.thang && ky.nam === xemTruoc.nam && ky.daChot);

  const lapKy = (e) => {
    e.preventDefault();
    return chay(async (conO) => {
      const kq = await apiFetch(`/api/khoan-thu/${chiTiet.khoanThu.id}/ky`, {
        method: 'POST',
        body: JSON.stringify({ thang: Number(kyForm.thang), nam: Number(kyForm.nam), hanNop: kyForm.hanNop }),
      });
      if (!conO()) return;
      setMsg(`Kỳ ${kq.kyThu.thang}/${kq.kyThu.nam}: lập mới ${kq.lapMoi}, giữ nguyên ${kq.giuNguyen}, chưa lập được ${kq.chuaLapDuoc}`);
      setXemTruoc(null);
      onTaiLai();
      onXemKy(kq.kyThu.id);
    });
  };

  const lapLai = (kyId) => chay(async (conO) => {
    const kq = await apiFetch(`/api/ky-thu/${kyId}/lap-lai`, { method: 'POST' });
    if (!conO()) return;
    setMsg(`Đã lập lại: bổ sung ${kq.lapMoi} hộ, giữ nguyên ${kq.giuNguyen}, chưa lập được ${kq.chuaLapDuoc}`);
    onXemKy(kyId);
  }, { theoO: false });

  const soatKy = async () => {
    setErr('');
    setFieldErr({});
    setXemTruoc(null);
    const conMoi = hoi();
    const conO = danhDau();
    try {
      const params = new URLSearchParams({ thang: kyForm.thang, nam: kyForm.nam });
      const kq = await apiFetch(`/api/khoan-thu/${chiTiet.khoanThu.id}/xem-truoc?${params}`);
      if (conMoi() && conO()) setXemTruoc(kq);
    } catch (e) {
      if (!conMoi() || !conO()) return;
      setErr(e.message);
      setFieldErr(e.loi || {});
    }
  };

  const huyKy = (ky) => chay(async (conO, lyDo) => {
    await apiFetch(`/api/ky-thu/${ky.id}/huy`, { method: 'POST', body: JSON.stringify({ lyDo }) });
    if (!conO()) return;
    setMsg(`Đã hủy kỳ tháng ${ky.thang}/${ky.nam}`);
    setXemTruoc(null);
    onDaHuy();
  }, {
    theoO: false,
    hoi: () => {
      const lyDo = window.prompt(`Lý do hủy kỳ tháng ${ky.thang}/${ky.nam} (xóa số phải thu của mọi hộ trong kỳ):`);
      return lyDo?.trim() ? lyDo : null;
    },
  });

  const chotKy = (kyId) => chay(async (conO) => {
    const ky = await apiFetch(`/api/ky-thu/${kyId}/chot`, { method: 'POST' });
    if (!conO()) return;
    setMsg(`Đã chốt sổ kỳ tháng ${ky.thang}/${ky.nam}. Phiếu thu của kỳ này không sửa, hủy được nữa`);
    onDaDoiChot(kyId, true);
  }, { theoO: false });

  const moChotKy = (ky) => chay(async (conO) => {
    await apiFetch(`/api/ky-thu/${ky.id}/mo-chot`, { method: 'POST' });
    if (!conO()) return;
    setMsg(`Đã mở lại sổ kỳ tháng ${ky.thang}/${ky.nam}`);
    onDaDoiChot(ky.id, false);
  }, {
    theoO: false,
    hoi: () => window.confirm(`Mở lại sổ kỳ tháng ${ky.thang}/${ky.nam}? Phiếu thu của kỳ này sẽ sửa, hủy được trở lại. Việc này được ghi vào nhật ký.`),
  });

  return (
    <>
      {coQuyenLapKy && !chiTiet.khoanThu.ngungApDung && (
        <form className="khung-nhap" onSubmit={lapKy}>
          <h3>Lập kỳ thu</h3>
          <div className="grid-2">
            <div className="field">
              <label>Tháng *</label>
              <input type="number" min="1" max="12" value={kyForm.thang} onChange={(e) => setKyForm({ ...kyForm, thang: e.target.value })} />
              {fieldErr.thang && <span className="err">{fieldErr.thang}</span>}
            </div>
            <div className="field">
              <label>Năm *</label>
              <input type="number" min="2000" max="2100" value={kyForm.nam} onChange={(e) => setKyForm({ ...kyForm, nam: e.target.value })} />
              {fieldErr.nam && <span className="err">{fieldErr.nam}</span>}
            </div>
            <div className="field">
              <label>Hạn nộp</label>
              <input type="date" value={kyForm.hanNop} onChange={(e) => setKyForm({ ...kyForm, hanNop: e.target.value })} />
              {fieldErr.hanNop && <span className="err">{fieldErr.hanNop}</span>}
            </div>
          </div>
          <div className="actions">
            <button type="submit" disabled={dangGui}>Lập kỳ thu</button>
            {coQuyenXemPhaiThu && <button type="button" className="secondary" onClick={soatKy}>Xem trước</button>}
          </div>
          {xemTruoc && (
            <div className="alert" style={{ background: '#fff', margin: '16px 0 0' }}>
              <strong>Dự kiến tháng {xemTruoc.thang}/{xemTruoc.nam}:</strong> đơn giá {formatTien(xemTruoc.donGia)},{' '}
              {xemTruoc.soHoLapDuoc} hộ, tổng {formatTien(xemTruoc.tongDuKien)}.
              {xemTruoc.kyTruoc && (
                <> Tháng trước: đơn giá {formatTien(xemTruoc.kyTruoc.donGia)}, tổng {formatTien(xemTruoc.kyTruoc.phaiThu)}.</>
              )}
              {xemTruoc.soHoThieuDienTich > 0 && (
                <div>
                  {xemTruoc.soHoThieuDienTich} hộ chưa lập được vì căn hộ thiếu diện tích: {xemTruoc.canThieuDienTich.join(', ')}
                  {xemTruoc.soHoThieuDienTich > xemTruoc.canThieuDienTich.length && '…'}
                </div>
              )}
              {daChot && <div>Kỳ đã chốt sổ. Số liệu giữ nguyên theo sổ đã chốt.</div>}
              {xemTruoc.daLap && !daChot && <div>Kỳ này đã lập rồi. Lập nữa chỉ bổ sung hộ còn thiếu, hộ đã lập giữ nguyên.</div>}
            </div>
          )}
        </form>
      )}
      <ChiaTrang ds={chiTiet.dsKy}>{(dong) => (
<table>
        <thead>
          <tr>
            <th>Kỳ</th>
            <th className="so">Đơn giá</th>
            <th>Hạn nộp</th>
            <th>Người lập</th>
            <th aria-label="Thao tác" />
          </tr>
        </thead>
        <tbody>
          {dong.map((ky) => (
            <tr key={ky.id}>
              <td>
                <strong>Tháng {ky.thang}/{ky.nam}</strong>{ky.daChot && <span className="badge">, đã chốt sổ</span>}
              </td>
              <td className="so">{formatTien(ky.donGia)}</td>
              <td>{hienNgay(ky.hanNop)}</td>
              <td>{ky.nguoiLap}</td>
              <td className="viec">
                {coQuyenXemPhaiThu && <button className="secondary sm" onClick={() => onXemKy(ky.id)}>Bảng phải thu</button>}
                {ky.daChot && coQuyenMoChot && <button className="secondary sm" disabled={dangGui} onClick={() => moChotKy(ky)}>Mở chốt</button>}
                {!ky.daChot && (
                  <>
                    {coQuyenLapLai && <button className="sm" disabled={dangGui} onClick={() => lapLai(ky.id)}>Lập lại</button>}
                    {coQuyenChotKy && <button className="secondary sm" disabled={dangGui} onClick={() => chotKy(ky.id)}>Chốt sổ</button>}
                    {coQuyenHuyKy && <button className="danger sm" disabled={dangGui} onClick={() => huyKy(ky)}>Hủy kỳ</button>}
                  </>
                )}
              </td>
            </tr>
          ))}
          {chiTiet.dsKy.length === 0 && (
            <tr><td colSpan={5} className="trong">Chưa lập kỳ thu nào.</td></tr>
          )}
        </tbody>
      </table>
      )}</ChiaTrang>
    </>
  );
}
