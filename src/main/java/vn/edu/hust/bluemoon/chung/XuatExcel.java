package vn.edu.hust.bluemoon.chung;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;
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
        void ghi(List<Object> giaTriCacO) throws IOException;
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
            nguonDong.cungCap(giaTriCacO -> ghiDongXml(w, soDong[0]++, giaTriCacO, false));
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
            } else if (v instanceof Number so && !tieuDe && laSoHuuHan(so)) {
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
                // Bỏ ký tự cấm trước: bỏ sau thì phần còn lại có thể ghép thành một mã mới.
                w.write(GIONG_MA_THOAT.matcher(thoat(v.toString())).replaceAll("_x005F_"));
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

    private static boolean laSoHuuHan(Number n) {
        if (n instanceof Double d) return Double.isFinite(d);
        if (n instanceof Float f) return Float.isFinite(f);
        return true;
    }

    /** Tên sheet tối đa 31 ký tự, không chứa : \ / ? * [ ], không để dấu nháy đơn ở đầu/cuối và không trùng tên cấm "History". */
    private static String tenSheet(String ten) {
        String t = (ten == null ? "" : ten).replaceAll("[:\\\\/?*\\[\\]]", " ").trim();
        while (t.startsWith("'")) t = t.substring(1).trim();
        while (t.endsWith("'")) t = t.substring(0, t.length() - 1).trim();
        if (t.length() > 31) {
            int viTriCat = Character.isHighSurrogate(t.charAt(30)) ? 30 : 31;
            t = t.substring(0, viTriCat).trim();
            while (t.endsWith("'")) t = t.substring(0, t.length() - 1).trim();
        }
        if (t.isEmpty() || "history".equalsIgnoreCase(t)) return "Sheet1";
        return t;
    }

    /** "_x0041_" trong ô chữ được Excel đọc thành "A", nên dấu gạch dưới đứng trước phải viết bằng chính mã của nó. */
    private static final Pattern GIONG_MA_THOAT = Pattern.compile("_(?=x[0-9A-Fa-f]{4}_)");

    /** Thoát ký tự XML và bỏ ký tự XML 1.0 không cho phép: chỉ một ký tự như vậy là Excel không mở được cả tệp. */
    static String thoat(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0, ma; i < s.length(); i += Character.charCount(ma)) {
            ma = s.codePointAt(i);
            switch (ma) {
                case '&' -> b.append("&amp;");
                case '<' -> b.append("&lt;");
                case '>' -> b.append("&gt;");
                case '"' -> b.append("&quot;");
                case '\r' -> b.append("&#13;"); // để nguyên thì bộ đọc XML đổi thành \n
                default -> {
                    if (hopLe(ma)) b.appendCodePoint(ma);
                }
            }
        }
        return b.toString();
    }

    private static boolean hopLe(int ma) {
        return ma == '\t' || ma == '\n' || ma >= 0x20 && ma <= 0xD7FF || ma >= 0xE000 && ma <= 0xFFFD || ma >= 0x10000;
    }

    private static void ghiEntry(ZipOutputStream zip, String ten, String noiDung) throws IOException {
        zip.putNextEntry(new ZipEntry(ten));
        zip.write(noiDung.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
