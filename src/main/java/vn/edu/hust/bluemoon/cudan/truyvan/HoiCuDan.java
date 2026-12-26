package vn.edu.hust.bluemoon.cudan.truyvan;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import vn.edu.hust.bluemoon.cauhinh.db.CauHoi;
import vn.edu.hust.bluemoon.cauhinh.db.SeTroToi;
import vn.edu.hust.bluemoon.cauhinh.db.KhongCanHoiLai;
import vn.edu.hust.bluemoon.cauhinh.db.Lenh;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.cudan.dto.CanHoDto;
import vn.edu.hust.bluemoon.cudan.dto.HoDto;
import vn.edu.hust.bluemoon.cudan.dto.HoLapKy;
import vn.edu.hust.bluemoon.cudan.dto.HoXuatDto;
import vn.edu.hust.bluemoon.cudan.dto.SoHoTheoDienTich;
import vn.edu.hust.bluemoon.cudan.dto.TraCuuNhanKhauDto;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;

/** Mọi điều service hỏi được về căn hộ, hộ, nhân khẩu, tạm trú. Mã so không phân biệt hoa thường. */
public final class HoiCuDan {

    private HoiCuDan() {
    }

    // ---- Căn hộ ----
    public record SoCanHo() implements CauHoi<Long> {}
    public record CanHoCoThat(Long id) implements CauHoi<Boolean> {}
    public record MaCanHoDaCo(String ma) implements CauHoi<Boolean> {}
    public record MoiCanHo() implements CauHoi<List<CanHo>> {}
    public record DanhSachCanHo(Pageable trang) implements CauHoi<List<CanHoDto>> {}
    /** Căn chưa có hộ nào đang ở, để chọn khi thêm hộ. Từ khóa trống thì lấy hết. */
    public record CanHoTrong(String tuKhoa, Pageable trang) implements CauHoi<List<CanHoDto>> {
        public CanHoTrong {
            tuKhoa = Chuoi.mauChua(tuKhoa);
        }
    }
    public record ThongTinCanHo(Long id) implements CauHoi<Optional<CanHoDto>> {}

    // ---- Hộ ----
    public record MaHoDaCo(String ma) implements CauHoi<Boolean> {}
    /** Căn hộ đang có một hộ hoạt động. */
    public record CanHoDangCoHo(Long canHoId) implements CauHoi<Boolean> {}
    public record HoCoThat(Long id) implements CauHoi<Boolean> {}
    public record LaChuHo(Long hoId, Long nhanKhauId) implements CauHoi<Boolean> {}
    public record SoHoDangO() implements CauHoi<Long> {}
    public record SoHoTheoTungDienTich() implements CauHoi<List<SoHoTheoDienTich>> {}
    /** Mã những căn đang có người ở mà chưa có diện tích. */
    public record CanThieuDienTich(Pageable trang) implements CauHoi<List<String>> {}
    public record MoiHo() implements CauHoi<List<Ho>> {}
    public record DanhSachHo(Pageable trang) implements CauHoi<List<HoDto>> {}

    public record HoDungMa(String ma, Pageable trang) implements CauHoi<List<HoDto>> {
        public HoDungMa {
            ma = Chuoi.ma(ma);
        }
    }

    public record HoDauMa(String dauMa, Pageable trang) implements CauHoi<List<HoDto>> {
        public HoDauMa {
            dauMa = Chuoi.thoatLike(Chuoi.ma(dauMa)) + "%";
        }
    }

    /** Từ khóa nằm trong mã hộ, mã căn hộ hoặc tên người đại diện. */
    public record HoChua(String tuKhoa, Pageable trang) implements CauHoi<List<HoDto>> {
        public HoChua {
            tuKhoa = Chuoi.mauChua(tuKhoa);
        }
    }

    /** Lô kế tiếp sau {@code sauId}, theo đúng điều kiện lọc của danh sách hộ. */
    public record LoHoDeXuat(Long sauId, String mau, boolean chiMaHo, Pageable trang) implements CauHoi<List<HoXuatDto>> {
        public static LoHoDeXuat dungMa(Long sauId, String ma, Pageable trang) {
            return new LoHoDeXuat(sauId, chiMa(ma), true, trang);
        }

        public static LoHoDeXuat dauMa(Long sauId, String dauMa, Pageable trang) {
            return new LoHoDeXuat(sauId, chiMa(dauMa) + "%", true, trang);
        }

        public static LoHoDeXuat chua(Long sauId, String tuKhoa, Pageable trang) {
            return new LoHoDeXuat(sauId, Chuoi.mauChua(tuKhoa), false, trang);
        }

        private static String chiMa(String s) {
            return Chuoi.thoatLike(Chuoi.chuanHoa(s).toLowerCase(Locale.ROOT));
        }
    }

    /** Lô hộ đang ở, theo id. Dùng khi lập kỳ. */
    @SeTroToi(Ho.class)
    public record LoHoDangO(Long sauId, Pageable trang) implements CauHoi<List<HoLapKy>> {}

    // ---- Nhân khẩu ----
    public record MaNhanKhauDaCo(String ma) implements CauHoi<Boolean> {}
    public record NhanKhauCoThat(Long id) implements CauHoi<Boolean> {}
    /** Dùng trong {@code canSua}: không có thì danh sách rỗng. */
    public record NhanKhauTheoMa(String ma) implements CauHoi<List<Long>> {}
    /** Dùng trong {@code canSua}: mọi người đang ở (hoặc đã chuyển đi) của hộ. */
    public record NhanKhauCuaHo(Long hoId, TrangThaiCuTru trangThai) implements CauHoi<List<Long>> {
        public static NhanKhauCuaHo dangO(Long hoId) {
            return new NhanKhauCuaHo(hoId, TrangThaiCuTru.DANG_O);
        }
    }
    /** Để hiển thị, xếp theo mã. */
    public record HoSoNhanKhauCuaHo(Long hoId, TrangThaiCuTru trangThai) implements CauHoi<List<NhanKhau>> {}
    public record SoNhanKhau(TrangThaiCuTru trangThai) implements CauHoi<Long> {}
    /** Mã những người đang mang số CCCD này, trừ người có ID {@code boQuaNhanKhauId} (có thể null). */
    @KhongCanHoiLai("UNIQUE uk_nhan_khau_cccd chặn hai người cùng số; hỏi trước chỉ để nêu tên người đang giữ số")
    public record MaTheoCccd(String soCccd, Long boQuaNhanKhauId) implements CauHoi<List<String>> {}

    /** Tiêu chí trống thì bỏ qua. {@code loaiLoc} null nghĩa là mọi loại cư trú. */
    public record TraCuuNhanKhau(TrangThaiCuTru trangThai, String maHo, String maCanHo, String hoTen, LocalDate homNay,
                                 String loaiLoc, Pageable trang) implements CauHoi<List<TraCuuNhanKhauDto>> {
        public TraCuuNhanKhau {
            maHo = Chuoi.mauChua(maHo);
            maCanHo = Chuoi.mauChua(maCanHo);
            hoTen = Chuoi.mauChua(hoTen);
        }
    }

    /** Như trên nhưng đi theo ID, để duyệt hết theo lô. */
    public record TraCuuNhanKhauSauId(TrangThaiCuTru trangThai, String maHo, String maCanHo, String hoTen, LocalDate homNay,
                                      String loaiLoc, Long sauId, Pageable trang) implements CauHoi<List<TraCuuNhanKhauDto>> {
        public TraCuuNhanKhauSauId {
            maHo = Chuoi.mauChua(maHo);
            maCanHo = Chuoi.mauChua(maCanHo);
            hoTen = Chuoi.mauChua(hoTen);
        }
    }

    // ---- Biến động ----
    public record LichSuBienDong(Long hoId) implements CauHoi<List<BienDong>> {}
    public record BienDongGanNhat(Long nhanKhauId) implements CauHoi<Optional<BienDong>> {}
    public record BienDongDauTien(Long nhanKhauId) implements CauHoi<Optional<BienDong>> {}

    // ---- Tạm trú, tạm vắng ----
    public record TamTruCuaHo(Long hoId) implements CauHoi<List<TamTruTamVang>> {}
    /** Các đợt của người này tại hộ giao với khoảng [tu, den]. */
    public record TamTruGiaoNhau(Long nhanKhauId, Long hoId, LocalDate tu, LocalDate den) implements CauHoi<List<TamTruTamVang>> {}
    public record TamTruSapHetHan(LocalDate tuNgay, LocalDate denNgay) implements CauHoi<List<TamTruTamVang>> {}

    /** Dừng mọi đợt còn hiệu lực của những người này tại hộ, trả số đợt đã dừng. Phải đang giữ những người đó. */
    public record NgungTamTru(Collection<Long> nhanKhauIds, Long hoId, LocalDate ngay) implements Lenh<Integer> {}
}
