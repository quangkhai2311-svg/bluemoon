package vn.edu.hust.bluemoon.api;

import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import vn.edu.hust.bluemoon.chung.XuatExcel;

/**
 * Xuất Excel qua tệp tạm: đọc xong CSDL rồi mới gửi cho trình duyệt.
 * Mạng chậm không giữ kết nối CSDL, lỗi khi đang đọc luôn trả được JSON, và RAM vẫn O(1).
 */
public final class ExcelHttp {
    private ExcelHttp() {}

    public static void ghi(HttpServletResponse response, String ten, String sheet, List<String> cot,
                           XuatExcel.NguonDong nguon) throws IOException {
        // createTempFile chỉ cho chủ tiến trình đọc; tệp có dữ liệu cá nhân nên luôn xóa ngay sau khi gửi.
        Path tepTam = Files.createTempFile("bluemoon-", ".xlsx");
        try {
            try (var out = new BufferedOutputStream(Files.newOutputStream(tepTam), 64 * 1024)) {
                XuatExcel.ghiStream(out, sheet, cot, nguon);
            }
            response.setContentType(XuatExcel.KIEU_NOI_DUNG);
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                    ContentDisposition.attachment().filename(ten, StandardCharsets.UTF_8).build().toString());
            response.setContentLengthLong(Files.size(tepTam));
            Files.copy(tepTam, response.getOutputStream());
        } finally {
            Files.deleteIfExists(tepTam);
        }
    }
}
