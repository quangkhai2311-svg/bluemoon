package vn.edu.hust.bluemoon.cudan.dto;

import vn.edu.hust.bluemoon.cudan.entity.LoaiCuTru;

/** Tiêu chí tra cứu nhân khẩu (US-007 AC1). Bỏ trống loại cư trú nghĩa là mọi người đang ở. */
public class TraCuuForm {

    private String maHo;
    private String maCanHo;
    private String hoTen;
    private LoaiCuTru loai;

    public String getMaHo() { return maHo; }
    public void setMaHo(String maHo) { this.maHo = maHo; }
    public String getMaCanHo() { return maCanHo; }
    public void setMaCanHo(String maCanHo) { this.maCanHo = maCanHo; }
    public String getHoTen() { return hoTen; }
    public void setHoTen(String hoTen) { this.hoTen = hoTen; }
    public LoaiCuTru getLoai() { return loai; }
    public void setLoai(LoaiCuTru loai) { this.loai = loai; }

    public boolean coTieuChi() {
        return loai != null || !trong(maHo) || !trong(maCanHo) || !trong(hoTen);
    }

    private static boolean trong(String s) { return s == null || s.isBlank(); }
}
