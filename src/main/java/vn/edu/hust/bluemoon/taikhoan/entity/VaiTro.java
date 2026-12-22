package vn.edu.hust.bluemoon.taikhoan.entity;

/**
 * Danh mục mã 5 vai trò mặc định của hệ thống; chuỗi quyền r/w/e thực tế nằm duy nhất tại bảng {@code vai_tro}
 * (khởi tạo trong Flyway {@code V2__rbac_dong.sql}) để đảm bảo Single Source of Truth.
 * QUAN_TRI là quản trị tối cao, luôn giữ toàn quyền {@code "*:rwe"}.
 */
public enum VaiTro {
    QUAN_TRI, CAN_BO_CU_DAN, CAN_BO_THU_PHI, THU_QUY, CHI_XEM
}
