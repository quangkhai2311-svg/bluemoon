package vn.edu.hust.bluemoon.chung;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Ghi file Excel (.xlsx) theo cơ chế streaming trực tiếp ra OutputStream (O(1) RAM, ~16 KB buffer).
 * Không bao giờ gom toàn bộ bảng vào List<List<Object>>, StringBuilder hay ByteArrayOutputStream trên Heap.
 * Dùng cho US-007 (xuất danh sách cư dân theo keyset pagination) và US-015 (xuất thống kê thực thu).
 */
public final class XuatExcel {

    public static final String KIEU_NOI_DUNG = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    @FunctionalInterface
    public interface DongWriter {
        void ghi(List<Object> dong) throws IOException;
    }

    @FunctionalInterface
    public interface NguonDong {
        void cungCap(DongWriter writer) throws IOException;
    }

    private XuatExcel() {
    }

    /** Ghi trực tiếp file .xlsx nén ZIP ra OutputStream của HTTP Response, mỗi dòng ghi xong xả ngay khỏi RAM. */
    public static void ghiStream(OutputStream out, String tenSheet, List<String> tieuDe, NguonDong nguonDong) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
            ghiEntry(zip, "[Content_Types].xml", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                    <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                    <Default Extension="xml" ContentType="application/xml"/>
                    <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                    <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                    <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
                    </Types>""");
            ghiEntry(zip, "_rels/.rels", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                    <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                    </Relationships>""");
            ghiEntry(zip, "xl/workbook.xml", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                    <sheets><sheet name="%s" sheetId="1" r:id="rId1"/></sheets>
                    </workbook>""".formatted(thoat(tenSheet(tenSheet))));
            ghiEntry(zip, "xl/_rels/workbook.xml.rels", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                    <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                    <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
                    </Relationships>""");
            ghiEntry(zip, "xl/styles.xml", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                    <fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts>
                    <fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills>
                    <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
                    <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
                    <cellXfs count="3"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/><xf numFmtId="3" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/></cellXfs>
                    </styleSheet>""");

            zip.putNextEntry(new ZipEntry("xl/worksheets/sheet1.xml"));
            BufferedWriter w = new BufferedWriter(new OutputStreamWriter(zip, StandardCharsets.UTF_8), 16_384);
            w.write("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
            w.write("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>");
            ghiDongXml(w, 1, tieuDe, true);
            int[] soDong = {2};
            nguonDong.cungCap(dong -> ghiDongXml(w, soDong[0]++, dong, false));
            w.write("</sheetData></worksheet>");
            w.flush();
            zip.closeEntry();
            zip.finish();
        }
    }

    private static void ghiDongXml(BufferedWriter w, int soDong, List<?> o, boolean tieuDe) throws IOException {
        w.write("<row r=\"");
        w.write(Integer.toString(soDong));
        w.write("\">");
        for (int c = 0; c < o.size(); c++) {
            Object v = o.get(c);
            if (v == null) continue;
            String ref = cot(c) + soDong;
            if (v instanceof BigDecimal so && !tieuDe) {
                w.write("<c r=\"");
                w.write(ref);
                w.write("\" s=\"2\"><v>");
                w.write(so.toPlainString());
                w.write("</v></c>");
            } else if (v instanceof Number so && !tieuDe) {
                w.write("<c r=\"");
                w.write(ref);
                w.write("\"><v>");
                w.write(so.toString());
                w.write("</v></c>");
            } else {
                w.write("<c r=\"");
                w.write(ref);
                w.write("\" t=\"inlineStr\"");
                if (tieuDe) w.write(" s=\"1\"");
                w.write("><is><t xml:space=\"preserve\">");
                ghiThoat(w, v.toString());
                w.write("</t></is></c>");
            }
        }
        w.write("</row>");
    }

    /** 0 → A, 25 → Z, 26 → AA */
    static String cot(int i) {
        StringBuilder s = new StringBuilder();
        for (int n = i + 1; n > 0; n = (n - 1) / 26) s.insert(0, (char) ('A' + (n - 1) % 26));
        return s.toString();
    }

    /** Tên sheet tối đa 31 ký tự, không chứa : \ / ? * [ ] */
    private static String tenSheet(String ten) {
        String t = ten.replaceAll("[:\\\\/?*\\[\\]]", " ");
        return t.length() > 31 ? t.substring(0, 31) : t;
    }

    /** Thoát ký tự XML và bỏ ký tự điều khiển không hợp lệ trong XML 1.0. */
    static String thoat(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '&' -> b.append("&amp;");
                case '<' -> b.append("&lt;");
                case '>' -> b.append("&gt;");
                case '"' -> b.append("&quot;");
                default -> {
                    if (ch >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') b.append(ch);
                }
            }
        }
        return b.toString();
    }

    private static void ghiThoat(BufferedWriter w, String s) throws IOException {
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '&' -> w.write("&amp;");
                case '<' -> w.write("&lt;");
                case '>' -> w.write("&gt;");
                case '"' -> w.write("&quot;");
                default -> {
                    if (ch >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') w.write(ch);
                }
            }
        }
    }

    private static void ghiEntry(ZipOutputStream zip, String ten, String noiDung) throws IOException {
        zip.putNextEntry(new ZipEntry(ten));
        zip.write(noiDung.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
