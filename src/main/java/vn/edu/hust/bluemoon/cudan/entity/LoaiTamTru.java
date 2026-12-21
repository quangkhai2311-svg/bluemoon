package vn.edu.hust.bluemoon.cudan.entity;


public enum LoaiTamTru {
    TAM_TRU("Tạm trú"), TAM_VANG("Tạm vắng");

    private final String ten;

    LoaiTamTru(String ten) { this.ten = ten; }

    public String getTen() { return ten; }
}
