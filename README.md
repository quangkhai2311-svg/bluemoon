# BlueMoon – Phần mềm quản lý và thu phí chung cư

Bài tập lớn môn IT3180 – Nhập môn Công nghệ phần mềm, ĐHBK Hà Nội.

Phiên bản hiện tại: **Sprint 2 (30/11 – 11/12/2026)**, bản bàn giao UAT lần 1:
- Sprint 1: đăng nhập, tài khoản và phân quyền, căn hộ, hộ, nhân khẩu, chuyển đến, chuyển đi.
- Sprint 2: tìm và sửa hộ, tạm trú, tạm vắng; khoản thu bắt buộc và đợt đóng góp tự nguyện; lập kỳ, tính số phải thu; ghi nộp tiền, chống ghi trùng.

## Công nghệ

- Java 21, Spring Boot 4 (Web MVC, Security, Data JPA), Thymeleaf
- CSDL: H2 lưu ra file khi chạy thử, MySQL khi triển khai
- Kiểm thử: JUnit 5, Spring Security Test (MockMvc); GitHub Actions chạy `mvn test` mỗi lần push và mỗi Pull Request

## Chạy thử

Cần JDK 21 trở lên và Maven 3.9 trở lên (hoặc mở project bằng IntelliJ IDEA).

```bash
mvn spring-boot:run
```

Mở http://localhost:8080. Lần chạy đầu, hệ thống tự tạo tài khoản quản trị `admin`, mật khẩu `admin12345`.
Đặt biến môi trường `BLUEMOON_ADMIN_PASSWORD` trước lần chạy đầu để dùng mật khẩu khác. Dữ liệu chạy thử nằm trong thư mục `data/`; xóa thư mục này để làm lại từ đầu.

### Chạy bản demo (có dữ liệu giả lập)

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=demo
```

Nạp 12 căn hộ, 6 hộ, 14 nhân khẩu, 3 khoản thu (phí dịch vụ 7.000 đ/m², phí vệ sinh 30.000 đ/hộ, quỹ khuyến học), kỳ thu tháng hiện tại, vài lần nộp tiền,
và các tài khoản `canbo` (cán bộ cư dân), `canbothu` (cán bộ thu phí), `thuquy` (thủ quỹ), `xem` (chỉ xem), mật khẩu `matkhau123`.
Đơn giá là số giả lập, chờ BQT chốt. CSDL demo lưu riêng ở `data/demo`; xóa thư mục này để nạp lại từ đầu.

### Cài trên máy Windows của BQT

Xem [HUONG_DAN_CAI_DAT.md](HUONG_DAN_CAI_DAT.md). Gói cài đặt (jar và các file `.bat`) được tạo bằng `phat-hanh/dong-goi.sh` và đính kèm ở mục Releases của kho.

### Chạy với MySQL

```bash
DB_USER=root DB_PASSWORD=... mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

CSDL `bluemoon` được tạo tự động nếu chưa có (cấu hình trong `application-mysql.properties`).

### Kiểm thử

```bash
mvn test
```

## Vai trò và quyền

| Vai trò | Xem cư dân | Sửa cư dân | Xem thu phí | Lập khoản thu, kỳ thu | Ghi nộp tiền | Quản trị tài khoản |
|---|---|---|---|---|---|---|
| Quản trị viên | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| Cán bộ cư dân | ✓ | ✓ | | | | |
| Cán bộ thu phí | ✓ | | ✓ | ✓ | | |
| Thủ quỹ | ✓ | | ✓ | | ✓ | |
| Chỉ xem | ✓ | | ✓ | | | |

Người lập khoản thu, kỳ thu và người ghi nhận tiền là hai vai trò khác nhau để kiểm soát chéo.

## User Story và test tương ứng

| User Story | Chức năng | Test |
|---|---|---|
| US-001 | Danh mục căn hộ kèm diện tích | `CuDanTest.US001_CanHo` |
| US-002 | Thêm hộ gắn căn hộ và người đại diện | `CuDanTest.US002_Ho` |
| US-004 | Thêm nhân khẩu vào hộ | `CuDanTest.US004_NhanKhau` |
| US-005 | Ghi chuyển đến, chuyển đi, lịch sử biến động | `CuDanTest.US005_BienDong` |
| US-016 | Đăng nhập | `BaoMatTest.US016_DangNhap` |
| US-017 | Đăng ký tài khoản, phân quyền, khóa tài khoản | `BaoMatTest.US017_TaiKhoanPhanQuyen` |
| US-003 | Tìm, sửa hộ (AC5: hiệu năng NFR-002) | `CuDanTest.US003_TimSuaHo`, `HieuNangTest` |
| US-006 | Tạm trú, tạm vắng có thời hạn | `CuDanTest.US006_TamTruTamVang` |
| US-008 | Khoản thu bắt buộc / tự nguyện, đợt đóng góp | `ThuPhiTest.US008_KhoanThu` |
| US-009 | Lập kỳ, tính số phải thu | `ThuPhiTest.US009_LapKy`, `ThuPhiTest.US001_AC3_KyDaLapKhongDoi` |
| US-010 | Ghi lần nộp (AC4: lỗi giữa chừng không ghi gì) | `ThuPhiTest.US010_GhiNop`, `GiaoDichNopTienTest` |
| US-011 | Lưu lại cùng lần nộp không ghi thêm | `ThuPhiTest.US011_ChongGhiTrung`, `GiaoDichNopTienTest`, `ThuPhiWebTest` |

Mỗi test được đặt tên theo tiêu chí chấp nhận, ví dụ `AC2_tuChoiMaTrung`. Ngoài AC còn có test bổ sung: phân quyền thu phí theo vai trò (`ThuPhiWebTest.PhanQuyen`),
hai lần lưu đến cùng lúc, đơn giá gõ sai định dạng, ngày biến động không được trước biến động gần nhất, dữ liệu demo nạp được.

`HieuNangTest` nạp 500 hộ và 12.000 lần nộp rồi đo 100 lần tìm hộ (ngưỡng NFR-002: ≥ 95/100 lần ≤ 2 giây) và in kết quả ra màn hình.
Chạy toàn bộ test trên MySQL thay vì H2:

```bash
mvn test "-Dspring.datasource.url=jdbc:mysql://localhost:3306/bluemoon_test?createDatabaseIfNotExist=true" -Dspring.datasource.username=root -Dspring.datasource.password=...
```

## Cách tính và quy tắc thu (Sprint 2)

- Số phải thu = diện tích căn hộ × đơn giá, làm tròn đến đồng; hoặc đơn giá cố định mỗi hộ. Đơn giá và diện tích được chụp lại lúc lập kỳ:
  sửa diện tích hay đơn giá sau đó chỉ áp dụng cho kỳ lập sau.
- Lập lại một kỳ (hoặc lập trùng tháng) chỉ bổ sung hộ chưa có; hộ thiếu diện tích được đánh dấu "chưa lập được", không ghi 0 đ.
- Mỗi lần mở form ghi nộp mang một mã phiên; lưu lại cùng form không tạo lần nộp mới. Không nhận số tiền vượt số còn thiếu.
- Ghi lần nộp và cộng số đã thu nằm trong một giao dịch CSDL, khóa dòng số phải thu trong lúc ghi.

## Cấu trúc mã nguồn

```
src/main/java/vn/edu/hust/bluemoon/
  cauhinh/   cấu hình bảo mật, đồng hồ hệ thống
  chung/     kiểm tra dữ liệu, lỗi nghiệp vụ, trang chung
  cudan/     căn hộ, hộ, nhân khẩu, biến động, tạm trú, tạm vắng (E1)
  thuphi/    khoản thu, đợt đóng góp, kỳ thu, số phải thu, lần nộp (E2, E3)
  taikhoan/  tài khoản, vai trò, quyền, đăng nhập (E5)
src/main/resources/templates/   giao diện Thymeleaf
src/test/java/...               test theo AC
```

## Quy ước làm việc

- Mỗi task làm trên một nhánh riêng `sprint2/<mã-task>-<mô-tả-ngắn>`, mở Pull Request vào `main`; cần ít nhất một người review, CI phải xanh mới gộp.
- Commit message ghi mã User Story, ví dụ `US-004: kiểm tra ngày sinh không tồn tại`.
- Definition of Done: code đã review, test của các AC chạy qua, giao diện kiểm tra trên trình duyệt, cập nhật trạng thái task trong Sprint Backlog.
