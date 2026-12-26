package vn.edu.hust.bluemoon.cudan.service;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import vn.edu.hust.bluemoon.cauhinh.db.DaLay;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.Luat;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.cudan.dto.ChuyenDiForm;
import vn.edu.hust.bluemoon.cudan.dto.DoiChuHoForm;
import vn.edu.hust.bluemoon.cudan.dto.NgungHoatDongHoForm;
import vn.edu.hust.bluemoon.cudan.dto.NhanKhauForm;
import vn.edu.hust.bluemoon.cudan.dto.NhapHoForm;
import vn.edu.hust.bluemoon.cudan.dto.QuanHeForm;
import vn.edu.hust.bluemoon.cudan.dto.TachHoForm;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.BienDongDauTien;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.BienDongGanNhat;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.MaTheoCccd;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.NhanKhauCuaHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.TamTruGiaoNhau;

/**
 * Luật cần dữ liệu đang giữ mới xét được, mỗi thao tác một record, gắn vào hàm service bằng {@code @TheoLuat}.
 * Luật chỉ dựa vào form thì là annotation trên form.
 */
final class LuatCuDan {

    private LuatCuDan() {
    }

    /** Mọi thao tác trên một hộ: hộ đã đóng chỉ còn để tra cứu. */
    private interface TrenHo {
        DaLay d();
        Long hoId();

        default Ho ho() {
            return d().mot(Ho.class, hoId());
        }

        default List<NhanKhau> nguoi() {
            return d().het(NhanKhau.class);
        }

        @Luat(chan = true)
        default String hoDangHoatDong() {
            return ho().lyDoDaNgungHoatDong();
        }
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

    /** Khai quan hệ của từng người với một chủ hộ đã chọn sẵn. */
    private interface KhaiQuanHe extends TrenHo {
        List<QuanHeForm> khai();

        /** Người được phép ghi "Chủ hộ" trong danh sách; null khi không ai cả. */
        Long chuHoDaChon();

        default Map<Long, String> quanHe() {
            return QuanHeForm.theoNguoi(khai());
        }

        @Luat(truong = "thanhVien", loi = "Có người được khai nhiều lần")
        default boolean moiNguoiKhaiMotLan() {
            return khai().size() == quanHe().size();
        }

        @Luat(truong = "thanhVien", loi = "Hộ chỉ có một chủ hộ, không khai thêm chủ hộ")
        default boolean khongThemChuHo() {
            return quanHe().entrySet().stream().noneMatch(e -> NhanKhau.laChuHo(e.getValue()) && !e.getKey().equals(chuHoDaChon()));
        }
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

    /** Lịch sử phải đúng trình tự: biến động mới không được có ngày hiệu lực trước biến động gần nhất của người đó. */
    static String truocBienDongGanNhat(DbGateway db, String ngayNhap, Stream<NhanKhau> nguoi) {
        LocalDate ngay = NgayThang.doc(ngayNhap);
        return nguoi.map(nhanKhau -> db.hoi(new BienDongGanNhat(nhanKhau.getId())).filter(gan -> ngay.isBefore(gan.getNgayHieuLuc()))
                        .map(gan -> "Ngày phải từ " + gan.getNgayHieuLuc().format(NgayThang.HIEN_THI) + " trở đi (ngày "
                                + gan.getLoai().getTen().toLowerCase() + " gần nhất của " + nhanKhau.getHoTen() + ")"))
                .flatMap(Optional::stream).findFirst().orElse(null);
    }

    /** Lời báo nêu người đang giữ số này, và khi sửa phải bỏ qua chính họ, nên không viết được bằng {@code @KhongTrung}. */
    static String cccdDaCo(DbGateway db, String soCccd, Long boQuaNhanKhauId) {
        if (soCccd == null) return null;
        return db.hoi(new MaTheoCccd(soCccd, boQuaNhanKhauId)).stream().findFirst()
                .map(ma -> "Số CCCD này đã có ở nhân khẩu " + ma).orElse(null);
    }

    private static Set<Long> ids(Collection<NhanKhau> ds) {
        return ds.stream().map(NhanKhau::getId).filter(Objects::nonNull).collect(Collectors.toSet());
    }
}
