package vn.edu.hust.bluemoon.cauhinh;

import jakarta.validation.Configuration;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

/** Bộ kiểm tra dùng chung: ràng buộc được tiêm bean của Spring ({@code @KhongTrung} hỏi CSDL) và "hôm nay" lấy từ {@link Clock}. */
@org.springframework.context.annotation.Configuration
public class NhapLieuConfig {

    @Bean
    @Primary
    static LocalValidatorFactoryBean boKiemTraNhapLieu(Clock clock) {
        return new LocalValidatorFactoryBean() {
            @Override
            protected void postProcessConfiguration(Configuration<?> c) {
                c.clockProvider(() -> clock);
            }
        };
    }
}
