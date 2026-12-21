package vn.edu.hust.bluemoon.api.live;

/** Danh mục hành động chuẩn cho sự kiện cập nhật live (SSE), tránh lặp chuỗi rời rạc ở các Controller. */
public enum HanhDongLive {
    THEM,
    SUA,
    CHUYEN_DEN,
    CHUYEN_DI,
    DANG_KY,
    DOI_VAI_TRO,
    KHOA,
    MO_KHOA,
    LAP_KY,
    LAP_LAI
}
