package vn.edu.hust.bluemoon.taikhoan;

import java.util.List;
import vn.edu.hust.bluemoon.cauhinh.QuyenChuoi;

/**
 * 5 vai trò mặc định của hệ thống; vai trò tùy chỉnh mới lưu động trong bảng vai_tro.
 * QUAN_TRI là quản trị tối cao, luôn giữ toàn quyền "*:rwe".
 */
public enum VaiTro {
    QUAN_TRI("Quản trị viên", "*:rwe"),
    CAN_BO_CU_DAN("Cán bộ cư dân", "can_ho:rw,ho:rw,nhan_khau:rwe,bien_dong:rw,tam_tru_tam_vang:rw"),
    CAN_BO_THU_PHI("Cán bộ thu phí", "can_ho:r,ho:r,nhan_khau:r,bien_dong:r,tam_tru_tam_vang:r,khoan_thu:rw,dot_dong_gop:rw,ky_thu:rwe,khoan_phai_thu:rw,lan_nop:r,dong_gop:r"),
    THU_QUY("Thủ quỹ", "can_ho:r,ho:r,nhan_khau:r,bien_dong:r,tam_tru_tam_vang:r,khoan_thu:r,dot_dong_gop:r,ky_thu:r,khoan_phai_thu:rw,lan_nop:rwe,dong_gop:rwe"),
    CHI_XEM("Chỉ xem", "can_ho:r,ho:r,nhan_khau:r,bien_dong:r,tam_tru_tam_vang:r,khoan_thu:r,dot_dong_gop:r,ky_thu:r,khoan_phai_thu:r,lan_nop:r,dong_gop:r");

    private final String ten;
    private final String quyenChuoi;

    VaiTro(String ten, String quyenChuoi) {
        this.ten = ten;
        this.quyenChuoi = quyenChuoi;
    }

    public String getTen() { return ten; }
    public String getQuyenChuoi() { return quyenChuoi; }
    public List<String> getQuyen() { return QuyenChuoi.moRongAuthorities(quyenChuoi); }
}
