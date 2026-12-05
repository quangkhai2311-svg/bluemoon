package vn.edu.hust.bluemoon.taikhoan;

import static vn.edu.hust.bluemoon.taikhoan.Quyen.*;

import java.util.EnumSet;
import java.util.Set;

/**
 * Vai trò gán cho tài khoản; mỗi vai trò là một tập quyền.
 * Người lập khoản thu, kỳ thu (cán bộ thu phí) tách khỏi người ghi nhận tiền (thủ quỹ) để kiểm soát chéo.
 */
public enum VaiTro {
    QUAN_TRI("Quản trị viên", EnumSet.allOf(Quyen.class)),
    CAN_BO_CU_DAN("Cán bộ cư dân", EnumSet.of(XEM_CU_DAN, SUA_CU_DAN)),
    CAN_BO_THU_PHI("Cán bộ thu phí", EnumSet.of(XEM_CU_DAN, XEM_THU_PHI, QUAN_LY_KHOAN_THU)),
    THU_QUY("Thủ quỹ", EnumSet.of(XEM_CU_DAN, XEM_THU_PHI, GHI_NOP_TIEN)),
    CHI_XEM("Chỉ xem", EnumSet.of(XEM_CU_DAN, XEM_THU_PHI));

    private final String ten;
    private final Set<Quyen> quyen;

    VaiTro(String ten, Set<Quyen> quyen) {
        this.ten = ten;
        this.quyen = quyen;
    }

    public String getTen() { return ten; }
    public Set<Quyen> getQuyen() { return quyen; }
}
