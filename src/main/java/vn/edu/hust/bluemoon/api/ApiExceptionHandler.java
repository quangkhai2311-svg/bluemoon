package vn.edu.hust.bluemoon.api;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.NghiepVuException;

/**
 * Chuẩn hóa phản hồi lỗi JSON cho toàn bộ REST API dưới gói api/.
 * Mọi lỗi 400/404/405/409/500 đều được bắt và trả về đúng mã HTTP, tuyệt đối không trôi sang /error biến thành 401.
 */
@RestControllerAdvice(basePackages = "vn.edu.hust.bluemoon.api")
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> khongCoQuyen(AccessDeniedException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("thongBao", "Bạn không có quyền thực hiện thao tác này"));
    }

    @ExceptionHandler(NghiepVuException.class)
    public ResponseEntity<Map<String, Object>> nghiepVu(NghiepVuException e) {
        String thongBao = e.getLoi().values().stream().findFirst().orElse("Dữ liệu không hợp lệ");
        return ResponseEntity.badRequest().body(Map.of("thongBao", thongBao, "loi", e.getLoi()));
    }

    @ExceptionHandler({KhongTimThayException.class, NoResourceFoundException.class})
    public ResponseEntity<Map<String, Object>> khongTimThay(Exception e) {
        String msg = e instanceof KhongTimThayException ? e.getMessage() : "Không tìm thấy tài nguyên yêu cầu";
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("thongBao", msg));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class, IllegalArgumentException.class})
    public ResponseEntity<Map<String, Object>> thamSoKhongHopLe(Exception e) {
        return ResponseEntity.badRequest().body(Map.of("thongBao", "Dữ liệu hoặc tham số gửi lên không hợp lệ"));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> saiPhuongThuc(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(Map.of("thongBao", "Phương thức HTTP không được hỗ trợ"));
    }

    @ExceptionHandler({PessimisticLockingFailureException.class, CannotAcquireLockException.class,
            OptimisticLockingFailureException.class, QueryTimeoutException.class})
    public ResponseEntity<Map<String, Object>> xungDotKhoa(Exception e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("thongBao", "Dữ liệu đang được người khác xử lý, vui lòng thử lại sau giây lát"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> loiHeThong(Exception e) {
        log.error("Lỗi nội bộ chưa xử lý tại REST API", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("thongBao", "Lỗi hệ thống nội bộ, vui lòng thử lại sau"));
    }
}
