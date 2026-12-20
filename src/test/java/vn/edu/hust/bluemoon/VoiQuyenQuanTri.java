package vn.edu.hust.bluemoon;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import org.springframework.security.test.context.support.WithMockUser;

/** Meta-annotation cấp toàn quyền quản trị (*:rwe) cho các bài kiểm thử gọi thẳng tầng Service. */
@Retention(RetentionPolicy.RUNTIME)
@WithMockUser(username = "admin", authorities = {"perm:*:r", "perm:*:w", "perm:*:e"})
public @interface VoiQuyenQuanTri {
}
