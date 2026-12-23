package vn.edu.hust.bluemoon.chung.rangbuoc;

import jakarta.validation.groups.Default;

/** Nhóm ràng buộc chỉ áp dụng khi tạo mới; kế thừa Default nên chạy cả ràng buộc chung. Chọn bằng {@code @Validated(TaoMoi.class)} trên hàm service. */
public interface TaoMoi extends Default {
}
