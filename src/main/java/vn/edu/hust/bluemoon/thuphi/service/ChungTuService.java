package vn.edu.hust.bluemoon.thuphi.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import vn.edu.hust.bluemoon.chung.MaGiaoDich;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopDto;
import vn.edu.hust.bluemoon.thuphi.dto.LanNopDto;

@Service
public class ChungTuService {
    private final NopTienService nopTienService;
    private final DongGopService dongGopService;

    public ChungTuService(NopTienService nopTienService, DongGopService dongGopService) {
        this.nopTienService = nopTienService;
        this.dongGopService = dongGopService;
    }

    /** Sau khi tăng lượt in: lần 1 là bản gốc, từ lần 2 trở đi là BẢN SAO. */
    private static boolean laBanSaoSauIn(int soLanIn) {
        return soLanIn > 1;
    }

    /** Khi mở xem trước để in: phiếu đã từng được in ít nhất 1 lần thì mọi bản in tiếp theo đều là BẢN SAO. */
    private static boolean laBanSaoKhiXem(int soLanIn) {
        return soLanIn >= 1;
    }

    // Chứng từ cũ không có tên chụp lúc thu chỉ hiện mã đăng nhập đã lưu.
    private static String tenNguoiThu(String tenDaLuu, String tenDangNhap) {
        return tenDaLuu != null ? tenDaLuu : tenDangNhap;
    }

    public GiayXacNhanDto xacNhanNopTien(Long id) {
        LanNopDto l = nopTienService.layLanNopDto(id);
        return new GiayXacNhanDto(
                MaGiaoDich.phieuThu(l.id()), MaGiaoDich.nopTien(l.id()), "PHI_BAT_BUOC",
                l.maHo(), l.maCanHo(), l.chuHo(),
                l.tenKhoanThu() + " (Kỳ " + l.thang() + "/" + l.nam() + ")",
                l.soTien(), SoTien.bangChuTrenPhieu(l.soTien()), l.nguoiNop(),
                tenNguoiThu(l.tenNguoiThu(), l.nguoiThu()), l.thoiDiem(), l.ghiChu(),
                l.hinhThuc(), l.tenHinhThuc(), l.trangThai(), l.lyDoHuy(), l.soLanIn(), laBanSaoKhiXem(l.soLanIn()));
    }

    public KetQuaInDto inXacNhanNopTien(Long id) {
        int soLanIn = nopTienService.danhDauDaIn(id);
        return new KetQuaInDto(soLanIn, laBanSaoSauIn(soLanIn));
    }

    public GiayXacNhanDto xacNhanDongGop(Long id) {
        DongGopDto d = dongGopService.layDongGopDto(id);
        return new GiayXacNhanDto(
                MaGiaoDich.phieuDongGop(d.id()), MaGiaoDich.dongGop(d.id()), "DONG_GOP_TU_NGUYEN",
                d.maHo(), d.maCanHo(), d.chuHo(),
                d.tenKhoanThu() + " — " + d.tenDot(),
                d.soTien(), SoTien.bangChuTrenPhieu(d.soTien()), d.nguoiDong(),
                tenNguoiThu(d.tenNguoiThu(), d.nguoiThu()), d.thoiDiem(), d.ghiChu(),
                d.hinhThuc(), d.tenHinhThuc(), d.trangThai(), d.lyDoHuy(), d.soLanIn(), laBanSaoKhiXem(d.soLanIn()));
    }

    public KetQuaInDto inXacNhanDongGop(Long id) {
        int soLanIn = dongGopService.danhDauDaIn(id);
        return new KetQuaInDto(soLanIn, laBanSaoSauIn(soLanIn));
    }

    public record KetQuaInDto(int soLanIn, boolean laBanSao) {}

    public record GiayXacNhanDto(String maPhieu, String maGiaoDich, String loai, String maHo, String maCanHo,
                                 String chuHo, String noiDung, BigDecimal soTien, String soTienBangChu, String nguoiNop,
                                 String nguoiThu, LocalDateTime thoiDiem, String ghiChu,
                                 String hinhThuc, String tenHinhThuc, String trangThai, String lyDoHuy,
                                 int soLanIn, boolean laBanSao) {}
}
