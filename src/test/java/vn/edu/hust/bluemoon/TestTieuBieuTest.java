package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** docs/kiem-thu/Test_tieu_bieu.md chỉ được nhắc tới test có thật. Đổi tên test mà quên trang đó thì đỏ. */
class TestTieuBieuTest {

    @Test
    void moiTestDuocNhacDeuCoThat() throws IOException {
        String trang = Files.readString(Path.of("docs/kiem-thu/Test_tieu_bieu.md"));
        var java = Pattern.compile("`(\\w+Test)\\.(\\w+)`").matcher(trang).results().toList();
        var js = Pattern.compile("`([\\w-]+\\.test\\.jsx?)` › ([^|]+?) \\|").matcher(trang).results().toList();
        assertThat(java).hasSizeGreaterThan(40);
        assertThat(js).hasSizeGreaterThan(12);
        assertThat(trang.split("› ")).as("mọi dòng nhắc test giao diện đều phải được đọc").hasSize(js.size() + 1);
        for (var m : java) {
            assertThat(nguon("src/test/java", m.group(1) + ".java")).as(m.group()).containsPattern("void " + m.group(2) + "\\(");
        }
        for (var m : js) {
            assertThat(nguon("frontend/src/__tests__", m.group(1))).as(m.group()).contains(m.group(2));
        }
    }

    private static String nguon(String goc, String ten) throws IOException {
        try (var ds = Files.walk(Path.of(goc))) {
            var tep = ds.filter(p -> p.getFileName().toString().equals(ten)).collect(Collectors.toList());
            assertThat(tep).as(ten).hasSize(1);
            return Files.readString(tep.get(0));
        }
    }
}
