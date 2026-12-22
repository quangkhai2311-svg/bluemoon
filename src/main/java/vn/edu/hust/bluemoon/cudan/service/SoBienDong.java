package vn.edu.hust.bluemoon.cudan.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.LoaiBienDong;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.repo.BienDongRepository;

/** Quy tắc ngày và cách ghi lịch sử cư trú, dùng chung cho chuyển đến, chuyển đi, tách hộ và đóng hộ. */
@Component
public class SoBienDong {

    private final BienDongRepository bienDongRepo;
    private final DbGateway db;
    private final Clock clock;

    public SoBienDong(BienDongRepository bienDongRepo, DbGateway db, Clock clock) {
        this.bienDongRepo = bienDongRepo;
        this.db = db;
        this.clock = clock;
    }

    /** Lịch sử phải đúng trình tự: biến động mới không được có ngày hiệu lực trước biến động gần nhất của người đó. */
    public void kiemTraThuTuNgay(KiemTra kt, String truong, NhanKhau nk, LocalDate ngay) {
        if (ngay == null) return;
        db.doc(BienDong.class, () -> bienDongRepo.findFirstByNhanKhauIdOrderByNgayHieuLucDescIdDesc(nk.getId())).ifPresent(gan -> kt.neu(
                ngay.isBefore(gan.getNgayHieuLuc()), truong,
                "Ngày phải từ " + gan.getNgayHieuLuc().format(NgayThang.HIEN_THI) + " trở đi (ngày "
                        + gan.getLoai().getTen().toLowerCase() + " gần nhất của " + nk.getHoTen() + ")"));
    }

    public LocalDate docNgayHieuLuc(KiemTra kt, String truong, String giaTri) {
        LocalDate ngay = NgayThang.doc(giaTri);
        kt.batBuoc(truong, giaTri, "ngày hiệu lực");
        if (!kt.coLoi(truong)) kt.neu(ngay == null, truong, "Ngày không tồn tại");
        kt.neu(ngay != null && ngay.isAfter(LocalDate.now(clock)), truong, "Ngày hiệu lực không được ở tương lai");
        return ngay;
    }

    public void ghi(NhanKhau nk, Ho ho, LoaiBienDong loai, LocalDate ngay, String diaDiem, String nguoiGhi) {
        db.ghi(BienDong.class, () -> bienDongRepo.save(new BienDong(nk, ho, loai, ngay, diaDiem, nguoiGhi, LocalDateTime.now(clock))));
    }
}
