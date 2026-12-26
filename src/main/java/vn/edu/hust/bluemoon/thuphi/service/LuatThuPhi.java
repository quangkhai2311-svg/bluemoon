package vn.edu.hust.bluemoon.thuphi.service;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.stream.Stream;
import vn.edu.hust.bluemoon.cauhinh.db.DaLay;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.Luat;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.DonGiaForm;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.dto.SuaKhoanThuForm;
import vn.edu.hust.bluemoon.thuphi.entity.DongGop;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.CoKyTuThang;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.DotCuaKhoanThu;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.KhoanThuCoKy;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.KyCoPhieuThu;

/** Luật cần dữ liệu đang giữ mới xét được, mỗi thao tác một record, gắn vào hàm service bằng {@code @TheoLuat}. */
final class LuatThuPhi {

    private LuatThuPhi() {
    }

    // ---------- Khoản thu, kỳ thu ----------

    record DoiDonGia(DbGateway db, Long id, DonGiaForm f) {
        @Luat(truong = "thang", loi = "Đã lập kỳ từ tháng này trở đi. Hãy chọn tháng sau kỳ gần nhất, hoặc hủy kỳ lập nhầm trước")
        boolean chuaLapKyTuThangNay() {
            return !db.hoi(new CoKyTuThang(id, f.nam(), f.thang()));
        }
    }

    /** Tên khoản thu in trên phiếu và báo cáo cũ, nên chỉ sửa được khi chưa dùng. */
    record SuaKhoanThu(DaLay d, DbGateway db, Long id, SuaKhoanThuForm f) {
        @Luat(truong = "tenKhoanThu", loi = "Khoản thu đã có kỳ hoặc đợt, không đổi tên được nữa")
        boolean chiDoiTenKhiChuaDung() {
            return f.tenKhoanThu().equals(d.mot(KhoanThu.class, id).getTenKhoanThu())
                    || !db.hoi(new KhoanThuCoKy(id)) && db.hoi(new DotCuaKhoanThu(id)).isEmpty();
        }
    }

    /** US-008 AC4: chỉ khoản tự nguyện mới mở đợt. */
    record MoDot(DaLay d, Long khoanThuId) {
        private KhoanThu k() {
            return d.mot(KhoanThu.class, khoanThuId);
        }

        @Luat(truong = "tenDot", loi = "Khoản bắt buộc thu theo kỳ, không mở đợt đóng góp")
        boolean laKhoanTuNguyen() {
            return !k().isBatBuoc();
        }

        @Luat(truong = "tenDot")
        String dangApDung() {
            return k().lyDoNgungApDung();
        }
    }

    /** Kỳ đã có thì là lập lại: khoản thu ngừng áp dụng vẫn bổ sung được hộ còn thiếu của kỳ cũ. */
    record LapKy(DaLay d, Long khoanThuId) {
        private KhoanThu k() {
            return d.mot(KhoanThu.class, khoanThuId);
        }

        private Optional<KyThu> kyDaCo() {
            return d.het(KyThu.class).stream().findFirst();
        }

        @Luat(truong = "thang", chan = true)
        String thuTheoKy() {
            return k().lyDoKhongThuTheoKy();
        }

        @Luat
        String kyDaCoChuaChot() {
            return kyDaCo().map(ky -> ky.lyDoDaChot("lập lại")).orElse(null);
        }

        @Luat(truong = "thang")
        String dangApDung() {
            return kyDaCo().isPresent() ? null : k().lyDoNgungApDung();
        }
    }

    record LapLaiKy(DaLay d, Long kyThuId) {
        @Luat
        String chuaChot() {
            return d.mot(KyThu.class, kyThuId).lyDoDaChot("lập lại");
        }
    }

    record HuyKy(DaLay d, DbGateway db, Long kyThuId) {
        @Luat(chan = true)
        String chuaChot() {
            return d.mot(KyThu.class, kyThuId).lyDoDaChot("hủy");
        }

        @Luat(loi = "Kỳ này đã có phiếu thu, không hủy được. Hãy điều chỉnh từng hộ")
        boolean chuaCoPhieuThu() {
            return !db.hoi(new KyCoPhieuThu(kyThuId));
        }
    }

    record DieuChinhPhaiThu(DaLay d, QuyenSuaPhieu quyen, Long id) {
        @Luat
        String hoChuaNgungHoatDong() {
            return quyen.lyDoHoDaNgungHoatDong(d.mot(KhoanPhaiThu.class, id).getHo().daNgungHoatDong());
        }
    }

    // ---------- Phiếu thu, phiếu đóng góp ----------

    /** Luật về số tiền còn thiếu nằm trong {@link KhoanPhaiThu#nopThem}, vì gửi lại một phiếu đã lưu thì không xét. */
    record NopTien(DaLay d, NopTienForm f) {
        @Luat(truong = "hoId", loi = "Khoản phải thu không thuộc hộ đang chọn")
        boolean dungHoDangChon() {
            return f.getHoId() == null
                    || f.getHoId().equals(d.mot(KhoanPhaiThu.class, f.getKhoanPhaiThuId()).getHo().getId());
        }
    }

    private interface TrenPhieuThu {
        DaLay d();
        QuyenSuaPhieu quyen();
        Long lanNopId();
        String nguoiSua();

        default LanNop lan() {
            return d().mot(LanNop.class, lanNopId());
        }

        @Luat(chan = true)
        default String duocSuaPhieu() {
            return quyen().lyDoChan(lan(), nguoiSua());
        }
    }

    record HuyPhieuThu(DaLay d, QuyenSuaPhieu quyen, Long lanNopId, String nguoiSua) implements TrenPhieuThu {}

    /** Phiếu mới phải khác phiếu cũ, không làm hộ nộp quá số phải thu, và lý do đủ chỗ cho cả hai phiếu. */
    record DieuChinhPhieuThu(DaLay d, QuyenSuaPhieu quyen, Long lanNopId, DieuChinhGiaoDichForm f, String nguoiSua)
            implements TrenPhieuThu {
        private BigDecimal soTienMoi() {
            return SoTien.doc(f.getSoTienMoi());
        }

        @Luat(truong = "soTienMoi", loi = "Số tiền mới và hình thức thanh toán giống hệt phiếu cũ")
        boolean khacPhieuCu() {
            return lan().getSoTien().compareTo(soTienMoi()) != 0 || lan().getHinhThuc() != f.hinhThucMoi(lan().getHinhThuc());
        }

        @Luat(truong = "lyDo")
        String lyDoDuCho() {
            int doDaiNhat = Stream.of(f.lyDoHuyPhieuCu(), f.ghiChuPhieuMoi(lan().getMaGiaoDich())).mapToInt(String::length).max().orElse(0);
            int soKyTuThua = doDaiNhat - BangEntity.doDaiCot(LanNop.class, "lyDoHuy");
            return soKyTuThua > 0 ? "Lý do điều chỉnh dài quá " + soKyTuThua + " ký tự" : null;
        }

        @Luat(truong = "soTienMoi")
        String khongVuotPhaiThu() {
            KhoanPhaiThu p = lan().getKhoanPhaiThu();
            BigDecimal toiDa = p.getSoPhaiThu().subtract(p.getSoDaThu()).add(lan().getSoTien());
            return soTienMoi().compareTo(toiDa) > 0
                    ? "Số tiền sau điều chỉnh vượt phải thu (tối đa " + SoTien.hienThi(toiDa) + ")" : null;
        }
    }

    record HuyDongGop(DaLay d, QuyenSuaPhieu quyen, Long dongGopId, String nguoiSua) {
        @Luat
        String duocSuaPhieu() {
            return quyen.lyDoChan(d.mot(DongGop.class, dongGopId), nguoiSua);
        }
    }
}
