package vn.edu.hust.bluemoon.cudan.dto;


import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.cudan.entity.GioiTinh;
import vn.edu.hust.bluemoon.cudan.entity.LoaiCuTru;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;

/**
 * CQRS Read DTO cho tra cứu cư dân (US-007) — đọc thẳng từ 1 câu SQL LEFT JOIN,
 * không nạp JPA Entity NhanKhau / Ho / CanHo / TamTruTamVang vào Hibernate Session.
 */
public record TraCuuNhanKhauDto(
        Long id, String maNhanKhau, String hoTen, LocalDate ngaySinh, String tenGioiTinh,
        String quanHeChuHo, Long hoId, String maHo, String maCanHo,
        String loai, String tenLoai, String thoiHan, String diaDiem, String soCccd) {

    public TraCuuNhanKhauDto(
            Long id, String maNhanKhau, String hoTen, LocalDate ngaySinh, GioiTinh gioiTinh,
            String quanHeChuHo, Long hoId, String maHo, String maCanHo,
            TrangThaiCuTru trangThai, LoaiTamTru loaiTamTru, LocalDate tuNgay, LocalDate denNgay,
            String diaDiem, String soCccd, String noiChuyenDen) {
        this(
                id, maNhanKhau, hoTen, ngaySinh,
                gioiTinh == null ? null : gioiTinh.getTen(),
                quanHeChuHo, hoId, maHo, maCanHo,
                xacDinhLoai(trangThai, loaiTamTru).name(),
                xacDinhLoai(trangThai, loaiTamTru).getTen(),
                (tuNgay == null || denNgay == null) ? null
                        : tuNgay.format(NgayThang.HIEN_THI) + " – " + denNgay.format(NgayThang.HIEN_THI),
                trangThai == TrangThaiCuTru.DA_CHUYEN_DI ? noiChuyenDen : loaiTamTru == null ? null : diaDiem, soCccd
        );
    }

    private static LoaiCuTru xacDinhLoai(TrangThaiCuTru trangThai, LoaiTamTru loaiTamTru) {
        if (trangThai == TrangThaiCuTru.DA_CHUYEN_DI) return LoaiCuTru.DA_CHUYEN_DI;
        if (loaiTamTru == null) return LoaiCuTru.THUONG_TRU;
        return loaiTamTru == LoaiTamTru.TAM_TRU ? LoaiCuTru.TAM_TRU : LoaiCuTru.TAM_VANG;
    }

    public TraCuuNhanKhauDto anCccd() {
        return new TraCuuNhanKhauDto(id, maNhanKhau, hoTen, ngaySinh, tenGioiTinh, quanHeChuHo, hoId, maHo, maCanHo,
                loai, tenLoai, thoiHan, diaDiem, null);
    }

    private static String hien(String s) {
        return s == null || s.isEmpty() ? "—" : s;
    }

    public List<Object> giaTriTrenTrang() {
        String hanVaNoi = java.util.stream.Stream.of(thoiHan, diaDiem)
                .filter(s -> s != null && !s.isEmpty()).collect(java.util.stream.Collectors.joining(" · "));
        return Arrays.asList(maNhanKhau, hoTen, ngaySinh.toString(), hien(tenGioiTinh), hien(soCccd),
                hien(quanHeChuHo), maHo + " (" + maCanHo + ")", tenLoai, hien(hanVaNoi));
    }

    public List<Object> giaTriExcel() {
        return Arrays.asList(maNhanKhau, hoTen, ngaySinh.format(NgayThang.HIEN_THI),
                tenGioiTinh, soCccd, quanHeChuHo, maHo, maCanHo, tenLoai, thoiHan, diaDiem);
    }
}
