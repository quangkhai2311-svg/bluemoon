package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.chung.PhanTrang;

/** Các ca do {@link GoiApiNgauNhienTest} tìm ra, giữ lại để không tái phát. */
class DauVaoBienTest {

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t\n", "\u0000", "\u00a0", "\u200b", "\ufeff", "\u3000 \u0001", "\u202e"})
    void oTrongNhuTrongThiLaTrong(String s) {
        assertThat(Chuoi.chuanHoa(s)).isNull();
    }

    @Test
    void chiBoKyTuAnODauVaCuoi() {
        assertThat(Chuoi.chuanHoa("\u00a0Nguyễn\u00a0Văn A \u0000")).isEqualTo("Nguyễn\u00a0Văn A");
        assertThat(Chuoi.chuanHoa("😀")).isEqualTo("😀");
    }

    @Test
    void chuCoDauGoKieuNaoCungNhuNhau() {
        String roi = java.text.Normalizer.normalize("Chủ hộ", java.text.Normalizer.Form.NFD);
        assertThat(roi).isNotEqualTo("Chủ hộ");
        assertThat(Chuoi.chuanHoa(roi)).isEqualTo("Chủ hộ");
        assertThat(Chuoi.ma(roi)).isEqualTo("CHỦ HỘ");
    }

    @ParameterizedTest
    @ValueSource(strings = {"+999999999-12-31", "9999-12-31", "0001-01-01", "1899-12-31", "3000-01-01", "2026-02-30", "31/04/2026"})
    void ngayVoLyThiKhongDoc(String s) {
        assertThat(NgayThang.doc(s)).isNull();
    }

    @ParameterizedTest
    @CsvSource({"1900-01-01,1900-01-01", "31/12/2999,2999-12-31", "29/02/2024,2024-02-29"})
    void ngayOBienVanDoc(String s, String ngay) {
        assertThat(NgayThang.doc(s)).hasToString(ngay);
    }

    @ParameterizedTest
    @CsvSource({"2147483647,200", "2147483647,1", "2147483647,2147483647", "-1,0", "0,-5", "10737418,200"})
    void trangNaoCungCoViTriHopLe(int trang, int co) {
        var p = PhanTrang.tao(trang, co);
        assertThat(p.getOffset()).isBetween(0L, (long) Integer.MAX_VALUE);
        assertThat(p.getPageSize()).isBetween(1, PhanTrang.TOI_DA);
    }
}
