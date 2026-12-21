package vn.edu.hust.bluemoon.chung;

import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.Phonenumber;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.groups.Default;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Gom các lỗi nhập liệu của một form rồi báo một lần, để người dùng thấy hết trường sai.
 * Hỗ trợ tích hợp trực tiếp Jakarta Bean Validation (@Valid + Custom @Constraint) qua {@link #tu(Object, Class[])},
 * giúp khai báo giới hạn cột DB / định dạng 1 nơi duy nhất trên Form/DTO mà vẫn gom chung được lỗi nghiệp vụ tra DB.
 */
public final class KiemTra {

    public static final BigDecimal DIEN_TICH_TOI_DA = new BigDecimal("999999.99");
    public static final String MA_VUNG_MAC_DINH = "VN";
    private static final PhoneNumberUtil PHONE_UTIL = PhoneNumberUtil.getInstance();

    /** Nhóm ràng buộc chỉ áp dụng khi tạo mới (kế thừa Default nên tự chạy cả ràng buộc chung). */
    public interface TaoMoi extends Default {}

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    private final Map<String, String> loi = new LinkedHashMap<>();

    /** Chạy Jakarta Bean Validation trên bean/form và gom toàn bộ lỗi vào KiemTra. */
    public static KiemTra tu(Object bean, Class<?>... groups) {
        return new KiemTra().kiemTraBean(bean, groups);
    }

    public KiemTra kiemTraBean(Object bean, Class<?>... groups) {
        if (bean == null) {
            loi.putIfAbsent("chung", "Dữ liệu gửi lên không được rỗng");
            return this;
        }
        Set<ConstraintViolation<Object>> viPham = groups.length == 0
                ? VALIDATOR.validate(bean)
                : VALIDATOR.validate(bean, groups);
        for (ConstraintViolation<Object> v : viPham) {
            String truong = v.getPropertyPath().toString();
            loi.putIfAbsent(truong.isEmpty() ? "chung" : truong, v.getMessage());
        }
        return this;
    }

    public KiemTra batBuoc(String truong, String giaTri, String tenHienThi) {
        if (giaTri == null || giaTri.isBlank()) loi.putIfAbsent(truong, "Chưa nhập " + tenHienThi);
        return this;
    }

    /** Dùng cho ô chọn (căn hộ, vai trò...). */
    public KiemTra phaiChon(String truong, Object giaTri, String tenHienThi) {
        if (giaTri == null) loi.putIfAbsent(truong, "Chưa chọn " + tenHienThi);
        return this;
    }

    public KiemTra batBuoc(String truong, Object giaTri, String tenHienThi) {
        if (giaTri == null) loi.putIfAbsent(truong, "Chưa nhập " + tenHienThi);
        return this;
    }

    /**
     * Kiểm tra độ dài tối đa khớp trực tiếp {@code @Column(length)} của Entity qua {@link BangEntity#doDaiCot}.
     * Cấm truyền con số {@code max} bằng tay để đảm bảo Single Source of Truth với lược đồ CSDL.
     */
    public KiemTra toiDa(Class<? extends ThucThe> entityClass, String truong, String giaTri, String tenHienThi) {
        int max = BangEntity.doDaiCot(entityClass, truong);
        if (giaTri != null && giaTri.length() > max) {
            loi.putIfAbsent(truong, tenHienThi + " tối đa " + max + " ký tự");
        }
        return this;
    }

    /**
     * Kiểm tra số điện thoại theo định dạng thật của từng quốc gia qua Google libphonenumber:
     * - Số nội địa (không có dấu '+') mặc định đối chiếu theo vùng Việt Nam ("VN").
     * - Số quốc tế bắt đầu bằng '+' (VD: +1 415 555 2671, +81 90-1234-5678, +44 7700 900077) tự kiểm theo đúng nước đó.
     * - Chặn chữ cái (vanity number) và giới hạn tối đa 20 ký tự khớp VARCHAR(20).
     */
    public static boolean laSoDienThoaiHopLe(String giaTri) {
        if (giaTri == null || giaTri.length() > 20) return false;
        for (int i = 0; i < giaTri.length(); i++) {
            if (Character.isLetter(giaTri.charAt(i))) return false;
        }
        try {
            Phonenumber.PhoneNumber so = PHONE_UTIL.parse(giaTri, MA_VUNG_MAC_DINH);
            return PHONE_UTIL.isValidNumber(so);
        } catch (NumberParseException e) {
            return false;
        }
    }

    /** Chuẩn kiểm tra số điện thoại dùng chung cho mọi Service (khớp từng quốc gia & VARCHAR(20)). */
    public KiemTra soDienThoai(String truong, String giaTri) {
        if (giaTri != null && !laSoDienThoaiHopLe(giaTri)) {
            loi.putIfAbsent(truong, "Số điện thoại không hợp lệ");
        }
        return this;
    }

    /** Kiểm tra giá trị số thập phân khớp cột DECIMAL(p, s) trong CSDL. */
    public KiemTra decimal(String truong, BigDecimal giaTri, BigDecimal toiDa, int soLeToiDa, String tenHienThi) {
        if (giaTri == null) return this;
        if (giaTri.compareTo(toiDa) > 0) {
            loi.putIfAbsent(truong, tenHienThi + " không được vượt quá " + toiDa.toPlainString());
        } else if (giaTri.stripTrailingZeros().scale() > soLeToiDa) {
            loi.putIfAbsent(truong, tenHienThi + " tối đa " + soLeToiDa + " chữ số thập phân");
        }
        return this;
    }

    public KiemTra neu(boolean viPham, String truong, String thongBao) {
        if (viPham) loi.putIfAbsent(truong, thongBao);
        return this;
    }

    public boolean coLoi(String truong) {
        return loi.containsKey(truong);
    }

    public void nemNeuCoLoi() {
        if (!loi.isEmpty()) throw new NghiepVuException(loi);
    }

    /** Bỏ khoảng trắng hai đầu; chuỗi rỗng coi như không nhập. */
    public static String chuanHoa(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /**
     * Mẫu LIKE "chứa chuỗi" (chữ thường), thoát ký tự đặc biệt bằng '!'; null nếu không nhập.
     * Không dùng '\\' vì MySQL coi '\\' là ký tự thoát của chuỗi. Câu truy vấn phải có "escape '!'".
     */
    public static String mauChua(String s) {
        String q = chuanHoa(s);
        if (q == null) return null;
        return "%" + thoatLike(q.toLowerCase(java.util.Locale.ROOT)) + "%";
    }

    public static String thoatLike(String q) {
        return q.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
