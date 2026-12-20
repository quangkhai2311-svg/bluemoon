package vn.edu.hust.bluemoon.chung;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Ghi một bảng ra file Excel (.xlsx) không cần thư viện ngoài: file .xlsx là gói zip các file XML (Office Open XML).
 * Dòng đầu là tiêu đề in đậm; ô kiểu BigDecimal ghi dạng số để Excel cộng được, còn lại ghi dạng chữ.
 * Dùng cho US-007 (xuất danh sách cư dân) và US-015 (xuất thống kê thực thu).
 */
public final class XuatExcel {

    public static final String KIEU_NOI_DUNG = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private XuatExcel() {
    }

    public static byte[] taoFile(String tenSheet, List<String> tieuDe, List<List<Object>> dong) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
            ghi(zip, "[Content_Types].xml", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                    <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                    <Default Extension="xml" ContentType="application/xml"/>
                    <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                    <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                    <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
                    </Types>""");
            ghi(zip, "_rels/.rels", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                    <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                    </Relationships>""");
            ghi(zip, "xl/workbook.xml", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                    <sheets><sheet name="%s" sheetId="1" r:id="rId1"/></sheets>
                    </workbook>""".formatted(thoat(tenSheet(tenSheet))));
            ghi(zip, "xl/_rels/workbook.xml.rels", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                    <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                    <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
                    </Relationships>""");
            // kiểu 0: thường; kiểu 1: in đậm (tiêu đề); kiểu 2: số có ngăn cách hàng nghìn
            ghi(zip, "xl/styles.xml", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                    <fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts>
                    <fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills>
                    <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
                    <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
                    <cellXfs count="3"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/><xf numFmtId="3" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/></cellXfs>
                    </styleSheet>""");
            StringBuilder sb = new StringBuilder("""
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""");
            dongXml(sb, 1, List.copyOf(tieuDe), true);
            for (int i = 0; i < dong.size(); i++) dongXml(sb, i + 2, dong.get(i), false);
            sb.append("</sheetData></worksheet>");
            ghi(zip, "xl/worksheets/sheet1.xml", sb.toString());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    private static void dongXml(StringBuilder sb, int soDong, List<?> o, boolean tieuDe) {
        sb.append("<row r=\"").append(soDong).append("\">");
        for (int c = 0; c < o.size(); c++) {
            Object v = o.get(c);
            String ref = cot(c) + soDong;
            if (v == null) continue;
            if (v instanceof BigDecimal so && !tieuDe) {
                sb.append("<c r=\"").append(ref).append("\" s=\"2\"><v>").append(so.toPlainString()).append("</v></c>");
            } else if (v instanceof Number so && !tieuDe) {
                sb.append("<c r=\"").append(ref).append("\"><v>").append(so).append("</v></c>");
            } else {
                sb.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"").append(tieuDe ? " s=\"1\"" : "")
                  .append("><is><t xml:space=\"preserve\">").append(thoat(v.toString())).append("</t></is></c>");
            }
        }
        sb.append("</row>");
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
        for (char ch : s.toCharArray()) {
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

    private static void ghi(ZipOutputStream zip, String ten, String noiDung) throws IOException {
        zip.putNextEntry(new ZipEntry(ten));
        zip.write(noiDung.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
