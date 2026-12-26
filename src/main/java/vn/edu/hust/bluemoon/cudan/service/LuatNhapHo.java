package vn.edu.hust.bluemoon.cudan.service;

import static vn.edu.hust.bluemoon.cudan.service.LuatChungCuDan.ids;
import static vn.edu.hust.bluemoon.cudan.service.LuatChungCuDan.truocBienDongGanNhat;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import vn.edu.hust.bluemoon.cauhinh.db.DaLay;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.Luat;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.cudan.dto.NhapHoForm;
import vn.edu.hust.bluemoon.cudan.dto.QuanHeForm;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.service.LuatChungCuDan.KhaiQuanHe;

/** Luật của {@link NhapHoService}. */
final class LuatNhapHo {

    private LuatNhapHo() {
    }

    /** {@code hoId} là hộ được nhập, sẽ đóng lại. */
    record NhapHo(DaLay d, DbGateway db, DieuKienNgungHoatDong dieuKien, Long hoId, NhapHoForm f) implements KhaiQuanHe {
        private Ho hoNhan() {
            return d.mot(Ho.class, f.getHoDichId());
        }

        @Override
        public List<QuanHeForm> khai() {
            return f.getThanhVien();
        }

        /** Chủ hộ bên nhận giữ nguyên. */
        @Override
        public Long chuHoDaChon() {
            return null;
        }

        @Luat(truong = "hoDichId", loi = "Hộ nhận phải khác hộ được nhập", chan = true)
        boolean haiHoKhacNhau() {
            return !hoId.equals(f.getHoDichId());
        }

        @Luat(chan = true)
        String hoNhanDangHoatDong() {
            return hoNhan().lyDoDaNgungHoatDong();
        }

        @Luat(truong = "hoDichId", loi = "Hộ nhận chưa có chủ hộ")
        boolean hoNhanCoChuHo() {
            return hoNhan().getChuHoId() != null;
        }

        @Luat(truong = "thanhVien", loi = "Hộ được nhập không còn ai đang ở")
        boolean conNguoiDeNhap() {
            return !nguoi().isEmpty();
        }

        @Luat(truong = "thanhVien", loi = "Danh sách phải gồm đúng những người đang ở hộ được nhập")
        boolean khaiDungNguoiDangO() {
            return quanHe().keySet().equals(ids(nguoi()));
        }

        @Luat
        String hetNo() {
            return dieuKien.soKhoanConNo(hoId) == 0 ? null : "Hộ " + ho().getMaHo() + " còn khoản phí chưa nộp đủ";
        }

        @Luat(truong = "ngayNhap")
        String tuNgayLapCaHaiHo() {
            LocalDate ngay = NgayThang.doc(f.getNgayNhap());
            return Stream.of(ho(), hoNhan()).filter(h -> ngay.isBefore(h.getNgayLap())).findFirst()
                    .map(h -> "Ngày nhập không được trước ngày lập hộ " + h.getMaHo() + " (" + h.getNgayLap().format(NgayThang.HIEN_THI) + ")")
                    .orElse(null);
        }

        @Luat(truong = "ngayNhap")
        String ngayKhongLui() {
            return truocBienDongGanNhat(db, f.getNgayNhap(), nguoi().stream());
        }
    }
}
