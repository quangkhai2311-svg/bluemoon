package vn.edu.hust.bluemoon.cudan.entity;


/** US-007: loại cư trú của nhân khẩu vào ngày tra cứu, dùng làm tiêu chí lọc. */
public enum LoaiCuTru {
    THUONG_TRU("Thường trú"), TAM_TRU("Tạm trú"), TAM_VANG("Tạm vắng"), DA_CHUYEN_DI("Đã chuyển đi");

    private final String ten;

    LoaiCuTru(String ten) { this.ten = ten; }

    public String getTen() { return ten; }
}
