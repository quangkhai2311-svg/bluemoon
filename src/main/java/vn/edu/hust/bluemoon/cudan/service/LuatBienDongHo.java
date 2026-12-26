package vn.edu.hust.bluemoon.cudan.service;

import static vn.edu.hust.bluemoon.cudan.service.LuatChungCuDan.ids;
import static vn.edu.hust.bluemoon.cudan.service.LuatChungCuDan.truocBienDongGanNhat;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import vn.edu.hust.bluemoon.cauhinh.db.DaLay;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.Luat;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.cudan.dto.DoiChuHoForm;
import vn.edu.hust.bluemoon.cudan.dto.NgungHoatDongHoForm;
import vn.edu.hust.bluemoon.cudan.dto.QuanHeForm;
import vn.edu.hust.bluemoon.cudan.dto.TachHoForm;
import vn.edu.hust.bluemoon.cudan.service.LuatChungCuDan.KhaiQuanHe;
import vn.edu.hust.bluemoon.cudan.service.LuatChungCuDan.TrenHo;

/** Luật của {@link BienDongHoService}: đổi chủ hộ, tách hộ, ngừng hoạt động hộ. */
final class LuatBienDongHo {

    private LuatBienDongHo() {
    }

    record DoiChuHo(DaLay d, Long hoId, DoiChuHoForm f) implements KhaiQuanHe {
        @Override
        public List<QuanHeForm> khai() {
            return f.getThanhVien();
        }

        @Override
        public Long chuHoDaChon() {
            return f.getNhanKhauId();
        }

        @Luat(truong = "nhanKhauId", loi = "Người này không còn ở trong hộ", chan = true)
        boolean chuHoMoiDangO() {
            return ids(nguoi()).contains(f.getNhanKhauId());
        }

        @Luat(truong = "nhanKhauId", loi = "Người này đang là chủ hộ rồi", chan = true)
        boolean khacChuHoCu() {
            return !f.getNhanKhauId().equals(ho().getChuHoId());
        }

        @Luat(loi = "Danh sách nhân khẩu của hộ đã thay đổi, hãy tải lại trang")
        boolean khaiDungNhungNguoiConLai() {
            Set<Long> conLai = ids(nguoi());
            conLai.remove(f.getNhanKhauId());
            return quanHe().keySet().equals(conLai);
        }
    }

    /** Hộ cũ phải còn chủ hộ và ít nhất một người. */
    record TachHo(DaLay d, DbGateway db, Long hoId, TachHoForm f) implements KhaiQuanHe {
        @Override
        public List<QuanHeForm> khai() {
            return f.getThanhVien();
        }

        @Override
        public Long chuHoDaChon() {
            return f.getChuHoId();
        }

        private Set<Long> tach() {
            return quanHe().keySet();
        }

        @Luat(truong = "thanhVien", loi = "Có người không còn ở trong hộ, hãy tải lại trang")
        boolean moiNguoiDangO() {
            return ids(nguoi()).containsAll(tach());
        }

        @Luat(truong = "thanhVien", loi = "Phải còn ít nhất một người ở lại; cả hộ cùng chuyển đi thì dùng Đóng hộ")
        boolean conNguoiOLai() {
            return tach().size() < nguoi().size();
        }

        @Luat(truong = "thanhVien", loi = "Chủ hộ hiện tại không tách đi được, hãy đổi chủ hộ trước")
        boolean chuHoCuOLai() {
            return ho().getChuHoId() == null || !tach().contains(ho().getChuHoId());
        }

        @Luat(truong = "chuHoId", loi = "Chủ hộ mới phải nằm trong số người tách đi")
        boolean chuHoMoiCungTach() {
            return tach().contains(f.getChuHoId());
        }

        @Luat(truong = "ngayTach")
        String ngayKhongLui() {
            String loi = truocBienDongGanNhat(db, f.getNgayTach(), nguoi().stream().filter(n -> tach().contains(n.getId())));
            if (loi != null) return loi;
            LocalDate lap = ho().getNgayLap();
            return NgayThang.doc(f.getNgayTach()).isBefore(lap)
                    ? "Ngày tách phải từ ngày lập hộ " + lap.format(NgayThang.HIEN_THI) + " trở đi" : null;
        }
    }

    record NgungHoatDongHo(DaLay d, DbGateway db, DieuKienNgungHoatDong dieuKien, Long hoId, NgungHoatDongHoForm f) implements TrenHo {
        @Luat
        String hetNo() {
            long soNo = dieuKien.soKhoanConNo(hoId);
            return soNo == 0 ? null : "Hộ còn " + soNo + " khoản chưa nộp đủ, hãy thu hết trước khi đóng hộ";
        }

        @Luat(truong = "ngayDong")
        String tuNgayLapHo() {
            LocalDate lap = ho().getNgayLap();
            return NgayThang.doc(f.getNgayDong()).isBefore(lap)
                    ? "Ngày đóng phải từ ngày lập hộ " + lap.format(NgayThang.HIEN_THI) + " trở đi" : null;
        }

        @Luat(truong = "ngayDong")
        String ngayKhongLui() {
            return truocBienDongGanNhat(db, f.getNgayDong(), nguoi().stream());
        }
    }
}
