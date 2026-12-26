package vn.edu.hust.bluemoon.cudan.service;

import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.baomat.BoKiemTraQuyen;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;

/** RAW-015: số CCCD chỉ hiện với người được sửa hoặc xuất hồ sơ cư dân, không hiện với người chỉ xem. */
@Component
public class QuyenXemCccd {
    private final BoKiemTraQuyen quyen;

    public QuyenXemCccd(BoKiemTraQuyen quyen) {
        this.quyen = quyen;
    }

    public boolean duocXem() {
        String bang = BangEntity.tenBang(NhanKhau.class);
        return quyen.choPhep(bang + ":w") || quyen.choPhep(bang + ":e");
    }
}
