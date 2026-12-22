package vn.edu.hust.bluemoon.cauhinh.baomat;

import java.util.List;
import java.util.Optional;

/** Dữ liệu phiên cần cho bộ lọc JWT. */
public interface NguonXacThuc {
    Optional<? extends Phien> lay(String tenDangNhap);

    interface Phien {
        String tenDangNhap();
        boolean hoatDong();
        long phienBan();
        List<String> quyen();
    }
}
