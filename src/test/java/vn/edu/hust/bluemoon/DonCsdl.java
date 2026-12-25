package vn.edu.hust.bluemoon;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

/** Các lớp test dùng chung một CSDL, nên lớp nào cần bảng trống thì tự dọn hết, không trông vào lớp chạy trước. */
public final class DonCsdl {

    private DonCsdl() {
    }

    public static void nghiepVu(JdbcTemplate jdbc) {
        jdbc.update("update ho set chu_ho_id = null");
        for (String bang : List.of("lan_nop", "dong_gop", "khoan_phai_thu", "ky_thu", "dot_dong_gop", "don_gia_khoan_thu", "khoan_thu",
                "tam_tru_tam_vang", "bien_dong", "nhan_khau", "ho", "can_ho")) {
            jdbc.update("delete from " + bang);
        }
    }
}
