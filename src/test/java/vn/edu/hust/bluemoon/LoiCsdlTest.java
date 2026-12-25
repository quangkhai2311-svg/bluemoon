package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import vn.edu.hust.bluemoon.chung.LoiCsdl;

class LoiCsdlTest {

    private static boolean deadlock(String loi, String trangThai, int ma) {
        return LoiCsdl.deadlock(new RuntimeException("bọc ngoài", new SQLException(loi, trangThai, ma)));
    }

    /** {@code TuanTuHoaTest} từng gặp lỗi này của H2: đúng là deadlock nhưng báo thành lỗi chung, nên người dùng nhận lỗi 500. */
    @Test
    void nhanRaDeadlockMaH2BaoSai() {
        assertThat(deadlock("General error: \"Transaction was illegally transitioned from ROLLING_BACK to ROLLING_BACK [2.4.240/103]\"", "HY000", 50000)).isTrue();
        assertThat(deadlock("General error: \"Transaction 7 has status ROLLING_BACK, not OPEN [2.4.240/103]\"", "HY000", 50000)).isTrue();
        assertThat(deadlock("General error: \"java.lang.NullPointerException\"", "HY000", 50000)).as("lỗi chung khác thì không chạy lại").isFalse();
    }

    @Test
    void phanBietDeadlockVoiHetGioChoKhoa() {
        assertThat(deadlock("Deadlock detected", "40001", 40001)).isTrue();
        assertThat(deadlock("Deadlock found when trying to get lock", "40001", 1213)).isTrue();
        assertThat(deadlock("Lock wait timeout exceeded", "40001", 1205)).isFalse();
        assertThat(LoiCsdl.deadlock(new IllegalStateException())).isFalse();
    }

    /** Nộp tiền đúng lúc kỳ thu bị hủy: đọc khoản xong, đọc tới kỳ thì kỳ đã mất. Từng ra lỗi 500. */
    @Test
    void dongChaVuaBiXoaThiChayLai() {
        assertThat(LoiCsdl.dongVuaBiXoa(new RuntimeException("bọc ngoài", new EntityNotFoundException("KyThu 2")))).isTrue();
        assertThat(LoiCsdl.dongVuaBiXoa(new IllegalStateException())).isFalse();
    }
}
