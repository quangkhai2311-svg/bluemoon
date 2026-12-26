package vn.edu.hust.bluemoon.thuphi.truyvan;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import vn.edu.hust.bluemoon.cauhinh.db.CauHoi;
import vn.edu.hust.bluemoon.cauhinh.db.KhongCanHoiLai;
import vn.edu.hust.bluemoon.cauhinh.db.Lenh;
import vn.edu.hust.bluemoon.thuphi.dto.KhoanTrongKy;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopDto;
import vn.edu.hust.bluemoon.thuphi.dto.DongThongKe;
import vn.edu.hust.bluemoon.thuphi.dto.LanNopDto;
import vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto;
import vn.edu.hust.bluemoon.thuphi.dto.TinhHinhKy;
import vn.edu.hust.bluemoon.thuphi.dto.TongHinhThuc;
import vn.edu.hust.bluemoon.thuphi.dto.TongHopConThieu;
import vn.edu.hust.bluemoon.thuphi.entity.DongGop;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;

/** Mọi điều service hỏi được về khoản thu, kỳ, số phải thu, phiếu nộp, đóng góp. {@code khoanThuId} null nghĩa là mọi khoản. */
public final class HoiThuPhi {

    private HoiThuPhi() {
    }

    // ---- Khoản thu, đợt đóng góp ----
    public record MaKhoanThuDaCo(String ma) implements CauHoi<Boolean> {}
    public record MoiKhoanThu() implements CauHoi<List<KhoanThu>> {}
    public record DotCuaKhoanThu(Long khoanThuId) implements CauHoi<List<DotDongGop>> {}
    public record DotDangMo(LocalDate ngay) implements CauHoi<List<DotDongGop>> {}

    // ---- Kỳ thu ----
    /** Dùng trong {@code canSua}: không có kỳ này thì danh sách rỗng. */
    public record IdKy(Long khoanThuId, int nam, int thang) implements CauHoi<List<Long>> {}
    public record KyCuaKhoanThu(Long khoanThuId) implements CauHoi<List<KyThu>> {}
    public record CoKyTuThang(Long khoanThuId, int nam, int thang) implements CauHoi<Boolean> {}
    public record KhoanThuCoKy(Long khoanThuId) implements CauHoi<Boolean> {}
    public record CoKyTrongThang(int nam, int thang, Long khoanThuId) implements CauHoi<Boolean> {}
    /** Xóa kỳ đã không còn khoản phải thu nào. */
    public record XoaKy(Long kyThuId) implements Lenh<Integer> {}

    // ---- Khoản phải thu ----
    /** Dùng trong {@code khoaHet}: mọi khoản của kỳ. */
    public record IdKhoanCuaKy(Long kyThuId) implements CauHoi<List<Long>> {}
    public record KhoanPhaiThuCuaKy(Long kyThuId) implements CauHoi<List<KhoanPhaiThu>> {}
    @KhongCanHoiLai("Lập kỳ đang khóa ghi kỳ thu, không ai khác thêm hay bớt khoản của kỳ này")
    public record KhoanPhaiThuCuaNhomHo(Long kyThuId, Collection<Long> hoIds) implements CauHoi<List<KhoanTrongKy>> {}
    public record TrangPhaiThuCuaKy(Long kyThuId, Pageable trang) implements CauHoi<Slice<PhaiThuDto>> {}
    public record PhaiThuCuaHo(Long hoId) implements CauHoi<List<PhaiThuDto>> {}
    public record KhoanCuaHoTrongKy(Long hoId, int nam, int thang) implements CauHoi<List<KhoanPhaiThu>> {}
    /** Các khoản còn nợ của những kỳ trước tháng này. */
    public record NoTruocKy(Long hoId, int nam, int thang) implements CauHoi<List<KhoanPhaiThu>> {}
    public record SoKhoanConNo(Long hoId) implements CauHoi<Long> {}
    public record SoHoChuaLapDuoc(int nam, int thang, Long khoanThuId) implements CauHoi<Long> {}
    /** {@code hanTruoc} khác null thì chỉ lấy khoản có hạn nộp trước ngày đó. */
    public record ConThieu(int nam, int thang, Long khoanThuId, LocalDate hanTruoc) implements CauHoi<List<PhaiThuDto>> {}
    public record TrangConThieu(int nam, int thang, Long khoanThuId, LocalDate hanTruoc, Pageable trang) implements CauHoi<Slice<PhaiThuDto>> {}
    public record TongConThieu(int nam, int thang, Long khoanThuId, LocalDate hanTruoc) implements CauHoi<TongHopConThieu> {}
    /** Lô kế tiếp sau dòng có mã hộ và mã khoản này; null là từ đầu. */
    public record LoConThieu(int nam, int thang, Long khoanThuId, LocalDate hanTruoc, String sauMaHo, String sauMaKhoan,
                             Pageable trang) implements CauHoi<List<PhaiThuDto>> {}
    /** {@code thang} null là cả năm. */
    public record TinhHinhThu(int nam, Integer thang, Long khoanThuId) implements CauHoi<List<TinhHinhKy>> {}
    /** Trả số khoản đã xóa. Phải đang giữ kỳ cùng mọi khoản, và kỳ chưa có phiếu thu. */
    public record XoaKhoanCuaKy(Long kyThuId) implements Lenh<Integer> {}
    /** Thêm một lô khoản mới lập, nhanh hơn thêm từng dòng. Mọi entity đã nạp trước đó không dùng tiếp được. */
    public record ThemLoKhoan(List<KhoanPhaiThu.KetQuaTinh> khoan) implements Lenh<Integer> {}

    // ---- Lần nộp ----
    @KhongCanHoiLai("UNIQUE trên mã phiên")
    public record LanNopTheoMaPhien(String maPhien) implements CauHoi<Optional<LanNop>> {}
    public record KyCoPhieuThu(Long kyThuId) implements CauHoi<Boolean> {}
    public record LichSuNop(int soDong, long boQua) implements CauHoi<List<LanNopDto>> {}
    public record LanNopCuaHo(Long hoId) implements CauHoi<List<LanNopDto>> {}
    public record ThongTinLanNop(Long id) implements CauHoi<Optional<LanNopDto>> {}
    /** Thực thu trong [tu, den), chỉ phiếu hợp lệ. */
    public record ThucThuBatBuoc(LocalDateTime tu, LocalDateTime den) implements CauHoi<List<DongThongKe>> {}
    public record ThucThuBatBuocTheoHinhThuc(LocalDateTime tu, LocalDateTime den) implements CauHoi<List<TongHinhThuc>> {}

    // ---- Đóng góp ----
    @KhongCanHoiLai("UNIQUE trên mã phiên")
    public record DongGopTheoMaPhien(String maPhien) implements CauHoi<Optional<DongGop>> {}
    public record DongGopCuaDot(Long dotId) implements CauHoi<List<DongGopDto>> {}
    /** Lô kế tiếp sau dòng ghi lúc {@code luc} có ID {@code sauId}; null là từ đầu. */
    public record LoDongGopCuaDot(Long dotId, LocalDateTime luc, Long sauId, Pageable trang) implements CauHoi<List<DongGopDto>> {}
    public record DongGopCuaHo(Long hoId) implements CauHoi<List<DongGopDto>> {}
    public record ThongTinDongGop(Long id) implements CauHoi<Optional<DongGopDto>> {}
    public record ThucThuTuNguyen(LocalDateTime tu, LocalDateTime den) implements CauHoi<List<DongThongKe>> {}
    public record ThucThuTuNguyenTheoHinhThuc(LocalDateTime tu, LocalDateTime den) implements CauHoi<List<TongHinhThuc>> {}
}
