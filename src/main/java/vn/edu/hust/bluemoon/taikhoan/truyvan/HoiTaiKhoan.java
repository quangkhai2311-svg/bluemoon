package vn.edu.hust.bluemoon.taikhoan.truyvan;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import vn.edu.hust.bluemoon.cauhinh.db.CauHoi;
import vn.edu.hust.bluemoon.cauhinh.db.KhongCanHoiLai;
import vn.edu.hust.bluemoon.taikhoan.dto.NhatKyDto;
import vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanDto;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;

/** Mọi điều service hỏi được về tài khoản, vai trò, nhật ký. Tên đăng nhập và mã vai trò so không phân biệt hoa thường. */
public final class HoiTaiKhoan {

    private HoiTaiKhoan() {
    }

    // ---- Tài khoản ----
    public record SoTaiKhoan() implements CauHoi<Long> {}
    public record TenDangNhapDaCo(String ten) implements CauHoi<Boolean> {}
    @KhongCanHoiLai("ten_dang_nhap là UNIQUE và không đổi được; dòng đọc được vẫn bị so lại. Giữ cả bảng thì mọi người nộp tiền phải chờ nhau chỉ vì tên người thu")
    public record TaiKhoanTheoTen(String ten) implements CauHoi<Optional<TaiKhoan>> {}
    @KhongCanHoiLai("Chỉ để hiển thị hồ sơ của mình, không thao tác nào quyết định dựa vào nó")
    public record ThongTinTaiKhoan(String ten) implements CauHoi<Optional<TaiKhoanDto>> {}
    /** Dùng trong {@code layCaNhanDeSua}: không có thì danh sách rỗng. */
    @KhongCanHoiLai("ten_dang_nhap là UNIQUE và không đổi được, còn dòng tìm thấy thì được khóa ngay")
    public record IdTaiKhoan(String ten) implements CauHoi<List<Long>> {}
    public record DanhSachTaiKhoan(Pageable trang) implements CauHoi<List<TaiKhoanDto>> {}

    // ---- Vai trò ----
    public record MaVaiTroDaCo(String ma) implements CauHoi<Boolean> {}
    @KhongCanHoiLai("ma_vai_tro là UNIQUE và không đổi được; dòng đọc được vẫn bị so lại")
    public record VaiTroTheoMa(String ma) implements CauHoi<Optional<VaiTroEntity>> {}
    public record MoiVaiTro() implements CauHoi<List<VaiTroEntity>> {}

    // ---- Nhật ký ----
    public record DanhSachNhatKy(Pageable trang) implements CauHoi<List<NhatKyDto>> {}
}
