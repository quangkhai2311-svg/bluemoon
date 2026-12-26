import React from 'react';
import { apiFetch, formatTien } from '../api.js';
import { HienRa } from '../giaoDien.jsx';
import { ChuyenTrang } from '../PhanTrang.jsx';

/** Số phải thu từng hộ của một kỳ, và form điều chỉnh. `du` là kết quả của useTrangBaoCao. */
export default function BangPhaiThu({ du, dieuChinh, setDieuChinh, thaoTac, coQuyenPhaiThu }) {
  const { data: kyDetail, page: trang, hasNext, changePage } = du;
  const { fieldErr, setFieldErr, dangGui, setMsg, chay } = thaoTac;
  const suaDuocKy = coQuyenPhaiThu && !kyDetail.kyThu.daChot;
  const dungKy = dieuChinh?.kyId === kyDetail.kyThu.id;

  const luuDieuChinh = (e) => {
    e.preventDefault();
    if (!suaDuocKy || !dungKy || !dieuChinh) return;
    return chay(async (conO) => {
      await apiFetch(`/api/phai-thu/${dieuChinh.id}/dieu-chinh`, {
        method: 'POST', body: JSON.stringify({ soPhaiThuMoi: dieuChinh.soPhaiThuMoi, lyDo: dieuChinh.lyDo, phienBan: dieuChinh.phienBan }),
      });
      if (!conO()) return;
      setMsg(`Đã điều chỉnh số phải thu của hộ ${dieuChinh.maHo}`);
      setDieuChinh(null);
      changePage(trang);
    });
  };

  return (
    <div className="card">
      <h2>
        Bảng phải thu — {kyDetail.kyThu.tenKhoanThu}, tháng {kyDetail.kyThu.thang}/{kyDetail.kyThu.nam}
      </h2>
      {suaDuocKy && dungKy && dieuChinh && (
        <HienRa key={dieuChinh.id}>
        <form className="khung-nhap" onSubmit={luuDieuChinh}>
          <h3>Điều chỉnh số phải thu của hộ {dieuChinh.maHo}</h3>
          <div className="grid-2">
            <div className="field">
              <label htmlFor="dc-so">Số phải thu mới, đồng *</label>
              <input id="dc-so" value={dieuChinh.soPhaiThuMoi} placeholder="0 nếu miễn toàn bộ"
                     onChange={(e) => setDieuChinh({ ...dieuChinh, soPhaiThuMoi: e.target.value })} />
              {fieldErr.soPhaiThuMoi && <span className="err">{fieldErr.soPhaiThuMoi}</span>}
            </div>
            <div className="field">
              <label htmlFor="dc-ly-do">Lý do *</label>
              <input id="dc-ly-do" value={dieuChinh.lyDo} placeholder="VD: Miễn giảm theo quyết định của BQT"
                     onChange={(e) => setDieuChinh({ ...dieuChinh, lyDo: e.target.value })} />
              {fieldErr.lyDo && <span className="err">{fieldErr.lyDo}</span>}
            </div>
          </div>
          <div className="actions">
            <button type="submit" disabled={dangGui}>Lưu điều chỉnh</button>
            <button type="button" className="secondary" onClick={() => setDieuChinh(null)}>Hủy</button>
          </div>
        </form>
        </HienRa>
      )}
      <table>
        <thead>
          <tr>
            <th>Hộ</th>
            <th>Căn hộ</th>
            <th className="so">Diện tích</th>
            <th className="so">Phải thu</th>
            <th className="so">Đã thu</th>
            <th className="so">Còn thiếu</th>
            <th>Trạng thái</th>
            {suaDuocKy && <th aria-label="Thao tác" />}
          </tr>
        </thead>
        <tbody>
          {kyDetail.dsPhaiThu.map((p) => (
            <tr key={p.id}>
              <td><strong>{p.maHo}</strong> {p.nguoiDaiDien}</td>
              <td>{p.maCanHo}</td>
              <td className="so">{p.dienTich ?? '—'}</td>
              <td className="so">
                {formatTien(p.soPhaiThu)}
                {p.soTinhBanDau != null && (
                  <div className="phu" style={{ whiteSpace: 'normal' }}>Ban đầu {formatTien(p.soTinhBanDau)}. {p.lyDoDieuChinh}</div>
                )}
              </td>
              <td className="so">{formatTien(p.soDaThu)}</td>
              <td className="so"><strong>{formatTien(p.soConThieu)}</strong></td>
              <td>
                <span className={`badge ${p.trangThai === 'DA_LAP' ? 'ok' : 'off'}`}>
                  {p.trangThai === 'DA_LAP' ? 'Đã lập' : (p.lyDoChuaLap || 'Chưa lập được')}
                </span>
              </td>
              {suaDuocKy && (
                <td className="viec">
                  {p.trangThai === 'DA_LAP' && (
                    <button type="button"
                            onClick={() => { setFieldErr({}); setDieuChinh({ kyId: kyDetail.kyThu.id, id: p.id, maHo: p.maHo, soPhaiThuMoi: String(p.soPhaiThu), lyDo: '', phienBan: p.phienBan }); }}>
                      Điều chỉnh
                    </button>
                  )}
                </td>
              )}
            </tr>
          ))}
        </tbody>
      </table>
      <ChuyenTrang trang={trang} con={hasNext} onDoi={changePage} />
    </div>
  );
}
