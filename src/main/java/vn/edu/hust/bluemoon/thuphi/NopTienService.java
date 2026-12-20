package vn.edu.hust.bluemoon.thuphi;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.BangDb;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.SoTien;

/**
 * US-010: ghi từng lần hộ nộp tiền. US-011: lưu lại cùng một lần nộp không ghi thêm.
 * Ghi lần nộp và cộng số đã thu nằm trong cùng một giao dịch CSDL: lỗi giữa chừng thì không có gì được ghi (AC4).
 */
@Service
@Transactional
public class NopTienService {

    private final KhoanPhaiThuRepository phaiThuRepo;
    private final LanNopRepository lanNopRepo;
    private final DbGateway db;
    private final Clock clock;

    public NopTienService(KhoanPhaiThuRepository phaiThuRepo, LanNopRepository lanNopRepo,
                          DbGateway db, Clock clock) {
        this.phaiThuRepo = phaiThuRepo;
        this.lanNopRepo = lanNopRepo;
        this.db = db;
        this.clock = clock;
    }

    @PreAuthorize("@quyen.choPhep('khoan_phai_thu:w', 'lan_nop:w')")
    public KetQuaGhiNop ghi(NopTienForm f, String nguoiThu) {
        String maPhien = KiemTra.chuanHoa(f.getMaPhien());
        if (f.getKhoanPhaiThuId() == null) throw new NghiepVuException("khoanPhaiThuId", "Chưa chọn khoản phải thu");
        if (maPhien == null || maPhien.length() > 36) {
            throw new NghiepVuException("soTien", "Phiên ghi nộp không hợp lệ, hãy mở lại form ghi nộp");
        }
        KhoanPhaiThu p = db.ghi(BangDb.KHOAN_PHAI_THU, () -> phaiThuRepo.khoaDeGhi(f.getKhoanPhaiThuId()))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy khoản phải thu"));

        // US-011 AC1: kiểm tra trước mọi quy tắc khác, để bấm lưu lại sau khi đã nộp đủ vẫn báo "đã lưu" chứ không báo lỗi
        Optional<LanNop> daLuu = db.doc(BangDb.LAN_NOP, () -> lanNopRepo.findByMaPhien(maPhien));
        if (daLuu.isPresent()) return new KetQuaGhiNop(daLuu.get(), true);

        String soTienNhap = KiemTra.chuanHoa(f.getSoTien());
        BigDecimal soTien = SoTien.doc(soTienNhap);
        String nguoiNop = KiemTra.chuanHoa(f.getNguoiNop());
        String ghiChu = KiemTra.chuanHoa(f.getGhiChu());
        KiemTra kt = new KiemTra()
                .neu(!p.isDaLap(), "soTien", "Kỳ này chưa lập được số phải thu cho hộ, chưa ghi nộp được")
                .batBuoc("soTien", soTienNhap, "số tiền");
        if (!kt.coLoi("soTien")) {
            // AC2: số tiền ≤ 0 hoặc không phải số
            kt.neu(SoTien.laSoAm(soTienNhap), "soTien", "Số tiền phải lớn hơn 0")
              .neu(soTien == null, "soTien", "Số tiền phải là số nguyên (đồng), VD: 500.000")
              .neu(soTien != null && soTien.signum() == 0, "soTien", "Số tiền phải lớn hơn 0");
        }
        if (!kt.coLoi("soTien")) {
            BigDecimal conThieu = p.getSoConThieu();
            kt.neu(conThieu.signum() <= 0, "soTien", "Hộ đã nộp đủ khoản này")
              // AC5: không nhận vượt số còn thiếu
              .neu(soTien.compareTo(conThieu) > 0, "soTien", "Số tiền vượt số còn thiếu (" + SoTien.hienThi(conThieu) + ")");
        }
        kt.neu(nguoiNop != null && nguoiNop.length() > 100, "nguoiNop", "Tên người nộp tối đa 100 ký tự")
          .neu(ghiChu != null && ghiChu.length() > 255, "ghiChu", "Ghi chú tối đa 255 ký tự");
        kt.nemNeuCoLoi();

        p.ghiNhan(soTien);
        LanNop lan = db.ghi(BangDb.LAN_NOP, () -> lanNopRepo.saveAndFlush(new LanNop(maPhien, p, soTien, nguoiNop, nguoiThu, LocalDateTime.now(clock), ghiChu)));
        return new KetQuaGhiNop(lan, false);
    }
}
