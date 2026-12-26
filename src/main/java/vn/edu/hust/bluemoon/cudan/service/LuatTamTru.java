package vn.edu.hust.bluemoon.cudan.service;

import vn.edu.hust.bluemoon.cauhinh.db.DaLay;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.Luat;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.service.LuatChungCuDan.TrenHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.TamTruGiaoNhau;

/** Luật của {@link TamTruService}. */
final class LuatTamTru {

    private LuatTamTru() {
    }

    /** US-006 AC3: hai đợt của một người không chồng nhau. */
    record GhiTamTru(DaLay d, DbGateway db, Long hoId, TamTruForm f) {
        @Luat(truong = "nhanKhauId", loi = "Nhân khẩu không còn ở trong hộ này", chan = true)
        boolean dangOHoNay() {
            return d.mot(NhanKhau.class, f.getNhanKhauId()).dangOHo(hoId);
        }

        @Luat(truong = "tuNgay")
        String khongTrungDotKhac() {
            return db.hoi(new TamTruGiaoNhau(f.getNhanKhauId(), hoId, NgayThang.doc(f.getTuNgay()), NgayThang.doc(f.getDenNgay())))
                    .stream().findFirst()
                    .map(t -> "Trùng thời gian với đợt " + t.getLoai().getTen().toLowerCase() + " từ "
                            + t.getTuNgay().format(NgayThang.HIEN_THI) + " đến " + t.getDenNgay().format(NgayThang.HIEN_THI))
                    .orElse(null);
        }
    }

    record KetThucTamTru(DaLay d, Long hoId, Long id) implements TrenHo {
        @Luat(loi = "Không tìm thấy đợt tạm trú, tạm vắng của hộ này", khongTimThay = true)
        boolean dotCuaHoNay() {
            return d.mot(TamTruTamVang.class, id).getHo().getId().equals(hoId);
        }

        @Luat(loi = "Nhân khẩu không còn ở trong hộ này")
        boolean nguoiConOHo() {
            return d.mot(TamTruTamVang.class, id).getNhanKhau().dangOHo(hoId);
        }
    }
}
