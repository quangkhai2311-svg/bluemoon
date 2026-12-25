package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.TimeZone;
import org.junit.jupiter.api.Test;
import vn.edu.hust.bluemoon.cauhinh.ThoiGianConfig;

/** Máy chủ đặt giờ nào thì ứng dụng cũng ghi giờ Việt Nam. Chạy trong JVM riêng vì múi giờ mặc định là chung cho cả tiến trình. */
class MuiGioTest {

    /** Nạp lớp chính như lúc khởi động rồi in múi giờ. */
    static final class InMuiGio {
        public static void main(String[] args) throws Exception {
            String truoc = TimeZone.getDefault().getID();
            Class.forName(BlueMoonApplication.class.getName());
            System.out.print(truoc + " -> " + TimeZone.getDefault().getID());
        }
    }

    @Test
    void mayChuDatUtcVanGhiGioVietNam() throws Exception {
        Process p = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-Duser.timezone=UTC",
                "-cp", System.getProperty("surefire.test.class.path", System.getProperty("java.class.path")), InMuiGio.class.getName())
                .redirectErrorStream(true).start();
        String ra = new String(p.getInputStream().readAllBytes());
        assertThat(p.waitFor()).as(ra).isZero();
        assertThat(ra).isEqualTo("UTC -> " + ThoiGianConfig.MUI_GIO.getId());
    }
}
