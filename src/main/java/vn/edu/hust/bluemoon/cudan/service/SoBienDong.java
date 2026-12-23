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

    public void ghi(NhanKhau nk, Ho ho, LoaiBienDong loai, LocalDate ngay, String diaDiem, String nguoiGhi) {
        db.them(new BienDong(nk, ho, loai, ngay, diaDiem, nguoiGhi, LocalDateTime.now(clock)));
    }

    /** Chuyển một người từ hộ đang ở sang hộ khác trong cùng ngày: một dòng đi ở hộ cũ, một dòng đến ở hộ mới. */
    public void chuyenHo(NhanKhau nk, Ho moi, String quanHe, LocalDate ngay, String noiDen, String noiTu, String nguoiGhi) {
        ghi(nk, nk.getHo(), LoaiBienDong.CHUYEN_DI, ngay, noiDen, nguoiGhi);
        nk.chuyenDen(moi, quanHe);
        ghi(nk, moi, LoaiBienDong.CHUYEN_DEN, ngay, noiTu, nguoiGhi);
    }
}
