# Cấu trúc mã theo từng user story (bản rà soát)

> Sinh bởi `docs/thiet-ke/ve_cau_truc_us.py`. Mũi tên liền = lời gọi hàm dò từ mã nguồn; nét đứt = service tạo (`new`) hoặc sửa thực thể; chấm = controller trả về trang. Không dùng trong báo cáo.

Màu: <span>cam = giao diện</span> · xanh dương = controller · xanh lá = service · tím = repository · trụ = bảng CSDL · xám = tiện ích · hồng = test. Kiểm tra dữ liệu (`KiemTra`, `NgayThang`) không vẽ.

| User story | Controller | Service | Repository | Bảng | Màn hình | Cảnh báo |
|---|:-:|:-:|:-:|:-:|:-:|---|
| [US-001](#us-001) Quản lý căn hộ | 3 | 5 | 4 | 1 | 2 | – |
| [US-002](#us-002) Thêm hộ | 4 | 8 | 10 | 5 | 2 | – |
| [US-003](#us-003) Tìm, sửa hộ | 3 | 4 | 3 | 1 | 2 | – |
| [US-004](#us-004) Thêm nhân khẩu | 2 | 10 | 8 | 4 | 2 | – |
| [US-005](#us-005) Ghi chuyển đến, chuyển đi | 3 | 13 | 10 | 4 | 1 | – |
| [US-006](#us-006) Ghi tạm trú, tạm vắng | 2 | 7 | 8 | 4 | 1 | – |
| [US-007](#us-007) Tra cứu, xuất danh sách cư dân | 2 | 2 | 2 | 2 | 1 | – |
| [US-008](#us-008) Tạo khoản thu, mở đợt đóng góp | 6 | 6 | 7 | 3 | 3 | – |
| [US-009](#us-009) Tính số phải thu theo kỳ | 5 | 9 | 9 | 5 | 2 | – |
| [US-010](#us-010) Ghi lần nộp | 6 | 13 | 14 | 5 | 5 | – |
| [US-011](#us-011) Chống ghi trùng lần nộp | 3 | 4 | 5 | 2 | 1 | – |
| [US-012](#us-012) Ghi đóng góp tự nguyện | 4 | 7 | 8 | 3 | 2 | – |
| [US-013](#us-013) Xuất xác nhận giao dịch | 4 | 2 | 3 | 3 | 1 | `XacNhanController.hoTenNguoiThu()` gọi thẳng repository `TaiKhoanRepository.findByTenDangNhapIgnoreCase()` (bỏ qua tầng service) |
| [US-014](#us-014) Lọc hộ còn thiếu | 1 | 2 | 4 | 3 | 1 | – |
| [US-015](#us-015) Thống kê thực thu | 2 | 2 | 2 | 2 | 1 | – |
| [US-016](#us-016) Đăng nhập | 2 | 1 | 1 | 1 | 3 | – |
| [US-017](#us-017) Đăng ký tài khoản, phân quyền | 5 | 6 | 5 | 1 | 1 | – |
| [US-018](#us-018) Đổi mật khẩu, thông tin cá nhân | 4 | 4 | 1 | 1 | 1 | – |

Số trong bảng là số phương thức (controller, service, repository) hoặc số bảng/màn hình xuất hiện trong sơ đồ.

<a id="us-001"></a>
## US-001 · Quản lý căn hộ

![US-001](so-do/us/US-001.png)


<a id="us-002"></a>
## US-002 · Thêm hộ

![US-002](so-do/us/US-002.png)


<a id="us-003"></a>
## US-003 · Tìm, sửa hộ

![US-003](so-do/us/US-003.png)


<a id="us-004"></a>
## US-004 · Thêm nhân khẩu

![US-004](so-do/us/US-004.png)


<a id="us-005"></a>
## US-005 · Ghi chuyển đến, chuyển đi

![US-005](so-do/us/US-005.png)


<a id="us-006"></a>
## US-006 · Ghi tạm trú, tạm vắng

![US-006](so-do/us/US-006.png)


<a id="us-007"></a>
## US-007 · Tra cứu, xuất danh sách cư dân

![US-007](so-do/us/US-007.png)


<a id="us-008"></a>
## US-008 · Tạo khoản thu, mở đợt đóng góp

![US-008](so-do/us/US-008.png)


<a id="us-009"></a>
## US-009 · Tính số phải thu theo kỳ

![US-009](so-do/us/US-009.png)


<a id="us-010"></a>
## US-010 · Ghi lần nộp

![US-010](so-do/us/US-010.png)


<a id="us-011"></a>
## US-011 · Chống ghi trùng lần nộp

![US-011](so-do/us/US-011.png)


<a id="us-012"></a>
## US-012 · Ghi đóng góp tự nguyện

![US-012](so-do/us/US-012.png)


<a id="us-013"></a>
## US-013 · Xuất xác nhận giao dịch

![US-013](so-do/us/US-013.png)


<a id="us-014"></a>
## US-014 · Lọc hộ còn thiếu

![US-014](so-do/us/US-014.png)


<a id="us-015"></a>
## US-015 · Thống kê thực thu

![US-015](so-do/us/US-015.png)


<a id="us-016"></a>
## US-016 · Đăng nhập

![US-016](so-do/us/US-016.png)


<a id="us-017"></a>
## US-017 · Đăng ký tài khoản, phân quyền

![US-017](so-do/us/US-017.png)


<a id="us-018"></a>
## US-018 · Đổi mật khẩu, thông tin cá nhân

![US-018](so-do/us/US-018.png)

