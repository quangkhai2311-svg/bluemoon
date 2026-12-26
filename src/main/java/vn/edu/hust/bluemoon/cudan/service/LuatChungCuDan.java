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
import vn.edu.hust.bluemoon.cudan.dto.QuanHeForm;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.BienDongGanNhat;

/**
 * Phần dùng chung của các lớp luật cư dân ({@code LuatBienDongHo}, {@code LuatNhapHo}, {@code LuatNhanKhau}, {@code LuatTamTru}).
 * Luật cần dữ liệu đang giữ mới xét được thì mỗi thao tác một record, gắn vào hàm service bằng {@code @TheoLuat}.
 * Luật chỉ dựa vào form thì là annotation trên form.
 */
final class LuatChungCuDan {

    private LuatChungCuDan() {
    }

    /** Mọi thao tác trên một hộ: hộ đã đóng chỉ còn để tra cứu. */
    interface TrenHo {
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

    /** Khai quan hệ của từng người với một chủ hộ đã chọn sẵn. */
    interface KhaiQuanHe extends TrenHo {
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

    /** Lịch sử phải đúng trình tự: biến động mới không được có ngày hiệu lực trước biến động gần nhất của người đó. */
    static String truocBienDongGanNhat(DbGateway db, String ngayNhap, Stream<NhanKhau> nguoi) {
        LocalDate ngay = NgayThang.doc(ngayNhap);
        return nguoi.map(nhanKhau -> db.hoi(new BienDongGanNhat(nhanKhau.getId())).filter(gan -> ngay.isBefore(gan.getNgayHieuLuc()))
                        .map(gan -> "Ngày phải từ " + gan.getNgayHieuLuc().format(NgayThang.HIEN_THI) + " trở đi (ngày "
                                + gan.getLoai().getTen().toLowerCase() + " gần nhất của " + nhanKhau.getHoTen() + ")"))
                .flatMap(Optional::stream).findFirst().orElse(null);
    }

    static Set<Long> ids(Collection<NhanKhau> ds) {
        return ds.stream().map(NhanKhau::getId).filter(Objects::nonNull).collect(Collectors.toSet());
    }
}
