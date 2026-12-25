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

    /** Chữ bất kỳ người dùng gõ vào thì tệp vẫn mở được và đọc lại đúng chữ đó; chỉ mất những ký tự XML không cho phép. */
    @Test
    void chuBatKyDocLaiDung() throws Exception {
        long hat = Long.getLong("excel.hat", System.nanoTime());
        Random r = new Random(hat);
        String[] manh = {"\uFFFF", "\uFFFE", "\uD83D\uDE00", "\uD83D", "\uDE00", "\r\n", "\r", "\n", "\t", " ", "\u0000", "\u0008", "\u001F", "\u007F", "\u0085", "\u2028", "_x0041_", "_x", "_x000D_",
                "&amp;", "&", "<", ">", "\"", "'", "]]>", "<!--", "=1+1", "@SUM(A1)", "-5", "0012", "Nguyễn", "ê\u0323", "a"};
        var vao = new java.util.ArrayList<List<String>>();
        vao.add(List.of("_x\uFFFF0041_", "_\u0000x0041_", "_x0012_x0041_", "_x005F_x0041_"));
        for (int i = 0; i < 3000; i++) {
            var dong = new java.util.ArrayList<String>();
            for (int c = 0; c < 4; c++) {
                var b = new StringBuilder("c");
                for (int k = r.nextInt(6); k > 0; k--) b.append(r.nextInt(4) == 0 ? String.valueOf((char) r.nextInt(0x10000)) : manh[r.nextInt(manh.length)]);
                dong.add(b.toString());
            }
            vao.add(dong);
        }
        var response = new MockHttpServletResponse();
        ExcelHttp.ghi(response, "la.xlsx", "Tên <&> 'lạ'", List.of("Một", "Hai & <ba>", "Ba", "Bốn"), w -> {
            for (var d : vao) w.ghi(new java.util.ArrayList<>(d));
        });
        var ra = DocExcel.doc(response.getContentAsByteArray());
        assertThat(ra.getFirst()).containsExactly("Một", "Hai & <ba>", "Ba", "Bốn");
        for (int i = 0; i < vao.size(); i++) {
            assertThat(ra.get(i + 1)).as("hạt %d", hat).isEqualTo(vao.get(i).stream().map(ExcelHttpTest::boKyTuCam).toList());
        }
    }

    /** Theo chuẩn XML 1.0: https://www.w3.org/TR/xml/#charsets */
    private static String boKyTuCam(String s) {
        var b = new StringBuilder();
        s.codePoints().filter(c -> c == 9 || c == 10 || c == 13 || c >= 0x20 && c <= 0xD7FF || c >= 0xE000 && c <= 0xFFFD || c >= 0x10000)
                .forEach(b::appendCodePoint);
        return b.toString();
    }
}
