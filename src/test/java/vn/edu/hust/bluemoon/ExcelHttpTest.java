package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.servlet.ServletOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.mock.web.MockHttpServletResponse;
import vn.edu.hust.bluemoon.api.ExcelHttp;
import vn.edu.hust.bluemoon.chung.XuatExcel;

class ExcelHttpTest {
    private static void ghiNhieuDong(XuatExcel.DongWriter writer) throws java.io.IOException {
        Random so = new Random(11);
        for (int i = 0; i < 8000; i++) writer.ghi(List.of(Long.toHexString(so.nextLong())));
    }

    // ZIP không có comment. Bản ghi kết thúc dài 22 byte, bắt đầu bằng PK 05 06.
    private static boolean daKetThuc(byte[] tep) {
        int i = tep.length - 22;
        return i >= 0 && tep[i] == 'P' && tep[i+1] == 'K' && tep[i+2] == 5 && tep[i+3] == 6;
    }

    @Test
    void docXongNguonMoiGuiByteDauTienVaXoaTepTam() throws Exception {
        long truoc = soTepTam();
        var daDocXong = new AtomicBoolean();
        var response = new MockHttpServletResponse() {
            @Override
            public ServletOutputStream getOutputStream() {
                assertThat(daDocXong).as("mạng chậm không được giữ giao dịch CSDL").isTrue();
                return super.getOutputStream();
            }
        };
        ExcelHttp.ghi(response, "tam.xlsx", "Test", List.of("Mã"), writer -> {
            ghiNhieuDong(writer);
            daDocXong.set(true);
        });
        assertThat(response.getContentLengthLong()).isEqualTo(response.getContentAsByteArray().length);
        assertThat(soTepTam()).isEqualTo(truoc);
    }

    private static long soTepTam() throws Exception {
        try (var ds = Files.list(Path.of(System.getProperty("java.io.tmpdir")))) {
            return ds.filter(p -> p.getFileName().toString().matches("bluemoon-.*[.]xlsx")).count();
        }
    }

    @Test
    void loiKhiDangDocThiChuaGuiGiVaXoaTepTam() throws Exception {
        long truoc = soTepTam();
        var response = new MockHttpServletResponse();
        assertThatThrownBy(() -> ExcelHttp.ghi(response, "loi.xlsx", "Test", List.of("Mã"), writer -> {
            ghiNhieuDong(writer);
            throw new CannotAcquireLockException("deadlock");
        })).isInstanceOf(CannotAcquireLockException.class);
        assertThat(response.isCommitted()).isFalse();
        assertThat(response.getContentAsByteArray()).isEmpty();
        assertThat(response.getContentType()).as("để trống cho JSON báo lỗi").isNull();
        assertThat(soTepTam()).isEqualTo(truoc);
    }

    @Test
    void tepLonVanDuSoDongVaCoKetThucZip() throws Exception {
        var response = new MockHttpServletResponse();
        ExcelHttp.ghi(response, "du.xlsx", "Test", List.of("Mã"), ExcelHttpTest::ghiNhieuDong);
        var tep = response.getContentAsByteArray();
        assertThat(tep.length).isGreaterThan(64 * 1024);
        assertThat(daKetThuc(tep)).isTrue();
        assertThat(DocExcel.doc(tep)).hasSize(8001);
    }
}
