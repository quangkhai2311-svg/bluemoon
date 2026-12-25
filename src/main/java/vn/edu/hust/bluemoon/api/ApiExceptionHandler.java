package vn.edu.hust.bluemoon.api;

import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.LockTimeoutException;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PessimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.util.DisconnectedClientHelper;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.LoiCsdl;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.thuphi.entity.XungDotMaPhienException;

/**
 * Chuẩn hóa phản hồi lỗi JSON cho toàn bộ hệ thống REST API (kể cả lỗi 404/405 ở tầng routing).
 * Mọi lỗi 400/404/405/409/500 đều được bắt và trả về đúng mã HTTP JSON, tuyệt đối không trôi sang /error.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> khongCoQuyen(AccessDeniedException e, HttpServletRequest req) {
        log.warn("Từ chối quyền: {} {}", req.getMethod(), req.getRequestURI());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("thongBao", "Bạn không có quyền thực hiện thao tác này"));
    }

    @ExceptionHandler(NghiepVuException.class)
    public ResponseEntity<Map<String, Object>> nghiepVu(NghiepVuException e) {
        String thongBao = e.getLoi().values().stream().findFirst().orElse("Dữ liệu không hợp lệ");
        return ResponseEntity.badRequest().body(Map.of("thongBao", thongBao, "loi", e.getLoi()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> loiValid(MethodArgumentNotValidException e) {
        Map<String, String> loi = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(fe -> loi.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
        String thongBao = loi.values().stream().findFirst().orElse("Dữ liệu không hợp lệ");
        return ResponseEntity.badRequest().body(Map.of("thongBao", thongBao, "loi", loi));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> loiRangBuoc(ConstraintViolationException e) {
        Map<String, String> loi = new LinkedHashMap<>();
        e.getConstraintViolations().forEach(v -> {
            String p = v.getPropertyPath().toString();
            String truong = p.contains(".") ? p.substring(p.lastIndexOf('.') + 1) : (p.isEmpty() ? "chung" : p);
            loi.putIfAbsent(truong, v.getMessage());
        });
        String thongBao = loi.values().stream().findFirst().orElse("Dữ liệu không hợp lệ");
        return ResponseEntity.badRequest().body(Map.of("thongBao", thongBao, "loi", loi));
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

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> saiKieuNoiDung(HttpMediaTypeNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(Map.of("thongBao", "Định dạng dữ liệu gửi lên không được hỗ trợ (cần application/json)"));
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<Void> khongHoTroDinhDangTraVe(HttpMediaTypeNotAcceptableException e) {
        return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE).build();
    }

    @ExceptionHandler({ConcurrencyFailureException.class, PessimisticLockingFailureException.class,
            CannotAcquireLockException.class, OptimisticLockingFailureException.class, QueryTimeoutException.class,
            LockTimeoutException.class, OptimisticLockException.class, PessimisticLockException.class})
    public ResponseEntity<Map<String, Object>> xungDotKhoa(Exception e) {
        log.warn("Xung đột khóa, đã rollback: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("thongBao", "Dữ liệu đang được người khác xử lý, vui lòng thử lại sau giây lát"));
    }

    /** Trang chỉ đọc không được chạy lại: dòng cha bị xóa đúng lúc đang đọc dòng con. */
    @ExceptionHandler({EntityNotFoundException.class, JpaObjectRetrievalFailureException.class})
    public ResponseEntity<Map<String, Object>> vuaBiXoa(Exception e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("thongBao", "Dữ liệu vừa bị người khác xóa, hãy tải lại trang"));
    }

    @ExceptionHandler(XungDotMaPhienException.class)
    public ResponseEntity<Map<String, Object>> trungPhien(XungDotMaPhienException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("thongBao", e.getMessage()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> rangBuocDb(DataIntegrityViolationException e) {
        // Hai khoản phải thu khác nhau không chia sẻ khóa dòng. UNIQUE vẫn phân xử nếu mã phiên trùng.
        if (LoiCsdl.trungKhoa(e)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("thongBao", "Dữ liệu đã tồn tại. Hãy kiểm tra lại trước khi lưu."));
        }
        return loiHeThong(e);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> loiHeThong(Exception e) {
        // Đóng tab hoặc rớt mạng giữa chừng: không còn ai để trả lời, và không phải lỗi của máy chủ.
        if (DisconnectedClientHelper.isClientDisconnectedException(e)) {
            log.debug("Trình duyệt đã ngắt kết nối: {}", e.getMessage());
            return null;
        }
        // Lỗi CSDL phát sinh trong beforeCommit flush có thể nằm trong PersistenceException/JpaSystemException thô.
        if (LoiCsdl.trungKhoa(e)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("thongBao", "Dữ liệu đã tồn tại. Hãy kiểm tra lại trước khi lưu."));
        }
        if (LoiCsdl.deadlock(e) || LoiCsdl.hetGioChoKhoa(e)) {
            return xungDotKhoa(e);
        }
        log.error("Lỗi nội bộ chưa xử lý tại REST API", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("thongBao", "Lỗi hệ thống nội bộ, vui lòng thử lại sau"));
    }
}
