# Tài liệu thiết kế BlueMoon v1.0

| Tệp | Nội dung |
|---|---|
| [UserStory_ViTriCode.md](UserStory_ViTriCode.md) | Truy vết 18 user story → controller, service, repository, màn hình, test (có số dòng, bấm để mở) |
| [../kiem-thu/Ma_tran_AC_Test.md](../kiem-thu/Ma_tran_AC_Test.md) | Ma trận 60 tiêu chí chấp nhận → test tự động, sinh từ kết quả chạy test |
| [CauTruc_UserStory.md](CauTruc_UserStory.md) | 18 sơ đồ cấu trúc mã theo user story (giao diện → controller → service → repository → bảng), dò từ mã nguồn, để rà soát |
| [CauTruc_Code.md](CauTruc_Code.md) | Sơ đồ cấu trúc toàn bộ mã: mức lớp, luồng một request, từng hàm theo package (đọc/ghi bảng qua DbGateway, cache, RAM, hàm không còn đường gọi), để rà soát |
| [so-do/](so-do/) | DFD mức 0/1/2, WBS (theo sprint và theo sản phẩm), biểu đồ trạng thái, biểu đồ hoạt động (PNG + SVG + nguồn `.dot`) |
| [../bao-cao/hinh/](../bao-cao/hinh/) | Các biểu đồ UML đã dùng trong báo cáo (use case, lớp, trình tự, gói, thành phần, triển khai, ERD…) |

> `CauTruc_UserStory.md` và `CauTruc_Code.md` được dò từ mã ngày 22/12/2026, trước khi DbGateway đổi sang câu hỏi (`db.hoi`, `db.lay`), nên chưa khớp với mã hiện tại. Các sơ đồ còn lại đã cập nhật ngày 25/12/2026.

Sinh lại sau khi sửa mã hoặc sơ đồ (cần Graphviz `dot`, chạy từ gốc repo):

```bash
python3 docs/thiet-ke/tao_truy_vet.py && python3 docs/thiet-ke/ve_so_do.py && python3 docs/thiet-ke/ve_cau_truc_us.py
python3 docs/thiet-ke/ve_cau_truc_code.py
```

## 1. Biểu đồ UML

| Loại | Sơ đồ | Tệp |
|---|---|---|
| Use case | Use case tổng quan | [H4_1](../bao-cao/hinh/H4_1_use_case_tong_quan.png) |
| Use case | Phân rã UC-011 Ghi nhận nộp phí | [H4_2](../bao-cao/hinh/H4_2_phan_ra_uc011.png) |
| Hoạt động | Ghi nhận nộp phí (UC-011), phân làn Thủ quỹ / Hệ thống | [HD_ghi_nop_phi](so-do/HD_ghi_nop_phi.png) |
| Hoạt động | Quy trình thu phí một kỳ (nghiệp vụ, phân làn) | [H2_1](../bao-cao/hinh/H2_1_quy_trinh_thu_phi.png) |
| Trình tự | Ghi nộp phí UC-011 | [H5_1](../bao-cao/hinh/H5_1_trinh_tu_uc011.png) |
| Lớp | Lớp phân tích (thực thể) | [H5_2](../bao-cao/hinh/H5_2_lop_phan_tich.png) |
| Lớp | Lớp thiết kế nhóm thu phí | [H6_3](../bao-cao/hinh/H6_3_lop_thiet_ke_thu_phi.png) |
| Trạng thái | KhoanPhaiThu, KyThu, LanNop/DongGop, Ho, NhanKhau, TaiKhoan | [TT_trang_thai](so-do/TT_trang_thai.png) |
| Gói | Các gói Java | [H6_2](../bao-cao/hinh/H6_2_goi.png) |
| Thành phần | Kiến trúc thành phần | [H6_1](../bao-cao/hinh/H6_1_thanh_phan.png) |
| Triển khai | Máy Ban quản trị, trình duyệt, CSDL | [H6_7](../bao-cao/hinh/H6_7_trien_khai.png) |

## 2. Dữ liệu

| Sơ đồ | Tệp |
|---|---|
| DFD mức 0 – biểu đồ ngữ cảnh | [DFD_0_ngu_canh](so-do/DFD_0_ngu_canh.png) |
| DFD mức 1 – 5 tiến trình, 8 kho dữ liệu (15 bảng nghiệp vụ) | [DFD_1_tong_the](so-do/DFD_1_tong_the.png) |
| DFD mức 2 – phân rã 3.0 Ghi nhận thu tiền | [DFD_2_ghi_nhan_thu_tien](so-do/DFD_2_ghi_nhan_thu_tien.png) |
| ERD khái niệm | [H5_3](../bao-cao/hinh/H5_3_erd_khai_niem.png) |
| Lược đồ CSDL (16 bảng, Flyway V1 … V15) | [H6_4](../bao-cao/hinh/H6_4_luoc_do_csdl.png) |

## 3. Quản lý dự án và giao diện

| Sơ đồ | Tệp |
|---|---|
| WBS theo sprint (Sprint 1–3, kết thúc, việc xuyên suốt) | [WBS_theo_sprint](so-do/WBS_theo_sprint.png) |
| WBS theo sản phẩm / giai đoạn (xây dựng chia theo epic) | [WBS_BlueMoon](so-do/WBS_BlueMoon.png) |
| Sơ đồ chuyển màn hình | [H6_5](../bao-cao/hinh/H6_5_chuyen_man_hinh.png) |
| Phác thảo màn hình Ghi nộp tiền | [H6_6](../bao-cao/hinh/H6_6_phac_thao_ghi_nop.png) |

## Xem nhanh

### DFD mức 0
![DFD mức 0](so-do/DFD_0_ngu_canh.png)

### DFD mức 1
![DFD mức 1](so-do/DFD_1_tong_the.png)

### DFD mức 2 – Ghi nhận thu tiền
![DFD mức 2](so-do/DFD_2_ghi_nhan_thu_tien.png)

### WBS theo sprint
![WBS theo sprint](so-do/WBS_theo_sprint.png)

### WBS theo sản phẩm
![WBS theo sản phẩm](so-do/WBS_BlueMoon.png)

### Biểu đồ trạng thái
![Trạng thái](so-do/TT_trang_thai.png)

### Biểu đồ hoạt động – Ghi nhận nộp phí
![Hoạt động](so-do/HD_ghi_nop_phi.png)
