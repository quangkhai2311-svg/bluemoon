package vn.edu.hust.bluemoon.thuphi.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.TrangThaiPhaiThu;

/** Phiếu thông báo phí theo kỳ gửi từng hộ (trước khi nộp): ghi rõ công thức, hạn nộp và tách mục tự nguyện. */
public record ThongBaoPhiDto(
        Long hoId, String maHo, String maCanHo, BigDecimal dienTichCanHo, String chuHo, String soDienThoai,
        int thang, int nam, LocalDate ngayLapThongBao,
        List<KhoanTrongThongBao> khoanBatBuoc,
        BigDecimal tongPhaiThu, BigDecimal tongDaThu, BigDecimal tongConThieu, String tongConThieuBangChu,
        List<DotTuNguyenTrongThongBao> dotTuNguyen) {

    public record KhoanTrongThongBao(
            Long khoanPhaiThuId, String maKhoanThu, String tenKhoanThu,
            String cachTinh, String tenCachTinh, BigDecimal donGia, BigDecimal dienTich,
            LocalDate hanNop, boolean quaHan,
            BigDecimal soPhaiThu, BigDecimal soDaThu, BigDecimal soConThieu,
            String trangThai, String lyDoChuaLap) {

        public KhoanTrongThongBao(Long khoanPhaiThuId, String maKhoanThu, String tenKhoanThu,
                                  CachTinh cachTinh, BigDecimal donGia, BigDecimal dienTich,
                                  LocalDate hanNop, BigDecimal soPhaiThu, BigDecimal soDaThu,
                                  TrangThaiPhaiThu trangThai, String lyDoChuaLap, LocalDate homNay) {
            this(khoanPhaiThuId, maKhoanThu, tenKhoanThu,
                    cachTinh.name(), cachTinh.getTen(), donGia, dienTich,
                    hanNop,
                    hanNop != null && homNay != null && hanNop.isBefore(homNay)
                            && soPhaiThu != null && soPhaiThu.subtract(soDaThu).signum() > 0,
                    soPhaiThu, soDaThu,
                    soPhaiThu == null ? null : soPhaiThu.subtract(soDaThu),
                    trangThai.name(), lyDoChuaLap);
        }
    }

    public record DotTuNguyenTrongThongBao(
            Long dotId, String maKhoanThu, String tenKhoanThu, String tenDot,
            LocalDate ngayBatDau, LocalDate ngayKetThuc) {}
}
