# BlueMoon – Phần mềm quản lý và thu phí chung cư

Bài tập lớn môn IT3180 – Nhập môn Công nghệ phần mềm, ĐHBK Hà Nội.

Phiên bản hiện tại: **Sprint 3 (14/12 – 25/12/2026)**:
- Sprint 1: đăng nhập, tài khoản và phân quyền, căn hộ, hộ, nhân khẩu, chuyển đến, chuyển đi.
- Sprint 2: tìm và sửa hộ, tạm trú, tạm vắng; khoản thu bắt buộc và đợt đóng góp tự nguyện; lập kỳ, tính số phải thu; ghi nộp tiền, chống ghi trùng.
- Sprint 3: tra cứu và xuất danh sách cư dân; ghi đóng góp tự nguyện; giấy xác nhận giao dịch; lọc hộ còn thiếu theo kỳ;
  thống kê thực thu theo khoản và khoảng thời gian (xuất Excel); đổi mật khẩu, sửa thông tin cá nhân.

## Test tiêu biểu

Danh sách đầy đủ, kèm bảng lỗi đã sửa và test giữ từng lỗi: [docs/kiem-thu/Test_tieu_bieu.md](docs/kiem-thu/Test_tieu_bieu.md).

| Nhóm | Kết quả | Test |
|---|---|---|
| **Hiệu năng (NFR-002)** | 100/100 lần dưới 2 giây; chậm nhất 53 ms với 500 hộ, 12.000 lần nộp | `HieuNangTest`, `HieuNangThucTeTest` |
| Nhiều người dùng cùng lúc | Không ghi trùng, không thu quá số còn thiếu | `SongSongVaLanLuotTest`, `TronThaoTacTest`, `GiaoDichNopTienTest` |
| Thao tác ngẫu nhiên | Khớp từng đồng với cuốn sổ viết riêng | `MoHinhThuPhiTest`, `MoHinhCuDanTest`, `GoiApiNgauNhienTest` |
| Tiêu chí chấp nhận | 60/60 | [Ma_tran_AC_Test.md](docs/kiem-thu/Ma_tran_AC_Test.md) |

```bash
mvn test "-Dtest=HieuNangTest,HieuNangThucTeTest"
```

## Công nghệ

- Máy chủ: Java 21, Spring Boot 4 (REST API, Security với JWT, Data JPA), Flyway; cache Caffeine, thêm Redis khi chạy nhiều máy
- Giao diện: React 19, Vite (thư mục `frontend/`)
- CSDL: H2 lưu ra file khi chạy thử, MySQL khi triển khai
- Kiểm thử: JUnit 5, Spring Security Test (MockMvc), Vitest; GitHub Actions chạy test trên H2, MySQL + Redis, Docker và giao diện

## Chạy thử

Cần JDK 21 trở lên, Maven 3.9 trở lên và Node.js 22. Cửa sổ thứ nhất chạy máy chủ (cổng 8080, chỉ có API):

```bash
mvn spring-boot:run
```

Cửa sổ thứ hai chạy giao diện:

```bash
cd frontend && npm install && npm run dev
```

Mở http://localhost:5173. Muốn một tệp jar có sẵn giao diện thì dùng gói cài đặt ở mục "Cài trên máy Windows của BQT". Lần chạy đầu, hệ thống tự tạo tài khoản quản trị `admin` với mật khẩu ngẫu nhiên, in ra màn hình **một lần**; đăng nhập rồi đổi ngay.
Muốn tự chọn mật khẩu thì đặt biến môi trường `BLUEMOON_ADMIN_PASSWORD` (8–64 ký tự) trước lần chạy đầu. Dữ liệu chạy thử nằm trong thư mục `data/`; xóa thư mục này để làm lại từ đầu.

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

### Triển khai bằng Docker (nginx, 2 máy chủ ứng dụng, MySQL, Redis)

```bash
cp .env.example .env    # rồi điền đủ 4 giá trị, thiếu giá trị nào thì compose dừng và báo
docker compose up -d --build --wait
```

Mở http://localhost. Giao diện được build ngay trong image nginx. Cụm này mới chạy HTTP; đưa ra Internet thì phải có chứng chỉ HTTPS.
Nếu đặt thêm một proxy HTTPS phía trước nginx, phải khai báo proxy đó bằng `set_real_ip_from`, nếu không mọi người dùng sẽ mang chung IP của proxy.

Sao lưu và kiểm tra bản sao lưu:

```bash
scripts/sao-luu.sh                                        # ghi vào sao-luu/, giữ 30 ngày
scripts/khoi-phuc.sh sao-luu/<tệp>.sql.gz bluemoon_thu    # khôi phục sang CSDL mới, không ghi đè CSDL đang chạy
```

Chạy hằng ngày lúc 2 giờ sáng bằng cron: `0 2 * * * /duong-dan/bluemoon/scripts/sao-luu.sh`. Nhớ chép bản sao lưu sang máy khác.

### Kiểm thử

```bash
mvn test
```

```bash
cd frontend && npm test
```

Kết quả của từng tiêu chí chấp nhận: [docs/kiem-thu/Ma_tran_AC_Test.md](docs/kiem-thu/Ma_tran_AC_Test.md).

## Vai trò và quyền

| Vai trò | Xem, tra cứu cư dân | Sửa cư dân | Xuất danh sách cư dân | Xem thu phí, công nợ, thống kê | Lập khoản thu, kỳ thu | Ghi nộp tiền, đóng góp, xuất xác nhận, xuất thống kê | Quản trị tài khoản | Xuất hộ còn thiếu | Mở lại kỳ đã chốt |
|---|---|---|---|---|---|---|---|---|---|
| Quản trị viên | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| Cán bộ cư dân | ✓ | ✓ | ✓ | | | | | | |
| Cán bộ thu phí | ✓ | | | ✓ | ✓ | | | | |
| Thủ quỹ | ✓ | | | ✓ | | ✓ | | | |
| Chỉ xem | ✓ | | | ✓ | | | | | |

Người lập khoản thu, kỳ thu và người ghi nhận tiền là hai vai trò khác nhau để kiểm soát chéo.
Bảng này được `GoiApiNgauNhienTest` đọc và so với API đang chạy. Tệp hộ còn thiếu có số điện thoại nên mặc định chỉ Quản trị viên xuất; giao cho vai trò khác bằng quyền `khoan_phai_thu:e`.
Xuất danh sách cư dân ra file chỉ dành cho người có nhiệm vụ (NFR-003). Mọi vai trò đều tự đổi được mật khẩu, họ tên, số điện thoại ở trang **Cá nhân** (bấm tên mình ở cuối menu).

## User Story và test tương ứng

| User Story | Chức năng | Test |
|---|---|---|
| US-001 | Danh mục căn hộ kèm diện tích | `CuDanTest.US001_CanHo` |
| US-002 | Thêm hộ gắn căn hộ và người đại diện | `CuDanTest.US002_Ho` |
| US-004 | Thêm nhân khẩu vào hộ | `CuDanTest.US004_NhanKhau` |
| US-005 | Ghi chuyển đến, chuyển đi, lịch sử biến động | `CuDanTest.US005_BienDong` |
| US-016 | Đăng nhập | `Sprint1ApiTest` |
| US-017 | Đăng ký tài khoản, phân quyền, khóa tài khoản | `Sprint1ApiTest`, `RbacDongVaRollbackTest` |
| US-003 | Tìm, sửa hộ (AC5: hiệu năng NFR-002) | `CuDanTest.US003_TimSuaHo`, `HieuNangTest` |
| US-006 | Tạm trú, tạm vắng có thời hạn | `CuDanTest.US006_TamTruTamVang` |
| US-008 | Khoản thu bắt buộc / tự nguyện, đợt đóng góp | `ThuPhiTest.US008_KhoanThu` |
| US-009 | Lập kỳ, tính số phải thu | `ThuPhiTest.US009_LapKy`, `ThuPhiTest.US001_AC3_KyDaLapKhongDoi` |
| US-010 | Ghi lần nộp (AC4: lỗi giữa chừng không ghi gì) | `ThuPhiTest.US010_GhiNop`, `GiaoDichNopTienTest` |
| US-011 | Lưu lại cùng lần nộp không ghi thêm | `ThuPhiTest.US011_ChongGhiTrung`, `GiaoDichNopTienTest` |
| US-007 | Tra cứu, xuất danh sách hộ, nhân khẩu, tạm trú, tạm vắng | `TraCuuCuDanTest.US007_TraCuuXuatDanhSach`, `TraCuuCuDanTest.QuyenXuat` |
| US-012 | Ghi đóng góp tự nguyện theo đợt | `DongGopTest.US012_DongGop` |
| US-013 | Xuất xác nhận giao dịch | `HoiQuyThuPhiTest`, `Sprint23ApiTest` |
| US-014 | Lọc hộ còn thiếu theo kỳ (AC4: hiệu năng NFR-002) | `CongNoThongKeTest.US014_LocHoConThieu`, `HieuNangTest` |
| US-015 | Thống kê thực thu theo khoản, khoảng thời gian | `CongNoThongKeTest.US015_ThongKeThucThu` |
| US-018 | Đổi mật khẩu, sửa thông tin cá nhân | `CaNhanTest.US018_DoiMatKhauThongTinCaNhan` |

Mỗi test được đặt tên theo tiêu chí chấp nhận, ví dụ `AC2_tuChoiMaTrung`. Ngoài AC còn có test bổ sung: phân quyền của mọi API theo vai trò (`GoiApiNgauNhienTest`),
hai lần lưu đến cùng lúc, đơn giá gõ sai định dạng, ngày biến động không được trước biến động gần nhất, dữ liệu demo nạp được.

`HieuNangTest` nạp 500 hộ và 12.000 lần nộp rồi đo 100 lần tìm hộ, lọc hộ còn thiếu, thống kê thực thu, xem khoản phải thu của hộ
(ngưỡng NFR-002: ≥ 95/100 lần ≤ 2 giây) và in kết quả ra màn hình.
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

## Quy tắc Sprint 3

- Đóng góp tự nguyện ghi theo hộ và đợt, chỉ nhận trong thời gian đợt (tính cả ngày cuối), số tiền > 0; không tạo khoản phải thu,
  nên hộ không tham gia không bị tính nợ. Form đóng góp cũng mang mã phiên như form nộp tiền.
- Mỗi giao dịch có mã cố định: `NT-000123` (nộp phí), `DG-000045` (đóng góp). Giấy xác nhận chỉ đọc dữ liệu đã ghi,
  xuất lại bao nhiêu lần vẫn cùng mã, cùng số tiền và không tạo giao dịch mới.
- Hộ còn thiếu: các khoản phải thu đã lập của kỳ (tháng/năm) mà số đã thu < số phải thu, lọc được theo khoản thu.
- Thống kê thực thu: cộng các giao dịch có thời điểm từ 00:00 ngày đầu đến hết ngày cuối, tách phí bắt buộc và đóng góp tự nguyện.
- File Excel (.xlsx) được tạo trực tiếp, cột và dòng giống hệt bảng đang hiển thị.
- Mật khẩu dài 8–64 ký tự; đổi mật khẩu phải nhập đúng mật khẩu hiện tại.

## Ghi chú cập nhật thu phí và cư trú

- Flyway V4 thêm các cột cho tên chủ hộ, người thu trên phiếu và ngày dừng tạm trú hoặc tạm vắng.
  Phiếu mới giữ tên lúc thu. Phiếu cũ chưa có tên lưu riêng tiếp tục dùng dữ liệu hiện tại.
  Trường `maPhieu` giữ định dạng cũ để tương thích. Giao diện in `maGiaoDich` theo US-013.
- Đơn giá và mỗi lần nộp tối đa 999.999.999.999 đồng. Phiếu cũ đọc được đến 15 chữ số.
  Gửi lại cùng mã phiên và nội dung sẽ trả giao dịch cũ. Nếu nội dung thay đổi, API trả HTTP 409.
- Chuyển đến và chuyển đi áp dụng ngay, ngày hiệu lực không được sau hôm nay.
  Chuyển đi dừng cả các đợt chưa kết thúc của hộ đó nên vai trò tùy chỉnh cần quyền
  `tam_tru_tam_vang:w` cùng với quyền cập nhật nhân khẩu và biến động.
- Cách viết thêm nghiệp vụ: xem [CLAUDE.md](CLAUDE.md) và [docs/ham](docs/ham/).
- GET `/api/ho` mặc định tìm chuỗi con. Dùng `kieu=DUNG_MA` hoặc `kieu=DAU_MA` để tìm theo mã hộ.
- Lập kỳ dùng JDBC batch tối đa 200 hộ mỗi lô, cùng giao dịch với JPA. Kiểm thử hồi quy trong
  `HoiQuyThuPhiTest` chạy hai API lập kỳ đồng thời và kiểm tra rollback qua nhiều lô.

## Cấu trúc mã nguồn

```
src/main/java/vn/edu/hust/bluemoon/
  api/       REST controller, đổi lỗi thành JSON, kênh cập nhật trực tiếp (SSE)
  cauhinh/   phần lõi: db/ (DbGateway), baomat/ (JWT, quyền), cache/
  chung/     tiện ích, ràng buộc nhập liệu
  cudan/     căn hộ, hộ, nhân khẩu, biến động, tạm trú, tạm vắng, tra cứu và xuất danh sách (E1)
  thuphi/    khoản thu, đợt đóng góp, kỳ thu, số phải thu, lần nộp, đóng góp, xác nhận, công nợ, thống kê (E2, E3, E4)
  taikhoan/  tài khoản, vai trò, quyền, đăng nhập, thông tin cá nhân, nhật ký (E5)
  tongquan/  số liệu trang chủ
  khoitao/   dữ liệu demo
src/main/resources/db/migration/   lược đồ CSDL (Flyway)
src/test/java/...                  test theo AC
frontend/                          giao diện React và test Vitest
```

## Quy ước làm việc

- Mỗi task làm trên một nhánh riêng `sprintN/<mã-task>-<mô-tả-ngắn>`, mở Pull Request vào `main`; cần ít nhất một người review, CI phải xanh mới gộp.
- Commit message ghi mã User Story, ví dụ `US-004: kiểm tra ngày sinh không tồn tại`.
- Definition of Done: code đã review, test của các AC chạy qua, giao diện kiểm tra trên trình duyệt, cập nhật trạng thái task trong Sprint Backlog.
