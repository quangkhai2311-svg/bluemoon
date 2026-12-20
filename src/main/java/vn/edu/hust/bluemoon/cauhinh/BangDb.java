package vn.edu.hust.bluemoon.cauhinh;

/** Danh mục bảng CSDL chuẩn hóa để mọi lệnh qua DbGateway đều khai báo tường minh bảng tác động. */
public enum BangDb {
    CAN_HO("can_ho"),
    HO("ho"),
    NHAN_KHAU("nhan_khau"),
    BIEN_DONG("bien_dong"),
    TAM_TRU_TAM_VANG("tam_tru_tam_vang"),
    KHOAN_THU("khoan_thu"),
    DOT_DONG_GOP("dot_dong_gop"),
    KY_THU("ky_thu"),
    KHOAN_PHAI_THU("khoan_phai_thu"),
    LAN_NOP("lan_nop"),
    DONG_GOP("dong_gop"),
    TAI_KHOAN("tai_khoan"),
    VAI_TRO("vai_tro");

    private final String ma;

    BangDb(String ma) {
        this.ma = ma;
    }

    public String ma() {
        return ma;
    }
}
