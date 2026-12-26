package vn.edu.hust.bluemoon.cudan.service;

/** Domain thu phí cài đặt; đặt ở đây để cudan không phải phụ thuộc ngược vào thuphi. */
public interface DieuKienNgungHoatDong {

    /** Số khoản hộ còn chưa nộp đủ. Chỉ trả số lượng, vì cán bộ cư dân không có quyền xem công nợ. */
    long soKhoanConNo(Long hoId);
}
