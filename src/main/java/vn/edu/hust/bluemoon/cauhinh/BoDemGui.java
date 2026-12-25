package vn.edu.hust.bluemoon.cauhinh;

import org.springframework.boot.tomcat.TomcatConnectorCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Giữ bộ đệm gửi của mỗi kết nối ở mức nhỏ. Linux tự nới bộ đệm lên vài MB và chỉ báo "gửi tiếp được" khi đã vơi một phần ba,
 * nên người mạng chậm đang tải tệp lớn bị coi là mất mạng và nhận tệp cụt dù vẫn đang nhận đều.
 */
@Configuration(proxyBeanMethods = false)
class BoDemGui {

    static final int KICH_THUOC = 256 * 1024;

    @Bean
    TomcatConnectorCustomizer gioiHanBoDemGui() {
        return ketNoi -> ketNoi.setProperty("socket.txBufSize", String.valueOf(KICH_THUOC));
    }
}
