package vn.edu.hust.bluemoon.thuphi.entity;

/** Trạng thái phiếu thu / đóng góp: không xóa cứng, chỉ hủy kèm lý do để giữ dấu vết kiểm toán. */
public enum TrangThaiGiaoDich {
    HOP_LE("Hợp lệ"),
    DA_HUY("Đã hủy");

    private final String ten;

    TrangThaiGiaoDich(String ten) {
        this.ten = ten;
    }

    public String getTen() {
        return ten;
    }
}
