package vn.edu.hust.bluemoon.cauhinh;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Path;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.metadata.MethodDescriptor;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.validation.annotation.Validated;
import vn.edu.hust.bluemoon.chung.LoiCsdl;
import vn.edu.hust.bluemoon.chung.NghiepVuException;

/**
 * Chạy mọi annotation kiểm tra trên tham số hàm service (form gắn {@code @Valid}, hoặc ràng buộc đặt thẳng trên tham số)
 * rồi báo hết lỗi một lần, nên thân hàm service không còn bước kiểm tra dữ liệu gửi lên. Nhóm ràng buộc chọn bằng
 * {@code @Validated(TaoMoi.class)} trên hàm.
 * Thứ tự: sau kiểm quyền, để người không có quyền không dò được dữ liệu qua thông báo lỗi; trước giao dịch, để lần đọc
 * của annotation không mở snapshot sớm, trước khi service giữ các dòng nó cần.
 * Hai người cùng qua bước kiểm tra rồi cùng thêm một mã thì UNIQUE loại người sau; khi đó kiểm tra lại để báo đúng trường
 * và đúng câu của {@code @KhongTrung}, thay vì một lỗi trùng chung chung.
 */
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 15)
public class KiemTraNhapLieuAspect {

    /** Hàm của lớp thật, nhóm ràng buộc; {@code hamThat} null khi hàm không có gì để kiểm tra. */
    private record CachKiemTra(Method hamThat, Class<?>[] nhom) {}

    private final Map<Method, CachKiemTra> boNho = new ConcurrentHashMap<>();
    private final Validator validator;

    public KiemTraNhapLieuAspect(Validator validator) {
        this.validator = validator;
    }

    @Around("execution(* vn.edu.hust.bluemoon..service.*Service.*(*, ..))")
    public Object kiemTra(ProceedingJoinPoint jp) throws Throwable {
        Object service = jp.getTarget();
        CachKiemTra cach = boNho.computeIfAbsent(((MethodSignature) jp.getSignature()).getMethod(), m -> phanTich(m, service.getClass()));
        if (cach.hamThat() == null) return jp.proceed();
        nemNeuCoLoi(cach, service, jp.getArgs());
        try {
            return jp.proceed();
        } catch (RuntimeException e) {
            // Còn trong giao dịch của hàm ngoài thì giao dịch đó đã hỏng, không hỏi thêm được.
            // Bắt RuntimeException thay vì chỉ DataIntegrityViolationException để bao gồm cả ConstraintViolationException thô từ flush beforeCommit.
            if (LoiCsdl.trungKhoa(e) && !TransactionSynchronizationManager.isActualTransactionActive()) {
                nemNeuCoLoi(cach, service, jp.getArgs());
            }
            throw e;
        }
    }

    private void nemNeuCoLoi(CachKiemTra cach, Object service, Object[] doiSo) {
        Map<String, String> loi = new LinkedHashMap<>();
        Parameter[] thamSo = cach.hamThat().getParameters();
        for (int i = 0; i < thamSo.length; i++) {
            if (doiSo[i] == null && thamSo[i].isAnnotationPresent(Valid.class)) loi.put("chung", "Dữ liệu gửi lên không được rỗng");
        }
        for (ConstraintViolation<Object> v : validator.forExecutables()
                .validateParameters(service, cach.hamThat(), doiSo, cach.nhom())) {
            loi.putIfAbsent(tenTruong(v.getPropertyPath(), thamSo), v.getMessage());
        }
        if (!loi.isEmpty()) throw new NghiepVuException(loi);
    }

    private CachKiemTra phanTich(Method m, Class<?> lop) {
        Method hamThat = AopUtils.getMostSpecificMethod(m, lop);
        MethodDescriptor moTa = validator.getConstraintsForClass(hamThat.getDeclaringClass())
                .getConstraintsForMethod(hamThat.getName(), hamThat.getParameterTypes());
        if (moTa == null || !moTa.hasConstrainedParameters()) return new CachKiemTra(null, null);
        Validated nhom = hamThat.getAnnotation(Validated.class);
        return new CachKiemTra(hamThat, nhom == null ? new Class<?>[0] : nhom.value());
    }

    /**
     * Đường dẫn "tao.f.maHo" thành "maHo", "loc.thang" thành "thang", "tach.f.thanhVien[0].quanHe" thành "thanhVien[0].quanHe".
     * Phần tử null trong danh sách báo ở chính danh sách.
     */
    private static String tenTruong(Path duongDan, Parameter[] thamSo) {
        String[] cacDoan = StreamSupport.stream(duongDan.spliterator(), false).map(Object::toString).toArray(String[]::new);
        if (cacDoan.length == 2) {
            boolean caForm = Stream.of(thamSo).anyMatch(p -> p.getName().equals(cacDoan[1]) && p.isAnnotationPresent(Valid.class));
            return caForm ? "chung" : cacDoan[1];
        }
        String ten = String.join(".", java.util.Arrays.copyOfRange(cacDoan, 2, cacDoan.length));
        return ten.replaceFirst("(\\[\\d+])?\\.?<list element>$", "");
    }
}
