package vn.edu.hust.bluemoon.cudan.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.LoaiBienDong;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;

/** Cách ghi lịch sử cư trú, dùng chung cho chuyển đến, chuyển đi, tách hộ, nhập hộ và đóng hộ. */
@Component
public class SoBienDong {

    private final DbGateway db;
    private final Clock clock;

    public SoBienDong(DbGateway db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    /** Ghi vào hộ mà người này đang thuộc về; người đã chuyển đi vẫn thuộc hộ cũ. */
    public void ghi(NhanKhau nhanKhau, LoaiBienDong loai, LocalDate ngay, String diaDiem, String nguoiGhi) {
        db.them(new BienDong(nhanKhau, nhanKhau.getHo(), loai, ngay, diaDiem, nguoiGhi, LocalDateTime.now(clock)));
    }

    /** Tách một người sang hộ mới trong cùng ngày: một dòng đi ở hộ cũ, một dòng đến ở hộ mới. */
    public void tachSang(NhanKhau nhanKhau, Ho moi, String quanHe, LocalDate ngay, String nguoiGhi) {
        String maCu = nhanKhau.getHo().getMaHo();
        ghi(nhanKhau, LoaiBienDong.CHUYEN_DI, ngay, "Tách sang hộ " + moi.getMaHo(), nguoiGhi);
        nhanKhau.chuyenDen(moi, quanHe);
        ghi(nhanKhau, LoaiBienDong.CHUYEN_DEN, ngay, "Tách từ hộ " + maCu, nguoiGhi);
    }

    /** Như {@link #tachSang} nhưng là nhập vào một hộ đang có. */
    public void nhapVao(NhanKhau nhanKhau, Ho moi, String quanHe, LocalDate ngay, String nguoiGhi) {
        String maCu = nhanKhau.getHo().getMaHo();
        ghi(nhanKhau, LoaiBienDong.CHUYEN_DI, ngay, "Hộ " + moi.getMaHo(), nguoiGhi);
        nhanKhau.chuyenDen(moi, quanHe);
        ghi(nhanKhau, LoaiBienDong.CHUYEN_DEN, ngay, "Hộ " + maCu, nguoiGhi);
    }
}
