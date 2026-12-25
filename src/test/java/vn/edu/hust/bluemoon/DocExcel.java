package vn.edu.hust.bluemoon;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * Đọc lại file .xlsx do XuatExcel tạo, để test so sánh dòng và cột với trang đang hiển thị.
 * Dùng bộ đọc XML chuẩn: tệp sai cú pháp thì Excel không mở được, và ở đây cũng phải lỗi.
 */
final class DocExcel {

    private static final Pattern MA_THOAT = Pattern.compile("_x([0-9A-Fa-f]{4})_");

    private DocExcel() {
    }

    static List<List<String>> doc(byte[] xlsx) throws IOException {
        Document sheet = null;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(xlsx))) {
            for (ZipEntry e; (e = zip.getNextEntry()) != null; ) {
                Document d = xml(e.getName(), zip.readAllBytes());
                if (e.getName().equals("xl/worksheets/sheet1.xml")) sheet = d;
            }
        }
        if (sheet == null) throw new IOException("Không có sheet1.xml");
        List<List<String>> dong = new ArrayList<>();
        for (Element row : con(sheet.getDocumentElement(), "row")) {
            List<String> o = new ArrayList<>();
            for (Element c : con(row, "c")) {
                int cot = c.getAttribute("r").charAt(0) - 'A';
                while (o.size() < cot) o.add("");
                // Excel hiểu _x0041_ trong ô chữ là ký tự có mã 41, còn ô số thì không.
                String chu = c.getTextContent();
                o.add(c.getAttribute("t").equals("inlineStr")
                        ? MA_THOAT.matcher(chu).replaceAll(m -> java.util.regex.Matcher.quoteReplacement(String.valueOf((char) Integer.parseInt(m.group(1), 16)))) : chu);
            }
            dong.add(o);
        }
        return dong;
    }

    private static Document xml(String ten, byte[] noiDung) throws IOException {
        try {
            var may = DocumentBuilderFactory.newInstance().newDocumentBuilder();
            may.setErrorHandler(null);
            return may.parse(new ByteArrayInputStream(noiDung));
        } catch (Exception e) {
            throw new IOException("Excel không mở được " + ten + ": " + e.getMessage(), e);
        }
    }

    private static List<Element> con(Element cha, String the) {
        var ds = cha.getElementsByTagName(the);
        List<Element> kq = new ArrayList<>(ds.getLength());
        for (int i = 0; i < ds.getLength(); i++) kq.add((Element) ds.item(i));
        return kq;
    }
}
