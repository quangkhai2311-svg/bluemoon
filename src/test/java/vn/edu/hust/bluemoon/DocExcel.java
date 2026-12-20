package vn.edu.hust.bluemoon;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Đọc lại file .xlsx do XuatExcel tạo, để test so sánh dòng và cột với trang đang hiển thị. */
final class DocExcel {

    private DocExcel() {
    }

    static List<List<String>> doc(byte[] xlsx) throws IOException {
        String sheet = null;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(xlsx))) {
            for (ZipEntry e; (e = zip.getNextEntry()) != null; ) {
                if (e.getName().equals("xl/worksheets/sheet1.xml")) sheet = new String(zip.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        if (sheet == null) throw new IOException("Không có sheet1.xml");
        List<List<String>> dong = new ArrayList<>();
        Matcher row = Pattern.compile("<row[^>]*>(.*?)</row>").matcher(sheet);
        while (row.find()) {
            List<String> o = new ArrayList<>();
            Matcher c = Pattern.compile("<c r=\"([A-Z]+)\\d+\"[^>]*>(?:<is><t[^>]*>(.*?)</t></is>|<v>(.*?)</v>)</c>").matcher(row.group(1));
            while (c.find()) {
                int cot = c.group(1).charAt(0) - 'A';
                while (o.size() < cot) o.add("");
                o.add(c.group(2) != null ? c.group(2).replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"") : c.group(3));
            }
            dong.add(o);
        }
        return dong;
    }
}
