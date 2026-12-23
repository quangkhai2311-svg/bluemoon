package vn.edu.hust.bluemoon.thuphi.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.baomat.BoKiemTraQuyen;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanCacheService;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopDto;
import vn.edu.hust.bluemoon.thuphi.dto.LanNopDto;
import vn.edu.hust.bluemoon.thuphi.entity.DongGop;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;
import vn.edu.hust.bluemoon.thuphi.entity.TrangThaiGiaoDich;

/** Ai được hủy, điều chỉnh phiếu nào, dùng chung cho luật khi bấm và cho nút trên màn hình. */
@Component
class QuyenSuaPhieu {
    private final BoKiemTraQuyen quyen;
    private final Clock clock;
    private final TaiKhoanCacheService taiKhoanCache;

    QuyenSuaPhieu(BoKiemTraQuyen quyen, Clock clock, TaiKhoanCacheService taiKhoanCache) {
        this.taiKhoanCache = taiKhoanCache;
        this.quyen = quyen;
        this.clock = clock;
    }

    String tenNguoiThu(String tenDangNhap) {
        return taiKhoanCache.lay(tenDangNhap)
                .map(TaiKhoanCacheService.ThongTinXacThuc::hoTen).orElse(tenDangNhap);
    }

    private String lyDoChan(boolean kyDaChot, boolean daHuy, String nguoiLap, LocalDateTime lucLap, String nguoiSua) {
        if (kyDaChot) return "Kỳ thu này đã chốt sổ, không thể hủy/điều chỉnh phiếu thu";
        if (daHuy) return "Phiếu này đã được hủy trước đó, không thể hủy/điều chỉnh";
        if (quyen.laQuanTri()) return null;
        if (!Objects.equals(nguoiLap, nguoiSua))
            return "Chỉ người lập phiếu hoặc Quản trị viên mới được hủy/điều chỉnh phiếu này";
        if (lucLap != null && !lucLap.toLocalDate().equals(LocalDate.now(clock)))
            return "Chỉ được hủy/điều chỉnh phiếu trong ngày lập; phiếu cũ cần Quản trị viên xử lý";
        return null;
    }

    /** Null khi được sửa. */
    String lyDoChan(LanNop lan, String nguoiSua) {
        return lyDoChan(lan.getKhoanPhaiThu().getKyThu().isDaChot(), lan.isDaHuy(), lan.getNguoiThu(), lan.getThoiDiem(), nguoiSua);
    }

    String lyDoChan(DongGop d, String nguoiSua) {
        return lyDoChan(false, d.isDaHuy(), d.getNguoiThu(), d.getThoiDiem(), nguoiSua);
    }

    LanNopDto voiQuyen(LanNopDto d) {
        boolean duQuyen = quyen.choPhep(BangEntity.tenBang(LanNop.class) + ":w",
                BangEntity.tenBang(KhoanPhaiThu.class) + ":w");
        return d.voiQuyenSuaHuy(duQuyen ? lyDoChan(d.kyDaChot(), TrangThaiGiaoDich.DA_HUY.name().equals(d.trangThai()),
                d.nguoiThu(), d.thoiDiem(), quyen.tenNguoiDungHienTai()) : "Không có quyền sửa phiếu thu");
    }

    DongGopDto voiQuyen(DongGopDto d) {
        boolean duQuyen = quyen.choPhep(BangEntity.tenBang(DongGop.class) + ":w");
        return d.voiQuyenSuaHuy(duQuyen ? lyDoChan(false, TrangThaiGiaoDich.DA_HUY.name().equals(d.trangThai()),
                d.nguoiThu(), d.thoiDiem(), quyen.tenNguoiDungHienTai()) : "Không có quyền hủy đóng góp");
    }
}
