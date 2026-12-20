# Tổng kết toàn bộ sửa đổi dự án BlueMoon

Tài liệu này tổng hợp ngắn gọn mọi thay đổi kiến trúc, bảo mật, hiệu năng, CSDL và giao diện đã thực hiện trên dự án `/Users/tqkhai/Desktop/bluemoon`.

---

## 1. Chuyển đổi hoàn toàn sang REST API + React Frontend (Bỏ sạch Thymeleaf)

- **Gỡ bỏ hoàn toàn Thymeleaf & MVC server-side cũ:**
  - Xóa `spring-boot-starter-thymeleaf` khỏi `pom.xml`, xóa `spring.thymeleaf.cache` khỏi `application*.properties`.
  - Xóa toàn bộ `src/main/resources/templates/` (28 file HTML), `src/main/resources/static/`, 13 `@Controller` MVC cũ, `NguoiDungAdvice` và 3 bộ test MVC thuần (`BaoMatTest`, `ThuPhiWebTest`, `XacNhanWebTest`).
  - Rút gọn `SecurityConfig.java` còn **1 `SecurityFilterChain` duy nhất** (JWT Stateless, JSON 401/403, không còn `formLogin`/session cookie).
- **100% 18/18 User Story (Sprint 1, 2, 3) đã có REST API (`vn.edu.hust.bluemoon.api.*`):**
  - `AuthApiController` (`/api/auth/login`, `/api/auth/me`) — US-016
  - `CanHoApiController` (`/api/can-ho/**`) — US-001
  - `HoApiController` (`/api/ho/**`) — US-002, US-003, US-004, US-005
  - `CuDanMoRongApiController` (`/api/ho/{id}/tam-tru`, `/api/nhan-khau`, `/api/nhan-khau/xuat`) — US-006, US-007
  - `KhoanThuApiController` (`/api/khoan-thu/**`, `/api/ky-thu/**`) — US-008, US-009
  - `NopTienDongGopApiController` (`/api/nop-tien/**`, `/api/dong-gop/**`, `/api/xac-nhan/**`) — US-010, US-011, US-012, US-013
  - `CongNoThongKeApiController` (`/api/cong-no`, `/api/thong-ke`, `/api/thong-ke/xuat`) — US-014, US-015
  - `TaiKhoanApiController` & `VaiTroApiController` (`/api/tai-khoan/**`, `/api/vai-tro/**`) — US-017 & RBAC động
  - `CaNhanApiController` (`/api/ca-nhan/**`) — US-018
  - `LiveController` & `LiveService` (`/api/live` qua SSE, tự chuyển Local ↔ Redis Pub/Sub qua `LiveEventBus` / `RedisLiveEventBus`)
  - `HeThongApiController` (`/api/health`) & `ApiExceptionHandler` (chuẩn hóa lỗi `400/401/403/404/409`)
- **React + Vite Frontend (`frontend/`):**
  - Đủ 12 trang cho toàn bộ Sprint 1–3: `LoginPage`, `DashboardPage`, `CanHoPage`, `HoListPage`, `HoDetailPage` (kèm Tạm trú/tạm vắng), `TraCuuPage` (kèm phân trang & xuất Excel), `KhoanThuPage`, `NopTienPage` (kèm `maPhien` UUID & phiếu xác nhận), `CongNoPage`, `ThongKePage` (kèm xuất Excel), `TaiKhoanPage` (nạp vai trò động + tạo/sửa chuỗi quyền `r/w/e`), `CaNhanPage`.
  - Hỗ trợ cập nhật Live tự động qua SSE (`connectLive`), tải file `.xlsx` kèm Bearer JWT (`apiDownload`).

---

## 2. Bảo mật JWT & RBAC động (`<bang>:<r|w|e>`)

- **JWT thuần Java 21 HS256 (`JwtService.java`, `JwtAuthFilter.java`):**
  - Xóa bỏ secret mặc định hardcoded: chế độ 1 server sinh khóa ngẫu nhiên 256-bit (`SecureRandom`); chế độ nhiều server (`BLUEMOON_REDIS_ENABLED=true`) **fail-closed**, bắt buộc cấu hình `BLUEMOON_JWT_SECRET >= 32` byte.
  - Mặc định hết hạn sau 60 phút; mỗi request kiểm tra `hoatDong` & `phienBan` (khóa tài khoản hoặc đổi quyền thu hồi JWT ngay lập tức).
  - Vá lỗi rò rỉ `ThreadLocal` trên Tomcat thread pool bằng `try / finally { BoKiemTraQuyen.donDepLuong(); }`.
- **RBAC động hoàn toàn (xóa sạch hệ thống quyền cứng cũ):**
  - Xóa `Quyen.java` và toàn bộ 7 quyền cũ (`XEM_CU_DAN`, `SUA_CU_DAN`, ...).
  - Lưu vai trò trong bảng `vai_tro` (`VaiTroEntity`, `VaiTroRepository`, `VaiTroService`) theo chuỗi chuẩn `<bang>:<r|w|e>` (ví dụ `can_ho:rw,ho:r`, mở rộng thành `perm:<bang>:<r|w|e>`).
  - **Khóa cứng quản trị tối cao:** Vai trò `QUAN_TRI` và tài khoản `admin` gốc **luôn giữ `*:rwe`** — bị chặn nếu cố sửa quyền `QUAN_TRI`, đổi vai trò hoặc khóa `admin`.
- **Kiểm tra quyền 1 lần & kiểm tra hết hạn giữa chừng (`BoKiemTraQuyen.java`):**
  - Cache bitmask quyền đã duyệt trong `ThreadLocal` để không tính lại giữa `@PreAuthorize` và `DbGateway`.
  - Luôn kiểm tra `Instant.now(clock) >= hetHanGiay` lúc thực thi để chặn & tự rollback nếu JWT hết hạn giữa chừng.

---

## 3. Cổng truy cập CSDL thống nhất (`DbGateway`) & Hàng rào chống đi lách

- **1 format duy nhất cho mọi lệnh DB (`BangDb`, `HanhDongDb`, `DbGateway`):**
  - `db.doc(BangDb, lambda)`, `db.ghi(BangDb, lambda)`, `db.thucThi(BangDb, HanhDongDb, lambda)`.
  - **Không có cửa sau bỏ qua quyền:** Đã xóa `ghiNoiBo`, thay bằng `docCaNhan(tenDangNhap, ...)` và `ghiCaNhan(tenDangNhap, ...)` tự xác minh `auth.getName().equalsIgnoreCase(tenDangNhap)` ngay tại cổng (chống IDOR).
- **Hàng rào chống đi lách & sai mức đọc/ghi (`BaoVeTruyCapDbAspect.java`):**
  - Tự động phân loại đọc/ghi fail-closed có cache $O(1)$ theo metadata JPA (`@Modifying`, `@Lock(PESSIMISTIC_WRITE)`, `@Query` chỉ `select`, whitelist tiền tố đọc chuẩn).
  - Chặn cả 3 lỗi và ném `AccessDeniedException` để `@Transactional` tự động **ROLLBACK**:
    1. Gọi thẳng `*Repository` ngoài `DbGateway`.
    2. Gọi chéo bảng (khai báo `BangDb.CAN_HO` nhưng gọi `hoRepo`).
    3. Đặt nhầm lệnh GHI (`save`/`delete`/`khoa`/`@Modifying`) bên trong `db.doc(...)` khi chỉ có quyền đọc.

---

## 4. Xử lý xung đột đồng thời & Timeout khóa DB

- **Khóa bi quan (`@Lock(LockModeType.PESSIMISTIC_WRITE)`):** Bổ sung `khoaDeGhi` / `khoaTheoMa` / `khoaTheoTenDangNhap` trên `CanHoRepository`, `HoRepository`, `NhanKhauRepository`, `KhoanThuRepository`, `DotDongGopRepository`, `KyThuRepository`, `KhoanPhaiThuRepository`, `TaiKhoanRepository`, `VaiTroRepository`.
- **Khóa lạc quan (`@Version phienBan`):** Thêm cột `phien_ban` (`default 0`) cho `CanHo`, `Ho`, `TaiKhoan` để chống ghi đè mất dữ liệu giữa 2 tab/người dùng.
- **Chống treo khóa khi thread/server chết (`application.properties`, `application-mysql.properties`, `ApiExceptionHandler`):**
  - `jakarta.persistence.lock.timeout=3000`, `spring.transaction.default-timeout=15`, `hikari.connection-timeout=5000`.
  - MySQL: `innodb_lock_wait_timeout=5`, `socketTimeout=15000`, `connectTimeout=5000`.
  - Bắt `PessimisticLockingFailureException` / `CannotAcquireLockException` / `OptimisticLockingFailureException` / `QueryTimeoutException` → trả HTTP **`409 Conflict`**.

---

## 5. Tối ưu CSDL, RAM & CQRS Read (Không load Entity thừa)

- **Bỏ toàn bộ `findAll()`** trong code chính; thay bằng `COUNT(*)`, `WHERE`, phân trang (`size <= 200`), và `existsBy...`.
- **Chuyển toàn bộ 11 quan hệ `@ManyToOne` sang `FetchType.LAZY`**, bật `spring.jpa.open-in-view=false`, dùng `@EntityGraph`/`JOIN FETCH`, vá lỗi `N+1` ở `TamTruService.trangThaiHomNay()`.
- **Phân lô RAM $O(200)$ ở `KyThuService.tinh()`:** Bỏ nạp toàn bộ `daCo` trước vòng lặp; truy vấn `findByKyThuIdAndHoIdIn` cho đúng 200 hộ mỗi lô, sau đó gọi `flush()` + `entityManager.clear()` để giải phóng Hibernate L1 cache.
- **Chuyển toàn bộ các API ĐỌC nặng sang CQRS DTO Projection (`SELECT new ...`, 0 JPA Entity):**
  - `CanHoDto`, `HoDto`, `TaiKhoanDto` (không nạp `mat_khau`), `TraCuuNhanKhauDto` (1 câu SQL `LEFT JOIN` + phân trang `size <= 200`), `PhaiThuDto`, `LanNopDto`, `DongGopDto`, `DongThongKe`.
- **Tối ưu ghi & luồng:** Bật Hibernate JDBC batching (`batch_size=50`, `order_inserts/updates=true`), thêm 15 composite index + `UNIQUE(can_ho_id)` trên bảng `ho`, bật Java 21 Virtual Threads (`spring.threads.virtual.enabled=true`).

---

## 6. Cache tự động bằng AOP sau COMMIT (Caffeine ↔ Redis)

- **Tự chuyển đổi 1 server ↔ nhiều server:**
  - Mặc định (`BLUEMOON_REDIS_ENABLED=false`): `CacheConfig` dùng **Caffeine (W-TinyLFU)**.
  - Cụm nhiều server (`BLUEMOON_REDIS_ENABLED=true`): `RedisCacheConfig` tự thay bằng **RedisCacheManager** và `RedisLiveEventBus` (Redis Pub/Sub).
- **Xóa cache tự động 100% bằng AOP (`TuDongXoaCacheAspect.java`):**
  - Gỡ toàn bộ lời gọi xóa cache thủ công khỏi `TaiKhoanService`, `VaiTroService`, `CaNhanService`, `LiveService` — tầng Service chỉ còn 100% logic nghiệp vụ.
  - **Chỉ xóa sau `afterCommit`** (không xóa trước commit, không xóa nếu rollback; gom trùng trong cùng 1 transaction).
  - **Xóa chính xác theo mục bị đổi (*what-changed / key-level*):** sửa/khóa 1 `TaiKhoan` chỉ `evict(tenDangNhap)` $O(1)$ (giữ nguyên cache của user khác); `UPDATE` thuộc tính thường của `CanHo`/`Ho`/`TaiKhoan` giữ nguyên cache `TONG_QUAN`.

---

## 7. Migration Flyway & Triển khai đa máy chủ

- **Flyway (`ddl-auto=validate`):**
  - `V1__khoi_tao_csdl.sql`: toàn bộ schema + 15 composite index.
  - `V2__rbac_dong.sql`: bảng `vai_tro` + seed 5 vai trò mặc định (`QUAN_TRI` = `*:rwe`).
  - `V3__them_phien_ban.sql`: bổ sung cột `phien_ban` an toàn cho cả DB cũ lẫn mới.
- **Hạ tầng cụm (`Dockerfile`, `nginx/nginx.conf`, `docker-compose.yml`):**
  - Nginx Load Balancer (`least_conn`), Rate Limit `30 req/s`, hỗ trợ SSE (`proxy_buffering off`), chạy đa instance Backend + Redis + MySQL.

---

## 8. Bộ kiểm thử & Kết quả kiểm chứng mới nhất

- **Tổng cộng 106/106 test PASS (`mvn -o test`, 0 failures, 0 errors):**
  - Kiểm thử nghiệp vụ & đồng thời: `CuDanTest`, `ThuPhiTest`, `DongGopTest`, `TraCuuCuDanTest`, `CaNhanTest` (có test chống IDOR), `CongNoThongKeTest`, `GiaoDichNopTienTest`, `XungDotDongThoiTest`, `DuLieuMauTest`.
  - Kiểm thử REST API & RBAC & Cache: `Sprint1ApiTest`, `Sprint23ApiTest` (chạy trọn luồng US-006 → US-018 kể cả đọc kiểm chứng 2 file `.xlsx`), `RbacDongVaRollbackTest` (gồm test khóa cứng `QUAN_TRI`, chống bypass, chống `save()` trong `db.doc()`, hết hạn JWT giữa chừng tự rollback), `CacheCaffeineTest` (chứng minh `afterCommit` + key-level eviction).
  - Kiểm thử hiệu năng: `HieuNangTest` (500 hộ, 12.000 giao dịch: tìm hộ p95 ~1–4 ms, thống kê cả năm ~10 ms) và `HieuNangThucTeTest` (20 VU HTTP Tomcat thật: ~1.997 RPS LAN / ~471 RPS mô phỏng Internet+SSD).
- **Frontend React (`npm run build`):** Build production thành công (`54` modules, ~330–420 ms).

---

## 9. Những gì chưa kiểm thử thủ công trên trình duyệt
- Toàn bộ 12 trang React đã build sạch và ghép đúng endpoint/DTO/quyền `perm:<bang>:<r|w|e>`, nhưng **chưa chạy bấm thử E2E trên trình duyệt thật** (kiểm tra bố cục responsive, thông báo lỗi 409 khi xung đột `phienBan`, luồng in phiếu `window.print()` và SSE live giữa 2 tab mở song song).

---

## 10. Bảng ánh xạ đầy đủ 18 User Story — 60/60 AC → Mã nguồn (bấm để mở trong VS Code)

> Mẹo trong VS Code: giữ `Cmd` (macOS) hoặc `Ctrl` (Windows/Linux) rồi bấm vào tên tệp để mở thẳng đúng dòng code.

| US | AC | Mô tả tiêu chí chấp nhận (AC) | Backend (API / Service / Repo) | React UI | Test kiểm chứng |
|---|:-:|---|---|---|---|
| **US-001** | `AC1` | Lưu căn hộ mới với diện tích dương | [CanHoApiController.java:54](src/main/java/vn/edu/hust/bluemoon/api/CanHoApiController.java#L54), [CanHoService.java:41](src/main/java/vn/edu/hust/bluemoon/cudan/CanHoService.java#L41) | [CanHoPage.jsx](frontend/src/pages/CanHoPage.jsx) | [CuDanTest.java:71](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L71) |
| **US-001** | `AC2` | Từ chối diện tích ≤ 0 hoặc mã căn hộ trùng | [CanHoService.java:44](src/main/java/vn/edu/hust/bluemoon/cudan/CanHoService.java#L44), [CanHoService.java:45](src/main/java/vn/edu/hust/bluemoon/cudan/CanHoService.java#L45) | [CanHoPage.jsx](frontend/src/pages/CanHoPage.jsx) | [CuDanTest.java:78](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L78) |
| **US-001** | `AC3` | Sửa diện tích (có khóa `phienBan`); kỳ đã lập giữ nguyên diện tích cũ, kỳ sau dùng diện tích mới | [CanHoApiController.java:61](src/main/java/vn/edu/hust/bluemoon/api/CanHoApiController.java#L61), [CanHoService.java:55](src/main/java/vn/edu/hust/bluemoon/cudan/CanHoService.java#L55) | [CanHoPage.jsx](frontend/src/pages/CanHoPage.jsx) | [CuDanTest.java:93](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L93), [ThuPhiTest.java:267](src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L267) |
| **US-002** | `AC1` | Tạo hộ gắn với căn hộ (mỗi căn hộ tối đa 1 hộ) | [HoApiController.java:59](src/main/java/vn/edu/hust/bluemoon/api/HoApiController.java#L59), [HoService.java:54](src/main/java/vn/edu/hust/bluemoon/cudan/HoService.java#L54) | [HoListPage.jsx](frontend/src/pages/HoListPage.jsx) | [CuDanTest.java:107](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L107) |
| **US-002** | `AC2` | Từ chối mã hộ trùng hoặc căn hộ đã có hộ | [HoService.java:61](src/main/java/vn/edu/hust/bluemoon/cudan/HoService.java#L61), [HoRepository.java:17](src/main/java/vn/edu/hust/bluemoon/cudan/HoRepository.java#L17) | [HoListPage.jsx](frontend/src/pages/HoListPage.jsx) | [CuDanTest.java:115](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L115) |
| **US-002** | `AC3` | Báo lỗi chỉ rõ từng trường bắt buộc bị thiếu | [HoService.java:57](src/main/java/vn/edu/hust/bluemoon/cudan/HoService.java#L57), [ApiExceptionHandler.java:28](src/main/java/vn/edu/hust/bluemoon/api/ApiExceptionHandler.java#L28) | [HoListPage.jsx](frontend/src/pages/HoListPage.jsx) | [CuDanTest.java:124](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L124) |
| **US-003** | `AC1` | Tìm hộ theo mã hộ, mã căn hộ hoặc tên người đại diện (CQRS `HoDto`) | [HoApiController.java:40](src/main/java/vn/edu/hust/bluemoon/api/HoApiController.java#L40), [HoRepository.java:41](src/main/java/vn/edu/hust/bluemoon/cudan/HoRepository.java#L41) | [HoListPage.jsx](frontend/src/pages/HoListPage.jsx) | [CuDanTest.java:256](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L256) |
| **US-003** | `AC2` | Không khớp tiêu chí nào thì trả danh sách rỗng | [HoService.java:41](src/main/java/vn/edu/hust/bluemoon/cudan/HoService.java#L41) | [HoListPage.jsx](frontend/src/pages/HoListPage.jsx) | [CuDanTest.java:265](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L265) |
| **US-003** | `AC3` | Sửa người đại diện, số điện thoại của hộ (chống ghi đè `phienBan`) | [HoApiController.java:66](src/main/java/vn/edu/hust/bluemoon/api/HoApiController.java#L66), [HoService.java:77](src/main/java/vn/edu/hust/bluemoon/cudan/HoService.java#L77) | [HoListPage.jsx](frontend/src/pages/HoListPage.jsx) | [CuDanTest.java:274](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L274) |
| **US-003** | `AC4` | Xóa trống trường bắt buộc hoặc SĐT sai thì từ chối, giữ dữ liệu cũ | [HoService.java:88](src/main/java/vn/edu/hust/bluemoon/cudan/HoService.java#L88) | [HoListPage.jsx](frontend/src/pages/HoListPage.jsx) | [CuDanTest.java:287](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L287) |
| **US-003** | `AC5` | NFR-002: ≥ 95/100 lần tìm hộ phản hồi ≤ 2 giây với 500 hộ, 12.000 giao dịch | [HoRepository.java:41](src/main/java/vn/edu/hust/bluemoon/cudan/HoRepository.java#L41) | [HoListPage.jsx](frontend/src/pages/HoListPage.jsx) | [HieuNangTest.java:89](src/test/java/vn/edu/hust/bluemoon/HieuNangTest.java#L89) |
| **US-004** | `AC1` | Thêm nhân khẩu vào hộ và ghi biến động `THEM_MOI` | [HoApiController.java:74](src/main/java/vn/edu/hust/bluemoon/api/HoApiController.java#L74), [NhanKhauService.java:48](src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauService.java#L48) | [HoDetailPage.jsx](frontend/src/pages/HoDetailPage.jsx) | [CuDanTest.java:144](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L144) |
| **US-004** | `AC2` | Từ chối thiếu họ tên, ngày sinh không tồn tại hoặc ở tương lai | [NhanKhauService.java:51](src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauService.java#L51) | [HoDetailPage.jsx](frontend/src/pages/HoDetailPage.jsx) | [CuDanTest.java:158](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L158) |
| **US-004** | `AC3` | Từ chối mã nhân khẩu trùng (`existsByMaNhanKhauIgnoreCase`) | [NhanKhauService.java:52](src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauService.java#L52) | [HoDetailPage.jsx](frontend/src/pages/HoDetailPage.jsx) | [CuDanTest.java:175](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L175) |
| **US-005** | `AC1` | Ghi chuyển đi: không còn trong danh sách đang ở nhưng giữ lịch sử biến động (có `@Lock` chống ghi đúp) | [HoApiController.java:89](src/main/java/vn/edu/hust/bluemoon/api/HoApiController.java#L89), [NhanKhauService.java:89](src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauService.java#L89) | [HoDetailPage.jsx](frontend/src/pages/HoDetailPage.jsx) | [CuDanTest.java:187](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L187), [XungDotDongThoiTest.java:72](src/test/java/vn/edu/hust/bluemoon/XungDotDongThoiTest.java#L72) |
| **US-005** | `AC2` | Ghi chuyển đến: thêm mới hoặc nhận người đã chuyển đi từ hộ khác; chặn nếu đang ở hộ khác | [HoApiController.java:82](src/main/java/vn/edu/hust/bluemoon/api/HoApiController.java#L82), [NhanKhauService.java:65](src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauService.java#L65) | [HoDetailPage.jsx](frontend/src/pages/HoDetailPage.jsx) | [CuDanTest.java:197](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L197) |
| **US-005** | `AC3` | Lịch sử biến động lưu đủ loại, ngày hiệu lực, địa điểm, người ghi; chặn ngày trước biến động gần nhất | [NhanKhauService.java:74](src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauService.java#L74), [BienDong.java:13](src/main/java/vn/edu/hust/bluemoon/cudan/BienDong.java#L13) | [HoDetailPage.jsx](frontend/src/pages/HoDetailPage.jsx) | [CuDanTest.java:222](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L222) |
| **US-006** | `AC1` | Ghi tạm trú có thời hạn; trong khoảng thì hiển thị trạng thái Tạm trú kèm hạn | [CuDanMoRongApiController.java:53](src/main/java/vn/edu/hust/bluemoon/api/CuDanMoRongApiController.java#L53), [TamTruService.java:42](src/main/java/vn/edu/hust/bluemoon/cudan/TamTruService.java#L42) | [HoDetailPage.jsx:36](frontend/src/pages/HoDetailPage.jsx#L36) | [CuDanTest.java:322](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L322) |
| **US-006** | `AC2` | Ghi tạm vắng: người tạm vắng vẫn thuộc hộ cũ, tránh N+1 bằng `trangThaiHomNay` | [TamTruService.java:92](src/main/java/vn/edu/hust/bluemoon/cudan/TamTruService.java#L92) | [HoDetailPage.jsx:269](frontend/src/pages/HoDetailPage.jsx#L269) | [CuDanTest.java:332](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L332) |
| **US-006** | `AC3` | Từ chối ngày kết thúc trước ngày bắt đầu hoặc giao nhau với đợt cũ | [TamTruService.java:56](src/main/java/vn/edu/hust/bluemoon/cudan/TamTruService.java#L56), [TamTruTamVangRepository.java:21](src/main/java/vn/edu/hust/bluemoon/cudan/TamTruTamVangRepository.java#L21) | [HoDetailPage.jsx:36](frontend/src/pages/HoDetailPage.jsx#L36) | [CuDanTest.java:340](src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L340) |
| **US-007** | `AC1` | Tra cứu cư dân khớp mọi tiêu chí (mã hộ, căn hộ, họ tên, loại cư trú) bằng 1 SQL DTO + phân trang | [CuDanMoRongApiController.java:60](src/main/java/vn/edu/hust/bluemoon/api/CuDanMoRongApiController.java#L60), [NhanKhauRepository.java:60](src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauRepository.java#L60) | [TraCuuPage.jsx](frontend/src/pages/TraCuuPage.jsx) | [TraCuuCuDanTest.java:69](src/test/java/vn/edu/hust/bluemoon/TraCuuCuDanTest.java#L69) |
| **US-007** | `AC2` | Xuất Excel `.xlsx` đúng dòng/cột đang lọc (đọc lô 200 DTO, cần quyền `nhan_khau:e`) | [CuDanMoRongApiController.java:72](src/main/java/vn/edu/hust/bluemoon/api/CuDanMoRongApiController.java#L72), [XuatExcel.java:24](src/main/java/vn/edu/hust/bluemoon/chung/XuatExcel.java#L24) | [TraCuuPage.jsx:3](frontend/src/pages/TraCuuPage.jsx#L3) | [Sprint23ApiTest.java:101](src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L101) |
| **US-007** | `AC3` | Không ai khớp tiêu chí thì trả danh sách rỗng và báo không tìm thấy | [TraCuuService.java:43](src/main/java/vn/edu/hust/bluemoon/cudan/TraCuuService.java#L43) | [TraCuuPage.jsx:137](frontend/src/pages/TraCuuPage.jsx#L137) | [TraCuuCuDanTest.java:90](src/test/java/vn/edu/hust/bluemoon/TraCuuCuDanTest.java#L90) |
| **US-008** | `AC1` | Tạo khoản thu đúng loại (Bắt buộc theo diện tích/hộ hoặc Tự nguyện) | [KhoanThuApiController.java:44](src/main/java/vn/edu/hust/bluemoon/api/KhoanThuApiController.java#L44), [KhoanThuService.java:58](src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanThuService.java#L58) | [KhoanThuPage.jsx](frontend/src/pages/KhoanThuPage.jsx) | [ThuPhiTest.java:86](src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L86) |
| **US-008** | `AC2` | Từ chối đơn giá âm hoặc bằng 0 (với khoản bắt buộc) | [KhoanThuService.java:78](src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanThuService.java#L78) | [KhoanThuPage.jsx](frontend/src/pages/KhoanThuPage.jsx) | [ThuPhiTest.java:97](src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L97) |
| **US-008** | `AC3` | Từ chối mã khoản thu trùng | [KhoanThuService.java:71](src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanThuService.java#L71) | [KhoanThuPage.jsx](frontend/src/pages/KhoanThuPage.jsx) | [ThuPhiTest.java:106](src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L106) |
| **US-008** | `AC4` | Mở đợt đóng góp cho khoản tự nguyện; từ chối ngày kết thúc trước ngày bắt đầu | [KhoanThuApiController.java:60](src/main/java/vn/edu/hust/bluemoon/api/KhoanThuApiController.java#L60), [KhoanThuService.java:89](src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanThuService.java#L89) | [KhoanThuPage.jsx:96](frontend/src/pages/KhoanThuPage.jsx#L96) | [ThuPhiTest.java:113](src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L113) |
| **US-009** | `AC1` | Lập kỳ thu: số phải thu = diện tích × đơn giá (làm tròn đến đồng) hoặc cố định theo hộ; xử lý lô 200 hộ + `clear()` | [KhoanThuApiController.java:68](src/main/java/vn/edu/hust/bluemoon/api/KhoanThuApiController.java#L68), [KyThuService.java:83](src/main/java/vn/edu/hust/bluemoon/thuphi/KyThuService.java#L83) | [KhoanThuPage.jsx:65](frontend/src/pages/KhoanThuPage.jsx#L65) | [ThuPhiTest.java:169](src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L169) |
| **US-009** | `AC2` | Lập lại kỳ không tạo trùng hộ đã có và không đổi số đã thu (có `@Lock` chống trùng kỳ) | [KhoanThuApiController.java:82](src/main/java/vn/edu/hust/bluemoon/api/KhoanThuApiController.java#L82), [KyThuService.java:111](src/main/java/vn/edu/hust/bluemoon/thuphi/KyThuService.java#L111) | [KhoanThuPage.jsx:84](frontend/src/pages/KhoanThuPage.jsx#L84) | [ThuPhiTest.java:197](src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L197), [XungDotDongThoiTest.java:114](src/test/java/vn/edu/hust/bluemoon/XungDotDongThoiTest.java#L114) |
| **US-009** | `AC3` | Hộ thiếu diện tích thì đánh dấu `CHUA_LAP_DUOC`, không ghi 0 đ | [KyThuService.java:141](src/main/java/vn/edu/hust/bluemoon/thuphi/KyThuService.java#L141), [KhoanPhaiThu.java:84](src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanPhaiThu.java#L84) | [KhoanThuPage.jsx:343](frontend/src/pages/KhoanThuPage.jsx#L343) | [ThuPhiTest.java:228](src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L228) |
| **US-010** | `AC1` | Ghi nộp tiền: số còn thiếu giảm đúng bằng số vừa nộp | [NopTienDongGopApiController.java:67](src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L67), [NopTienService.java:67](src/main/java/vn/edu/hust/bluemoon/thuphi/NopTienService.java#L67) | [NopTienPage.jsx](frontend/src/pages/NopTienPage.jsx) | [ThuPhiTest.java:286](src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L286) |
| **US-010** | `AC2` | Từ chối số tiền ≤ 0 hoặc không phải số nguyên hợp lệ | [NopTienService.java:89](src/main/java/vn/edu/hust/bluemoon/thuphi/NopTienService.java#L89), [SoTien.java:22](src/main/java/vn/edu/hust/bluemoon/chung/SoTien.java#L22) | [NopTienPage.jsx](frontend/src/pages/NopTienPage.jsx) | [ThuPhiTest.java:297](src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L297) |
| **US-010** | `AC3` | Lịch sử nộp tiền hiển thị đủ hộ, khoản, kỳ, số tiền, người thu, thời điểm (`LanNopDto`) | [NopTienDongGopApiController.java:50](src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L50), [LanNopRepository.java:47](src/main/java/vn/edu/hust/bluemoon/thuphi/LanNopRepository.java#L47) | [NopTienPage.jsx:257](frontend/src/pages/NopTienPage.jsx#L257) | [ThuPhiTest.java:309](src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L309) |
| **US-010** | `AC4` | Nguyên tử giao dịch: lỗi giữa chừng thì rollback, không ghi lần nộp và số còn thiếu giữ nguyên | [NopTienService.java:23](src/main/java/vn/edu/hust/bluemoon/thuphi/NopTienService.java#L23) | [NopTienPage.jsx](frontend/src/pages/NopTienPage.jsx) | [GiaoDichNopTienTest.java:74](src/test/java/vn/edu/hust/bluemoon/GiaoDichNopTienTest.java#L74) |
| **US-010** | `AC5` | Không nhận vượt số còn thiếu (kể cả 2 yêu cầu nộp đồng thời nhờ `@Lock` `khoaDeGhi`) | [NopTienService.java:97](src/main/java/vn/edu/hust/bluemoon/thuphi/NopTienService.java#L97), [KhoanPhaiThuRepository.java:52](src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanPhaiThuRepository.java#L52) | [NopTienPage.jsx](frontend/src/pages/NopTienPage.jsx) | [ThuPhiTest.java:323](src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L323), [GiaoDichNopTienTest.java:95](src/test/java/vn/edu/hust/bluemoon/GiaoDichNopTienTest.java#L95) |
| **US-011** | `AC1` | Gửi lại cùng một lần nộp (cùng `maPhien` / bấm đúp / chạy đồng thời) chỉ ghi 1 lần | [NopTienService.java:47](src/main/java/vn/edu/hust/bluemoon/thuphi/NopTienService.java#L47), [LanNop.java:9](src/main/java/vn/edu/hust/bluemoon/thuphi/LanNop.java#L9) | [NopTienPage.jsx:4](frontend/src/pages/NopTienPage.jsx#L4) | [ThuPhiTest.java:338](src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L338), [GiaoDichNopTienTest.java:85](src/test/java/vn/edu/hust/bluemoon/GiaoDichNopTienTest.java#L85) |
| **US-011** | `AC2` | Hai lần nộp khác nhau (khác `maPhien`) dù cùng số tiền vẫn đều được ghi | [NopTienService.java:47](src/main/java/vn/edu/hust/bluemoon/thuphi/NopTienService.java#L47) | [NopTienPage.jsx:4](frontend/src/pages/NopTienPage.jsx#L4) | [ThuPhiTest.java:352](src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L352) |
| **US-012** | `AC1` | Ghi đóng góp tự nguyện theo hộ và đợt đang mở (có `maPhien` & `@Lock` đợt) | [NopTienDongGopApiController.java:96](src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L96), [DongGopService.java:84](src/main/java/vn/edu/hust/bluemoon/thuphi/DongGopService.java#L84) | [NopTienPage.jsx:70](frontend/src/pages/NopTienPage.jsx#L70) | [DongGopTest.java:81](src/test/java/vn/edu/hust/bluemoon/DongGopTest.java#L81), [XungDotDongThoiTest.java:91](src/test/java/vn/edu/hust/bluemoon/XungDotDongThoiTest.java#L91) |
| **US-012** | `AC2` | Hộ không tham gia đóng góp không bị tạo công nợ | [DongGopService.java:28](src/main/java/vn/edu/hust/bluemoon/thuphi/DongGopService.java#L28) | [NopTienPage.jsx](frontend/src/pages/NopTienPage.jsx) | [DongGopTest.java:95](src/test/java/vn/edu/hust/bluemoon/DongGopTest.java#L95) |
| **US-012** | `AC3` | Từ chối số tiền ≤ 0 hoặc không phải số | [DongGopService.java:115](src/main/java/vn/edu/hust/bluemoon/thuphi/DongGopService.java#L115) | [NopTienPage.jsx](frontend/src/pages/NopTienPage.jsx) | [DongGopTest.java:108](src/test/java/vn/edu/hust/bluemoon/DongGopTest.java#L108) |
| **US-012** | `AC4` | Từ chối đóng góp khi đợt đã kết thúc hoặc chưa bắt đầu | [DongGopService.java:106](src/main/java/vn/edu/hust/bluemoon/thuphi/DongGopService.java#L106) | [NopTienPage.jsx](frontend/src/pages/NopTienPage.jsx) | [DongGopTest.java:119](src/test/java/vn/edu/hust/bluemoon/DongGopTest.java#L119) |
| **US-013** | `AC1` | Xuất giấy xác nhận giao dịch đủ mã phiếu (`PT-`/`DG-`), hộ, khoản, số tiền, ngày, người thu | [NopTienDongGopApiController.java:105](src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L105), [NopTienDongGopApiController.java:116](src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L116) | [NopTienPage.jsx:94](frontend/src/pages/NopTienPage.jsx#L94) | [Sprint23ApiTest.java:136](src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L136) |
| **US-013** | `AC2` | Xuất lại nhiều lần giữ nguyên mã phiếu & số tiền, không tạo giao dịch mới (chỉ `GET` đọc `LanNopDto`/`DongGopDto`) | [NopTienDongGopApiController.java:105](src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L105) | [NopTienPage.jsx:116](frontend/src/pages/NopTienPage.jsx#L116) | [Sprint23ApiTest.java:136](src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L136) |
| **US-014** | `AC1` | Hộ nộp một phần hiện đúng số còn thiếu = phải thu − đã thu (`PhaiThuDto`) | [CongNoThongKeApiController.java:46](src/main/java/vn/edu/hust/bluemoon/api/CongNoThongKeApiController.java#L46), [KhoanPhaiThuRepository.java:81](src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanPhaiThuRepository.java#L81) | [CongNoPage.jsx](frontend/src/pages/CongNoPage.jsx) | [CongNoThongKeTest.java:65](src/test/java/vn/edu/hust/bluemoon/CongNoThongKeTest.java#L65) |
| **US-014** | `AC2` | Hộ đã nộp đủ không xuất hiện trong danh sách còn thiếu | [KhoanPhaiThuRepository.java:40](src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanPhaiThuRepository.java#L40) | [CongNoPage.jsx](frontend/src/pages/CongNoPage.jsx) | [CongNoThongKeTest.java:77](src/test/java/vn/edu/hust/bluemoon/CongNoThongKeTest.java#L77) |
| **US-014** | `AC3` | Không có hộ nào thiếu (hoặc tháng chưa lập kỳ) thì trả danh sách rỗng & cờ `coKy` | [CongNoThongKeApiController.java:60](src/main/java/vn/edu/hust/bluemoon/api/CongNoThongKeApiController.java#L60), [KyThuRepository.java:27](src/main/java/vn/edu/hust/bluemoon/thuphi/KyThuRepository.java#L27) | [CongNoPage.jsx:74](frontend/src/pages/CongNoPage.jsx#L74) | [CongNoThongKeTest.java:83](src/test/java/vn/edu/hust/bluemoon/CongNoThongKeTest.java#L83) |
| **US-014** | `AC4` | NFR-002: ≥ 95/100 lần lọc hộ còn thiếu phản hồi ≤ 2 giây với 500 hộ, 12.000 giao dịch | [KhoanPhaiThuRepository.java:81](src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanPhaiThuRepository.java#L81) | [CongNoPage.jsx](frontend/src/pages/CongNoPage.jsx) | [HieuNangTest.java:116](src/test/java/vn/edu/hust/bluemoon/HieuNangTest.java#L116) |
| **US-015** | `AC1` | Tổng thực thu bằng tổng các giao dịch trong khoảng `[từ, đến]` & xuất Excel `.xlsx` | [CongNoThongKeApiController.java:66](src/main/java/vn/edu/hust/bluemoon/api/CongNoThongKeApiController.java#L66), [CongNoThongKeApiController.java:77](src/main/java/vn/edu/hust/bluemoon/api/CongNoThongKeApiController.java#L77) | [ThongKePage.jsx](frontend/src/pages/ThongKePage.jsx) | [CongNoThongKeTest.java:113](src/test/java/vn/edu/hust/bluemoon/CongNoThongKeTest.java#L113), [Sprint23ApiTest.java:172](src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L172) |
| **US-015** | `AC2` | Giao dịch ngoài khoảng thời gian không được cộng; từ chối đến ngày trước từ ngày | [ThongKeService.java:34](src/main/java/vn/edu/hust/bluemoon/thuphi/ThongKeService.java#L34) | [ThongKePage.jsx](frontend/src/pages/ThongKePage.jsx) | [CongNoThongKeTest.java:122](src/test/java/vn/edu/hust/bluemoon/CongNoThongKeTest.java#L122) |
| **US-015** | `AC3` | Tách riêng bảng phí bắt buộc và đóng góp tự nguyện (`DongThongKe`) | [LanNopRepository.java:39](src/main/java/vn/edu/hust/bluemoon/thuphi/LanNopRepository.java#L39), [DongGopRepository.java:37](src/main/java/vn/edu/hust/bluemoon/thuphi/DongGopRepository.java#L37) | [ThongKePage.jsx](frontend/src/pages/ThongKePage.jsx) | [CongNoThongKeTest.java:134](src/test/java/vn/edu/hust/bluemoon/CongNoThongKeTest.java#L134) |
| **US-016** | `AC1` | Đúng tên đăng nhập & mật khẩu (BCrypt) cấp JWT HS256 và vào được hệ thống | [AuthApiController.java:1](src/main/java/vn/edu/hust/bluemoon/api/AuthApiController.java#L1), [JwtService.java:69](src/main/java/vn/edu/hust/bluemoon/cauhinh/JwtService.java#L69) | [LoginPage.jsx](frontend/src/pages/LoginPage.jsx) | [Sprint1ApiTest.java:59](src/test/java/vn/edu/hust/bluemoon/Sprint1ApiTest.java#L59) |
| **US-016** | `AC2` | Sai mật khẩu, sai tên đăng nhập hay tài khoản bị khóa đều trả cùng 1 thông báo 401 | [AuthApiController.java:20](src/main/java/vn/edu/hust/bluemoon/api/AuthApiController.java#L20) | [LoginPage.jsx](frontend/src/pages/LoginPage.jsx) | [Sprint1ApiTest.java:59](src/test/java/vn/edu/hust/bluemoon/Sprint1ApiTest.java#L59) |
| **US-016** | `AC3` | Chưa đăng nhập (không có JWT hợp lệ) bị chặn 401 trên mọi API (trừ `/api/auth/login`, `/api/health`) | [SecurityConfig.java:31](src/main/java/vn/edu/hust/bluemoon/cauhinh/SecurityConfig.java#L31), [JwtAuthFilter.java:32](src/main/java/vn/edu/hust/bluemoon/cauhinh/JwtAuthFilter.java#L32) | [App.jsx:48](frontend/src/App.jsx#L48) | [Sprint1ApiTest.java:59](src/test/java/vn/edu/hust/bluemoon/Sprint1ApiTest.java#L59) |
| **US-017** | `AC1` | Quản trị viên đăng ký tài khoản mới (từ chối tên trùng) và gán vai trò động (`<bang>:<r|w|e>`) | [TaiKhoanApiController.java:48](src/main/java/vn/edu/hust/bluemoon/api/TaiKhoanApiController.java#L48), [TaiKhoanService.java:48](src/main/java/vn/edu/hust/bluemoon/taikhoan/TaiKhoanService.java#L48) | [TaiKhoanPage.jsx](frontend/src/pages/TaiKhoanPage.jsx) | [Sprint1ApiTest.java:84](src/test/java/vn/edu/hust/bluemoon/Sprint1ApiTest.java#L84), [RbacDongVaRollbackTest.java:74](src/test/java/vn/edu/hust/bluemoon/RbacDongVaRollbackTest.java#L74) |
| **US-017** | `AC2` | Tài khoản chỉ xem (`:r`) không thực hiện được thao tác ghi (`:w`), chặn cả ở `@PreAuthorize`, `DbGateway` & `BaoVeTruyCapDbAspect` | [DbGateway.java:90](src/main/java/vn/edu/hust/bluemoon/cauhinh/DbGateway.java#L90), [BaoVeTruyCapDbAspect.java:52](src/main/java/vn/edu/hust/bluemoon/cauhinh/BaoVeTruyCapDbAspect.java#L52) | [App.jsx:82](frontend/src/App.jsx#L82) | [Sprint1ApiTest.java:84](src/test/java/vn/edu/hust/bluemoon/Sprint1ApiTest.java#L84), [RbacDongVaRollbackTest.java:215](src/test/java/vn/edu/hust/bluemoon/RbacDongVaRollbackTest.java#L215) |
| **US-017** | `AC3` | Không có quyền chức năng/nhóm bảng (hoặc `nhan_khau:e`) thì bị từ chối 403; `QUAN_TRI` & `admin` luôn giữ `*:rwe` | [BoKiemTraQuyen.java:16](src/main/java/vn/edu/hust/bluemoon/cauhinh/BoKiemTraQuyen.java#L16), [VaiTroService.java:54](src/main/java/vn/edu/hust/bluemoon/taikhoan/VaiTroService.java#L54) | [TaiKhoanPage.jsx](frontend/src/pages/TaiKhoanPage.jsx) | [RbacDongVaRollbackTest.java:170](src/test/java/vn/edu/hust/bluemoon/RbacDongVaRollbackTest.java#L170) |
| **US-017** | `AC4` | Khóa tài khoản → AOP tự xóa cache `TAI_KHOAN_AUTH` sau commit → JWT cũ mất hiệu lực 401 ngay lập tức | [TaiKhoanService.java:101](src/main/java/vn/edu/hust/bluemoon/taikhoan/TaiKhoanService.java#L101), [TuDongXoaCacheAspect.java:41](src/main/java/vn/edu/hust/bluemoon/cauhinh/TuDongXoaCacheAspect.java#L41) | [TaiKhoanPage.jsx:72](frontend/src/pages/TaiKhoanPage.jsx#L72) | [Sprint1ApiTest.java:84](src/test/java/vn/edu/hust/bluemoon/Sprint1ApiTest.java#L84), [CacheCaffeineTest.java:55](src/test/java/vn/edu/hust/bluemoon/CacheCaffeineTest.java#L55) |
| **US-018** | `AC1` | Đổi mật khẩu thành công (đúng mật khẩu cũ, mới 8–64 ký tự, khớp nhập lại) | [CaNhanApiController.java:41](src/main/java/vn/edu/hust/bluemoon/api/CaNhanApiController.java#L41), [CaNhanService.java:37](src/main/java/vn/edu/hust/bluemoon/taikhoan/CaNhanService.java#L37) | [CaNhanPage.jsx:37](frontend/src/pages/CaNhanPage.jsx#L37) | [CaNhanTest.java:64](src/test/java/vn/edu/hust/bluemoon/CaNhanTest.java#L64) |
| **US-018** | `AC2` | Sai mật khẩu cũ, không khớp nhập lại hoặc ngoài 8–64 ký tự thì từ chối, giữ mật khẩu cũ | [CaNhanService.java:40](src/main/java/vn/edu/hust/bluemoon/taikhoan/CaNhanService.java#L40) | [CaNhanPage.jsx:37](frontend/src/pages/CaNhanPage.jsx#L37) | [CaNhanTest.java:82](src/test/java/vn/edu/hust/bluemoon/CaNhanTest.java#L82) |
| **US-018** | `AC3` | Tự sửa họ tên, số điện thoại của chính mình (chống IDOR tại `DbGateway.docCaNhan`/`ghiCaNhan`) | [CaNhanApiController.java:35](src/main/java/vn/edu/hust/bluemoon/api/CaNhanApiController.java#L35), [DbGateway.java:71](src/main/java/vn/edu/hust/bluemoon/cauhinh/DbGateway.java#L71) | [CaNhanPage.jsx:21](frontend/src/pages/CaNhanPage.jsx#L21) | [CaNhanTest.java:98](src/test/java/vn/edu/hust/bluemoon/CaNhanTest.java#L98), [CaNhanTest.java:1](src/test/java/vn/edu/hust/bluemoon/CaNhanTest.java#L1) |

---

## 11. Danh sách toàn bộ DTO & vị trí mã nguồn (bấm để mở trong VS Code)

### 11.1. CQRS Read Projection DTOs (tệp độc lập — đọc thẳng từ SQL `SELECT new ...`, không nạp JPA Entity)

| DTO | Vị trí tệp | Mục đích & Repository sử dụng |
|---|---|---|
| `CanHoDto` | [CanHoDto.java:6](src/main/java/vn/edu/hust/bluemoon/cudan/CanHoDto.java#L6) | Danh sách / chi tiết căn hộ (`CanHoRepository`) |
| `HoDto` | [HoDto.java:7](src/main/java/vn/edu/hust/bluemoon/cudan/HoDto.java#L7) | Tìm kiếm / chi tiết hộ kèm mã căn hộ, diện tích (`HoRepository.timKiemDto`) |
| `TraCuuNhanKhauDto` | [TraCuuNhanKhauDto.java:12](src/main/java/vn/edu/hust/bluemoon/cudan/TraCuuNhanKhauDto.java#L12) | Tra cứu nhân khẩu + tạm trú/vắng 1 SQL `LEFT JOIN` & xuất Excel (`NhanKhauRepository.traCuuDto`) |
| `PhaiThuDto` | [PhaiThuDto.java:6](src/main/java/vn/edu/hust/bluemoon/thuphi/PhaiThuDto.java#L6) | Khoản phải thu theo kỳ, theo hộ & lọc công nợ còn thiếu (`KhoanPhaiThuRepository`) |
| `LanNopDto` | [LanNopDto.java:7](src/main/java/vn/edu/hust/bluemoon/thuphi/LanNopDto.java#L7) | Lịch sử nộp tiền bắt buộc & dữ liệu giấy xác nhận, gồm `chuHo` (`LanNopRepository`) |
| `DongGopDto` | [DongGopDto.java:7](src/main/java/vn/edu/hust/bluemoon/thuphi/DongGopDto.java#L7) | Đóng góp tự nguyện theo đợt/hộ & dữ liệu giấy xác nhận, gồm `chuHo` (`DongGopRepository`) |
| `DongThongKe` | [DongThongKe.java:6](src/main/java/vn/edu/hust/bluemoon/thuphi/DongThongKe.java#L6) | Tổng hợp thực thu theo khoản phí bắt buộc / tự nguyện (`LanNopRepository.thongKe`, `DongGopRepository.thongKe`) |
| `TaiKhoanDto` | [TaiKhoanDto.java:4](src/main/java/vn/edu/hust/bluemoon/taikhoan/TaiKhoanDto.java#L4) | Thông tin tài khoản an toàn (không nạp `mat_khau`, `TaiKhoanRepository.dsDto`) |

### 11.2. Response & Composite DTOs (record lồng trong API Controller / Service)

| DTO | Vị trí tệp | Mục đích |
|---|---|---|
| `NguoiDungDto` | [AuthApiController.java:67](src/main/java/vn/edu/hust/bluemoon/api/AuthApiController.java#L67) | Thông tin người dùng & danh sách quyền trả về từ `/api/auth/login`, `/api/auth/me` |
| `TongQuanDto` | [TongQuanCacheService.java:43](src/main/java/vn/edu/hust/bluemoon/api/TongQuanCacheService.java#L43) | Số liệu tổng quan Dashboard (cache `TONG_QUAN`) |
| `NhanKhauDto` | [HoApiController.java:96](src/main/java/vn/edu/hust/bluemoon/api/HoApiController.java#L96) | Thông tin nhân khẩu đang ở trong chi tiết hộ |
| `BienDongDto` | [HoApiController.java:106](src/main/java/vn/edu/hust/bluemoon/api/HoApiController.java#L106) | Lịch sử biến động nhân khẩu của hộ |
| `ChiTietHoDto` | [HoApiController.java:115](src/main/java/vn/edu/hust/bluemoon/api/HoApiController.java#L115) | Gộp `HoDto` + nhân khẩu đang ở + lịch sử biến động (`GET /api/ho/{id}`) |
| `TamTruDto` | [CuDanMoRongApiController.java:100](src/main/java/vn/edu/hust/bluemoon/api/CuDanMoRongApiController.java#L100) | Đợt tạm trú / tạm vắng theo hộ (`GET/POST /api/ho/{id}/tam-tru`) |
| `KhoanThuDto` | [KhoanThuApiController.java:88](src/main/java/vn/edu/hust/bluemoon/api/KhoanThuApiController.java#L88) | Thông tin khoản thu bắt buộc / tự nguyện |
| `KyThuDto` | [KhoanThuApiController.java:100](src/main/java/vn/edu/hust/bluemoon/api/KhoanThuApiController.java#L100) | Thông tin kỳ thu theo tháng/năm |
| `DotDto` | [KhoanThuApiController.java:109](src/main/java/vn/edu/hust/bluemoon/api/KhoanThuApiController.java#L109) | Thông tin đợt đóng góp tự nguyện |
| `ChiTietKhoanThuDto` | [KhoanThuApiController.java:117](src/main/java/vn/edu/hust/bluemoon/api/KhoanThuApiController.java#L117) | Chi tiết khoản thu kèm danh sách kỳ thu & đợt đóng góp |
| `ChiTietKyThuDto` | [KhoanThuApiController.java:119](src/main/java/vn/edu/hust/bluemoon/api/KhoanThuApiController.java#L119) | Chi tiết kỳ thu kèm danh sách `PhaiThuDto` |
| `KetQuaLapKyDto` | [KhoanThuApiController.java:121](src/main/java/vn/edu/hust/bluemoon/api/KhoanThuApiController.java#L121) | Kết quả lập / lập lại kỳ thu (số hộ lập mới, chưa lập được, giữ nguyên) |
| `HoThuPhiDto` | [NopTienDongGopApiController.java:130](src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L130) | Tổng hợp phải thu, lần nộp và đóng góp của 1 hộ (`GET /api/nop-tien/ho/{hoId}`) |
| `ChiTietDotDto` | [NopTienDongGopApiController.java:132](src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L132) | Chi tiết đợt đóng góp kèm tổng tiền & danh sách `DongGopDto` |
| `KetQuaNopDto` | [NopTienDongGopApiController.java:134](src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L134) | Kết quả ghi nộp phí bắt buộc kèm cờ chống trùng `ghiTrung` |
| `KetQuaDongGopDto` | [NopTienDongGopApiController.java:136](src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L136) | Kết quả ghi đóng góp tự nguyện kèm cờ chống trùng `ghiTrung` |
| `GiayXacNhanDto` | [NopTienDongGopApiController.java:138](src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L138) | Dữ liệu in giấy xác nhận giao dịch (`maPhieu`, `chuHo`, `nguoiNop`, `soTienBangChu`) |
| `KetQuaCongNo` | [CongNoService.java:46](src/main/java/vn/edu/hust/bluemoon/thuphi/CongNoService.java#L46) | Kết quả lọc công nợ còn thiếu theo kỳ (`GET /api/cong-no`) |
| `ThongKeDto` | [CongNoThongKeApiController.java:92](src/main/java/vn/edu/hust/bluemoon/api/CongNoThongKeApiController.java#L92) | Kết quả thống kê thực thu tách bắt buộc / tự nguyện (`GET /api/thong-ke`) |
| `VaiTroDto` | [VaiTroApiController.java:38](src/main/java/vn/edu/hust/bluemoon/api/VaiTroApiController.java#L38) | Thông tin vai trò động & chuỗi quyền `<bang>:<r|w|e>` (`GET/POST/PUT /api/vai-tro`) |

---

## 12. Danh sách toàn bộ 13 bảng CSDL (Flyway Migration, Entity, Repository)

> Quản lý schema bằng Flyway (`ddl-auto=validate`): [V1__khoi_tao_csdl.sql](src/main/resources/db/migration/V1__khoi_tao_csdl.sql), [V2__rbac_dong.sql](src/main/resources/db/migration/V2__rbac_dong.sql), [V3__them_phien_ban.sql](src/main/resources/db/migration/V3__them_phien_ban.sql) · Cổng truy cập định danh bảng tại [BangDb.java](src/main/java/vn/edu/hust/bluemoon/cauhinh/BangDb.java).

| STT | Tên bảng (`BangDb`) | Flyway SQL | Entity | Repository | Khóa / Ràng buộc / Index chính |
|:-:|---|---|---|---|---|
| 1 | `can_ho` | [V1:4](src/main/resources/db/migration/V1__khoi_tao_csdl.sql#L4), [V3:4](src/main/resources/db/migration/V3__them_phien_ban.sql#L4) | [CanHo.java](src/main/java/vn/edu/hust/bluemoon/cudan/CanHo.java) | [CanHoRepository.java](src/main/java/vn/edu/hust/bluemoon/cudan/CanHoRepository.java) | `UK(ma_can_ho)`, `@Version phien_ban` |
| 2 | `ho` | [V1:13](src/main/resources/db/migration/V1__khoi_tao_csdl.sql#L13), [V3:5](src/main/resources/db/migration/V3__them_phien_ban.sql#L5) | [Ho.java](src/main/java/vn/edu/hust/bluemoon/cudan/Ho.java) | [HoRepository.java](src/main/java/vn/edu/hust/bluemoon/cudan/HoRepository.java) | `UK(ma_ho)`, `UK(can_ho_id)`, `FK(can_ho)`, `IX(nguoi_dai_dien)`, `@Version phien_ban` |
| 3 | `nhan_khau` | [V1:26](src/main/resources/db/migration/V1__khoi_tao_csdl.sql#L26) | [NhanKhau.java](src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhau.java) | [NhanKhauRepository.java](src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauRepository.java) | `UK(ma_nhan_khau)`, `FK(ho)`, `IX(ho_id, trang_thai)`, `IX(trang_thai)` |
| 4 | `bien_dong` | [V1:42](src/main/resources/db/migration/V1__khoi_tao_csdl.sql#L42) | [BienDong.java](src/main/java/vn/edu/hust/bluemoon/cudan/BienDong.java) | [BienDongRepository.java](src/main/java/vn/edu/hust/bluemoon/cudan/BienDongRepository.java) | `FK(nhan_khau)`, `FK(ho)`, `IX(ho_id, ngay_hieu_luc, id)`, `IX(nhan_khau_id, ngay_hieu_luc, id)` |
| 5 | `tam_tru_tam_vang` | [V1:57](src/main/resources/db/migration/V1__khoi_tao_csdl.sql#L57) | [TamTruTamVang.java](src/main/java/vn/edu/hust/bluemoon/cudan/TamTruTamVang.java) | [TamTruTamVangRepository.java](src/main/java/vn/edu/hust/bluemoon/cudan/TamTruTamVangRepository.java) | `FK(nhan_khau)`, `FK(ho)`, `IX(nhan_khau_id, tu_ngay, den_ngay)`, `IX(ho_id, tu_ngay, id)`, `IX(tu_ngay, den_ngay)` |
| 6 | `khoan_thu` | [V1:75](src/main/resources/db/migration/V1__khoi_tao_csdl.sql#L75) | [KhoanThu.java](src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanThu.java) | [KhoanThuRepository.java](src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanThuRepository.java) | `UK(ma_khoan_thu)` |
| 7 | `dot_dong_gop` | [V1:88](src/main/resources/db/migration/V1__khoi_tao_csdl.sql#L88) | [DotDongGop.java](src/main/java/vn/edu/hust/bluemoon/thuphi/DotDongGop.java) | [DotDongGopRepository.java](src/main/java/vn/edu/hust/bluemoon/thuphi/DotDongGopRepository.java) | `FK(khoan_thu)`, `IX(ngay_bat_dau, ngay_ket_thuc)`, `IX(khoan_thu_id, ngay_bat_dau)` |
| 8 | `ky_thu` | [V1:100](src/main/resources/db/migration/V1__khoi_tao_csdl.sql#L100) | [KyThu.java](src/main/java/vn/edu/hust/bluemoon/thuphi/KyThu.java) | [KyThuRepository.java](src/main/java/vn/edu/hust/bluemoon/thuphi/KyThuRepository.java) | `UK(khoan_thu_id, nam, thang)`, `FK(khoan_thu)`, `IX(nam, thang, khoan_thu_id)` |
| 9 | `khoan_phai_thu` | [V1:115](src/main/resources/db/migration/V1__khoi_tao_csdl.sql#L115) | [KhoanPhaiThu.java](src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanPhaiThu.java) | [KhoanPhaiThuRepository.java](src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanPhaiThuRepository.java) | `UK(ky_thu_id, ho_id)`, `FK(ky_thu)`, `FK(ho)`, `IX(ho_id)`, `IX(ky_thu_id, trang_thai, so_da_thu, so_phai_thu)` |
| 10 | `lan_nop` | [V1:131](src/main/resources/db/migration/V1__khoi_tao_csdl.sql#L131) | [LanNop.java](src/main/java/vn/edu/hust/bluemoon/thuphi/LanNop.java) | [LanNopRepository.java](src/main/java/vn/edu/hust/bluemoon/thuphi/LanNopRepository.java) | `UK(ma_phien)` (chống ghi trùng), `FK(khoan_phai_thu)`, `IX(thoi_diem)`, `IX(khoan_phai_thu_id, thoi_diem)` |
| 11 | `dong_gop` | [V1:146](src/main/resources/db/migration/V1__khoi_tao_csdl.sql#L146) | [DongGop.java](src/main/java/vn/edu/hust/bluemoon/thuphi/DongGop.java) | [DongGopRepository.java](src/main/java/vn/edu/hust/bluemoon/thuphi/DongGopRepository.java) | `UK(ma_phien)` (chống ghi trùng), `FK(dot_dong_gop)`, `FK(ho)`, `IX(thoi_diem)`, `IX(dot_dong_gop_id, thoi_diem)`, `IX(ho_id, thoi_diem)` |
| 12 | `tai_khoan` | [V1:164](src/main/resources/db/migration/V1__khoi_tao_csdl.sql#L164), [V2:13](src/main/resources/db/migration/V2__rbac_dong.sql#L13), [V3:6](src/main/resources/db/migration/V3__them_phien_ban.sql#L6) | [TaiKhoan.java](src/main/java/vn/edu/hust/bluemoon/taikhoan/TaiKhoan.java) | [TaiKhoanRepository.java](src/main/java/vn/edu/hust/bluemoon/taikhoan/TaiKhoanRepository.java) | `UK(ten_dang_nhap)`, `@Version phien_ban` |
| 13 | `vai_tro` | [V2:4](src/main/resources/db/migration/V2__rbac_dong.sql#L4) | [VaiTroEntity.java](src/main/java/vn/edu/hust/bluemoon/taikhoan/VaiTroEntity.java) | [VaiTroRepository.java](src/main/java/vn/edu/hust/bluemoon/taikhoan/VaiTroRepository.java) | `UK(ma_vai_tro)`, lưu chuỗi quyền RBAC động `<bang>:<r|w|e>` |
