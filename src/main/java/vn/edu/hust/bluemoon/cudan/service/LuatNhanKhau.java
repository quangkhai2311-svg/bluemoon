package vn.edu.hust.bluemoon.cudan.service;

import static vn.edu.hust.bluemoon.cudan.service.LuatChungCuDan.truocBienDongGanNhat;

import java.time.LocalDate;
import java.util.Optional;
import java.util.stream.Stream;
import vn.edu.hust.bluemoon.cauhinh.db.DaLay;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.Luat;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.cudan.dto.ChuyenDiForm;
import vn.edu.hust.bluemoon.cudan.dto.NhanKhauForm;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.cudan.service.LuatChungCuDan.TrenHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.BienDongDauTien;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.MaTheoCccd;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.NhanKhauCuaHo;

/** Luật của {@link NhanKhauService}: thêm, sửa, chuyển đến, chuyển đi. */
final class LuatNhanKhau {

    private LuatNhanKhau() {
    }

    /** Ghi hồ sơ một người của hộ. Hộ chưa có chủ hộ thì người khai "Chủ hộ" sẽ là chủ hộ. */
    private interface GhiMotNguoi extends TrenHo {
        NhanKhauForm f();

        default Long nhanKhauId() {
            return null;
        }

        @Luat(truong = "quanHeChuHo", loi = "Hộ đã có chủ hộ, muốn đổi thì dùng Đổi chủ hộ")
        default boolean khongThemChuHo() {
            Long chuHo = ho().getChuHoId();
            return chuHo == null || chuHo.equals(nhanKhauId()) || !NhanKhau.laChuHo(f().getQuanHeChuHo());
        }
    }

    record ThemNguoi(DaLay d, DbGateway db, Long hoId, NhanKhauForm f) implements GhiMotNguoi {
        @Luat(truong = "soCccd")
        String cccdChuaAiDung() {
            return cccdDaCo(db, f.getSoCccd(), null);
        }
    }

    record SuaNguoi(DaLay d, DbGateway db, Long hoId, Long nhanKhauId, NhanKhauForm f) implements GhiMotNguoi {
        @Luat(loi = "Không tìm thấy nhân khẩu đang ở trong hộ", khongTimThay = true)
        boolean dangOHoNay() {
            return d.mot(NhanKhau.class, nhanKhauId).dangOHo(hoId);
        }

        @Luat(truong = "soCccd")
        String cccdChuaAiDung() {
            return cccdDaCo(db, f.getSoCccd(), nhanKhauId);
        }

        @Luat(truong = "ngaySinh", loi = "Ngày sinh không được sau biến động đầu tiên đã ghi của người này")
        boolean sinhTruocBienDongDauTien() {
            LocalDate sinh = NgayThang.doc(f.getNgaySinh());
            return sinh.equals(d.mot(NhanKhau.class, nhanKhauId).getNgaySinh()) // không đổi thì khỏi đọc thêm bảng biến động
                    || db.hoi(new BienDongDauTien(nhanKhauId)).filter(b -> b.getNgayHieuLuc().isBefore(sinh)).isEmpty();
        }
    }

    /** Người mới, hoặc người đã chuyển đi khỏi hộ trước nay quay lại. */
    record ChuyenDen(DaLay d, DbGateway db, Long hoId, NhanKhauForm f) implements GhiMotNguoi {
        private Optional<NhanKhau> nguoiCu() {
            return nguoi().stream().findFirst();
        }

        @Luat(truong = "soCccd")
        String cccdChuaAiDung() {
            return nguoiCu().isPresent() ? null : cccdDaCo(db, f.getSoCccd(), null);
        }

        @Luat(truong = "maNhanKhau")
        String daRoiHoTruoc() {
            return nguoiCu().filter(n -> n.getTrangThai() == TrangThaiCuTru.DANG_O)
                    .map(n -> "Người này đang ở hộ " + n.getHo().getMaHo() + ", cần ghi chuyển đi trước").orElse(null);
        }

        @Luat(truong = "ngayChuyenDen")
        String ngayKhongLui() {
            return truocBienDongGanNhat(db, f.getNgayChuyenDen(), nguoiCu().stream());
        }

        @Luat(truong = "ngayChuyenDen", loi = "Ngày chuyển đến phải từ ngày lập hộ trở đi")
        boolean tuNgayLapHo() {
            return !NgayThang.doc(f.getNgayChuyenDen()).isBefore(ho().getNgayLap());
        }

        @Luat(truong = "ngayChuyenDen")
        String tuNgaySinh() {
            LocalDate sinh = nguoiCu().map(NhanKhau::getNgaySinh).orElseGet(() -> NgayThang.doc(f.getNgaySinh()));
            LocalDate ngay = NgayThang.doc(f.getNgayChuyenDen());
            return sinh != null && ngay != null && ngay.isBefore(sinh)
                    ? "Ngày chuyển đến phải từ ngày sinh " + sinh.format(NgayThang.HIEN_THI) + " trở đi" : null;
        }
    }

    /** Còn người ở lại thì phải có chủ hộ mới trước; người cuối cùng đi thì hộ trống, chỉ còn chờ đóng. */
    record ChuyenDi(DaLay d, DbGateway db, Long hoId, Long nhanKhauId, ChuyenDiForm f) {
        private Ho ho() {
            return d.mot(Ho.class, hoId);
        }

        private NhanKhau nhanKhau() {
            return d.mot(NhanKhau.class, nhanKhauId);
        }

        private boolean laChuHo() {
            return nhanKhauId.equals(ho().getChuHoId());
        }

        @Luat(loi = "Không tìm thấy nhân khẩu trong hộ", khongTimThay = true)
        boolean thuocHoNay() {
            return nhanKhau().getHo().getId().equals(ho().getId());
        }

        @Luat(truong = "maNhanKhau", loi = "Người này không còn ở trong hộ", chan = true)
        boolean dangO() {
            return nhanKhau().getTrangThai() == TrangThaiCuTru.DANG_O;
        }

        @Luat(truong = "maNhanKhau", chan = true,
                loi = "Người này đang là chủ hộ, hãy đổi chủ hộ trước (cả hộ cùng chuyển đi thì dùng Đóng hộ)")
        boolean chuHoDiSauCung() {
            return !laChuHo() || db.hoi(NhanKhauCuaHo.dangO(hoId)).size() <= 1;
        }

        @Luat(truong = "ngayChuyenDi")
        String ngayKhongLui() {
            return truocBienDongGanNhat(db, f.getNgayChuyenDi(), Stream.of(nhanKhau()));
        }

        /** Service chọn canSua hay canDua theo lần đọc trước khi giữ hộ; hộ đổi chủ đúng lúc đó thì lựa chọn ấy sai. */
        @Luat(loi = "Hộ vừa đổi chủ hộ, hãy tải lại trang")
        boolean chuHoChuaDoi() {
            return !laChuHo() || d.duocSua(ho());
        }
    }

    /** Lời báo nêu người đang giữ số này, và khi sửa phải bỏ qua chính họ, nên không viết được bằng {@code @KhongTrung}. */
    static String cccdDaCo(DbGateway db, String soCccd, Long boQuaNhanKhauId) {
        if (soCccd == null) return null;
        return db.hoi(new MaTheoCccd(soCccd, boQuaNhanKhauId)).stream().findFirst()
                .map(ma -> "Số CCCD này đã có ở nhân khẩu " + ma).orElse(null);
    }
}
