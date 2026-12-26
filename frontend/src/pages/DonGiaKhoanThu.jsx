import React, { useState } from 'react';
import { apiFetch, formatTien } from '../api.js';

const thangCua = (ngay) => `${Number(ngay.slice(5, 7))}/${ngay.slice(0, 4)}`;

/** Lịch sử đơn giá, đổi giá theo tháng, sửa ghi chú và ngừng khoản thu. */
export default function DonGiaKhoanThu({ chiTiet, coQuyenSua, coQuyenDoiGia = coQuyenSua, onXong }) {
  const k = chiTiet.khoanThu;
  const bangGia = chiTiet.bangGia || [];
  const now = new Date();
  const [gia, setGia] = useState({ thang: now.getMonth() + 1, nam: now.getFullYear(), donGia: '' });
  const [sua, setSua] = useState({ tenKhoanThu: k.tenKhoanThu, ghiChu: k.ghiChu || '' });
  const [phienBanSua, setPhienBanSua] = useState(k.phienBan); // bản mà ô tên và ghi chú được điền từ đó; màn hình tự làm mới thì ô vẫn là bản cũ
  const [loi, setLoi] = useState({});
  const [saving, setSaving] = useState(false);

  const gui = async (url, method, body, thongBao) => {
    if (saving) return;
    setSaving(true);
    setLoi({});
    try {
      const moi = await apiFetch(url, { method, body: JSON.stringify(body) });
      setPhienBanSua(cu => (cu === body.phienBan ? moi.phienBan : cu));
      onXong(thongBao);
    } catch (e) {
      setLoi(e.loi && Object.keys(e.loi).length ? e.loi : { chung: e.message });
    } finally {
      setSaving(false);
    }
  };
  const luuThongTin = (ngungApDung, thongBao) =>
    gui(`/api/khoan-thu/${k.id}`, 'PUT', { ...sua, ngungApDung, phienBan: phienBanSua }, thongBao);

  return (
    <div style={{ marginBottom: 16 }}>
      {loi.chung && <div className="alert error">{loi.chung}</div>}
      {k.loai === 'BAT_BUOC' && (
        <>
          <h3>Đơn giá đã áp dụng</h3>
          <table>
            <thead><tr><th>Áp dụng từ kỳ</th><th className="so">Đơn giá</th><th>Người đặt</th></tr></thead>
            <tbody>
              {bangGia.map((g) => (
                <tr key={g.tuThang || 'dau'}>
                  <td>{g.tuThang ? `Tháng ${thangCua(g.tuThang)}` : 'Ban đầu'}</td>
                  <td className="so">{formatTien(g.donGia)}</td>
                  <td>{g.nguoiDat}</td>
                </tr>
              ))}
            </tbody>
          </table>
          {coQuyenDoiGia && (
            <form className="khung-nhap" style={{ marginTop: 20 }} onSubmit={(e) => {
              e.preventDefault();
              gui(`/api/khoan-thu/${k.id}/don-gia`, 'POST',
                { thang: Number(gia.thang), nam: Number(gia.nam), donGia: gia.donGia, phienBan: k.phienBan },
                `Đơn giá mới áp dụng từ kỳ tháng ${gia.thang}/${gia.nam}, các kỳ đã lập không đổi`);
            }}>
              <h3>Đổi đơn giá</h3>
              <div className="grid-2">
                <div className="field">
                  <label htmlFor="gia-moi">Đơn giá mới, đồng *</label>
                  <input id="gia-moi" value={gia.donGia} placeholder="VD: 8.000"
                         onChange={(e) => setGia({ ...gia, donGia: e.target.value })} />
                  {loi.donGia && <span className="err">{loi.donGia}</span>}
                </div>
                <div className="field">
                  <label htmlFor="gia-thang">Từ tháng *</label>
                  <input id="gia-thang" type="number" min="1" max="12" value={gia.thang}
                         onChange={(e) => setGia({ ...gia, thang: e.target.value })} />
                  {loi.thang && <span className="err">{loi.thang}</span>}
                </div>
                <div className="field">
                  <label htmlFor="gia-nam">Năm *</label>
                  <input id="gia-nam" type="number" min="2000" max="2100" value={gia.nam}
                         onChange={(e) => setGia({ ...gia, nam: e.target.value })} />
                  {loi.nam && <span className="err">{loi.nam}</span>}
                </div>
              </div>
              <div className="actions"><button type="submit" disabled={saving}>Lưu đơn giá</button></div>
            </form>
          )}
        </>
      )}
      {coQuyenSua && (
        <form className="khung-nhap" onSubmit={(e) => { e.preventDefault(); luuThongTin(k.ngungApDung, 'Đã lưu khoản thu'); }}>
          <h3>Thông tin khoản thu</h3>
          <div className="grid-2">
            <div className="field">
              <label htmlFor="kt-ten">Tên khoản thu *</label>
              <input id="kt-ten" value={sua.tenKhoanThu} onChange={(e) => setSua({ ...sua, tenKhoanThu: e.target.value })} />
              {loi.tenKhoanThu && <span className="err">{loi.tenKhoanThu}</span>}
            </div>
            <div className="field">
              <label htmlFor="kt-ghi-chu">Ghi chú</label>
              <input id="kt-ghi-chu" value={sua.ghiChu} onChange={(e) => setSua({ ...sua, ghiChu: e.target.value })} />
              {loi.ghiChu && <span className="err">{loi.ghiChu}</span>}
            </div>
          </div>
          <div className="actions">
            <button type="submit" disabled={saving}>Lưu thông tin</button>
            <button type="button" className="secondary" disabled={saving}
                    onClick={() => luuThongTin(!k.ngungApDung, k.ngungApDung ? 'Đã áp dụng lại khoản thu' : 'Đã ngừng khoản thu, các kỳ đã lập vẫn thu tiếp')}>
              {k.ngungApDung ? 'Áp dụng lại' : 'Ngừng áp dụng'}
            </button>
          </div>
        </form>
      )}
    </div>
  );
}
