package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.lang.reflect.Constructor;
import org.springframework.beans.BeanUtils;

/**
 * Phần chạy của {@link KhongTrung} và {@link PhaiCo}: tạo câu hỏi từ giá trị của trường rồi hỏi DbGateway, với quyền đọc
 * của người đang đăng nhập. Câu trả lời chỉ để báo lỗi sớm và đúng trường; UNIQUE và khóa ngoại vẫn là chốt chặn cuối.
 */
abstract class HoiDeKiemTra {

    private final DbGateway db;
    private Constructor<? extends CauHoi<Boolean>> hamTaoCauHoi;

    HoiDeKiemTra(DbGateway db) {
        this.db = db;
    }

    @SuppressWarnings("unchecked")
    void chonCauHoi(Class<? extends CauHoi<Boolean>> cauHoi) {
        hamTaoCauHoi = (Constructor<? extends CauHoi<Boolean>>) cauHoi.getDeclaredConstructors()[0];
    }

    boolean traLoi(Object giaTri) {
        return db.hoi(BeanUtils.instantiateClass(hamTaoCauHoi, giaTri));
    }

    static boolean laTrong(Object giaTri) {
        return giaTri == null || (giaTri instanceof CharSequence s && s.toString().isBlank());
    }

    static final class KhongTrungValidator extends HoiDeKiemTra implements ConstraintValidator<KhongTrung, Object> {
        KhongTrungValidator(DbGateway db) {
            super(db);
        }

        @Override
        public void initialize(KhongTrung a) {
            chonCauHoi(a.value());
        }

        @Override
        public boolean isValid(Object giaTri, ConstraintValidatorContext c) {
            return laTrong(giaTri) || !traLoi(giaTri);
        }
    }

    static final class PhaiCoValidator extends HoiDeKiemTra implements ConstraintValidator<PhaiCo, Object> {
        PhaiCoValidator(DbGateway db) {
            super(db);
        }

        @Override
        public void initialize(PhaiCo a) {
            chonCauHoi(a.value());
        }

        @Override
        public boolean isValid(Object giaTri, ConstraintValidatorContext c) {
            return laTrong(giaTri) || traLoi(giaTri);
        }
    }
}
