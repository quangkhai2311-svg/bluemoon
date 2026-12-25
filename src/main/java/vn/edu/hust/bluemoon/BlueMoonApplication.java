package vn.edu.hust.bluemoon;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import vn.edu.hust.bluemoon.cauhinh.ThoiGianConfig;

@SpringBootApplication
public class BlueMoonApplication {

    // Giờ ghi vào CSDL đi qua múi giờ của JVM. Máy chủ đặt UTC mà không ép về giờ nghiệp vụ thì trên MySQL giờ phiếu lệch 7 tiếng.
    static {
        TimeZone.setDefault(TimeZone.getTimeZone(ThoiGianConfig.MUI_GIO));
    }

    public static void main(String[] args) {
        SpringApplication.run(BlueMoonApplication.class, args);
    }
}
