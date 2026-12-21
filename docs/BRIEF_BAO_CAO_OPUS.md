# Brief Kỹ Thuật Dự Án BlueMoon (Dùng để viết Báo cáo)

> **Mục đích file này:** Tổng hợp ngắn gọn, chính xác 100% theo mã nguồn hiện tại (`main`, commit `4756a4b`) để làm đầu vào viết báo cáo kỹ thuật / báo cáo môn học IT3180.

---

## 1. Tổng quan & Công nghệ
- **Hệ thống:** BlueMoon — Phần mềm quản lý cư dân và thu phí chung cư (đủ 18 User Story: US-001 → US-018).
- **Backend:** Java 21, Spring Boot 4.1.1 (Web MVC, Security JWT Stateless, Data JPA/Hibernate `open-in-view=false`, Validation, AOP, Actuator/Micrometer), Flyway (`V1`–`V5`), Apache POI SXSSF streaming, Google `libphonenumber` (8.13.55).
- **CSDL & Hạ tầng mở rộng:** H2 (chạy thử / kiểm thử), MySQL 8+ (triển khai thật, HikariCP `max=30, min=10`), Cache 2 tầng **L1 Caffeine + L2 Redis** (tùy chọn `bluemoon.redis.enabled=true`) + Redis Pub/Sub đồng bộ xóa L1 và phát sự kiện **SSE Live**.
- **Frontend:** React + Vite SPA (`frontend/src/`), nhận cập nhật thời gian thực qua Server-Sent Events (`/api/live`).

---

## 2. Kiến trúc phân tầng & Cấu trúc mã nguồn
Kiến trúc 3 tầng chặt chẽ **`Controller (HTTP) → Service (@Transactional + Logic) → Repository (DB)`** — **0 Controller** truy cập trực tiếp `Repository` hay `DbGateway`, **0 `JdbcTemplate`/`EntityManager`** ở tầng Service.

Thứ tự phụ thuộc từ gốc → ngọn (độ sâu kiến trúc tối đa: **4 tầng** / 8 file tính cả chuỗi khóa ngoại JPA):
1. `chung/` *(0 phụ thuộc ra ngoài)*: `ThucThe` (marker interface), `BangEntity`, `KiemTra`, `PhanTrang`, `SoTien`, `NgayThang`, `XuatExcel`, exception, `chung/rangbuoc/` (`@ToiDaTrim`, `@SoDienThoaiHopLe`, `@NgayHopLe`).
2. `cauhinh/`:
   - `cauhinh/db/`: `DbGateway`, `BaoVeTruyCapDbAspect`, `@DocHeThong`, `HanhDongDb`.
   - `cauhinh/baomat/`: `SecurityConfig`, `JwtService`, `JwtAuthFilter`, `BoKiemTraQuyen`, `QuyenChuoi`, `@YeuCauQuyen`, `KiemTraQuyenAspect`.
   - `cauhinh/cache/`: `CacheConfig`, `RedisCacheConfig`, `TuDongXoaCacheAspect`.
3. `taikhoan/` & `cudan/` *(cùng bậc)*: mỗi domain tách 4 tầng 1 chiều `entity/ → dto/ → repo/ → service/`.
4. `thuphi/`: `entity/ → dto/ → repo/ → service/` (phụ thuộc `cudan`, `taikhoan`).
5. `api/`: `api/cudan/`, `api/thuphi/`, `api/taikhoan/`, `api/live/`, `ApiExceptionHandler`, `HeThongApiController`, `TongQuanCacheService`.
6. `khoitao/`: `DuLieuMau` (seed dữ liệu mẫu).

---

## 3. Bảo mật, Phân quyền & Nguyên tắc Single Source of Truth (SSOT)
- **RBAC động trong CSDL (`vai_tro`, Flyway `V2`):** Chuỗi quyền `<bang>:<r|w|e>` (đọc, ghi, xuất Excel). Tài khoản `admin` gốc và vai trò `QUAN_TRI` khóa cứng toàn quyền `*:rwe`. Mọi endpoint xuất Excel đều đòi quyền `:e`.
- **SSOT cho bảng, cột & quyền (khóa kiểu lúc biên dịch, 0 chi phí runtime):**
  - Toàn bộ 13 JPA Entity `implements ThucThe`.
  - `BangEntity` đọc trực tiếp `@Table(name)` và `@Column(length)` từ Entity (cache vĩnh viễn theo vòng đời JVM).
  - `@YeuCauQuyen(ghi = CanHo.class)` thay toàn bộ chuỗi `@PreAuthorize` rời rạc; `KiemTraQuyenAspect` chạy trước `@Transactional`.
  - `DbGateway` + `BaoVeTruyCapDbAspect` chặn gọi lách Repository ngoài cổng, chặn gọi chéo bảng và chặn lệnh GHI đặt nhầm trong `db.doc(...)`. `DbGateway` tích hợp luôn **khối nguyên tử & khóa tập trung** (`docNguyenTu` REPEATABLE_READ, `ghiNguyenTu`, `khoaDeGhi`, `khoaVaGhi`, `KieuKhoa`) — xóa bỏ `TransactionTemplate` ở `DongGopService` và 6 hàm `khoaDeGhi(id)` lặp lại ở tầng Repository. Hàm đọc hạ tầng gắn `@DocHeThong` (tuyệt đối không cho ghi).
  - `@ToiDaTrim(entity = ..., field = ...)` & `KiemTra.toiDa(Entity.class, ...)` cấm nhập con số độ dài tay, tự đồng bộ với `@Column(length)` (có test CI `BangEntityDoDaiCotTest` kiểm tra toàn bộ 25 annotation).
  - Số điện thoại kiểm tra theo chuẩn quốc tế từng quốc gia qua Google `libphonenumber` (mặc định vùng `VN`).

---

## 4. Hiệu năng RAM, Cache, Streaming & Xử lý đồng thời
- **CQRS Read bằng DTO Projection (`SELECT new ...Dto(...)`):** Toàn bộ API đọc nặng (danh sách, tra cứu, công nợ, thống kê, lịch sử, giấy xác nhận, hồ sơ cá nhân) không nạp JPA Entity vào Hibernate Session; giữ `open-in-view=false`, mọi quan hệ LAZY có `@EntityGraph` / `JOIN FETCH`.
- **Phân trang & Streaming $O(1)$ RAM:**
  - Phân trang thống nhất qua `PhanTrang.tao(page, size)` (trần `200`), báo cáo công nợ & kỳ thu dùng Spring Data `Slice<PhaiThuDto>` (lookahead `size + 1`, không tốn `COUNT(*)`, không tạo trang rỗng khi số dòng chia hết cho 100).
  - Xuất Excel (`XuatExcel.ghiStream`) dùng SXSSF streaming trực tiếp ra `OutputStream` kết hợp Keyset Pagination (`id > :sauId`) theo lô 200 dòng.
  - Lập kỳ thu (`KyThuService` + `KhoanPhaiThuBatchRepository`) chạy theo lô 200 hộ bằng JDBC `batchUpdate` + `entityManager.clear()` → RAM cố định $O(200)$.
- **Cache đa tầng & chống bão Cache:**
  - *Cache metadata bất biến theo mã nguồn* (`BangEntity`, `BaoVeTruyCapDbAspect`, `KiemTraQuyenAspect`): lưu vĩnh viễn theo vòng đời JVM ($O(1)$).
  - *Cache dữ liệu nghiệp vụ* (`TAI_KHOAN_AUTH`, `TONG_QUAN`): 2 mức TTL (Hard Write TTL + Jitter chống Avalanche & Idle Access TTL), `@Cacheable(sync = true)` chống Cache Stampede, xóa tự động bằng AOP `afterCommit` theo đúng key bị đổi (`TuDongXoaCacheAspect`), đồng bộ đa server qua Redis Pub/Sub `bluemoon:cache-evict`.
- **Xử lý đồng thời & chống Race Condition:**
  - *Write–Write:* Khóa dòng `@Lock(PESSIMISTIC_WRITE)` (`timeout = 3s`) trên từng dòng `KhoanPhaiThu`, `@Version` chống Lost Update (`409 Conflict`), `UNIQUE(ma_phien)` + kiểm tra khớp payload chống ghi trùng/lệch giao dịch (`NopTienService`, `DongGopService` không khóa dòng cha `dot_dong_gop`). Chứng từ chụp cứng snapshot chủ hộ & người thu (`Flyway V4`).
  - *Read–Write:* Gộp thành 1 query (`chiTietDot`) hoặc `@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)` để đọc trên 1 MVCC snapshot duy nhất (an toàn trên cả H2 lẫn MySQL).
  - *Frontend Async Race:* Hook dùng chung `useTrangBaoCao` (`PhanTrang.jsx`) với `AbortController`, kiểm tra request/selection mới nhất, tách bộ lọc đang nhập khỏi bộ lọc đã xác nhận, tự lùi trang khi trang cuối rỗng.

---

## 5. Kết quả Kiểm thử & Benchmark
- **Kiểm thử tự động Backend:** **219 / 219 test PASS** (`0 Failures`, `0 Errors`, `0 Skipped` — JUnit 5 + Spring Security MockMvc, bao phủ toàn bộ 18 US, test phân quyền âm tính 400/403/404/409, test xung đột đồng thời, test thời hạn cache, test đối chiếu cột Entity, và `ProductionReadinessTest` kiểm tra Actuator/MDC/429 Rate-Limit/Audit Log).
- **Kiểm thử tự động & Build Frontend:** **5 / 5 Vitest + React Testing Library test PASS** (`484 ms`) + `npm run build` PASS (`55 modules`, `380 ms`).
- **Production Readiness & CI đa môi trường (`.github/workflows/kiem-thu.yml`):**
  - 3 job CI song song: `backend-h2`, `backend-mysql-redis` (chạy trên **MySQL 8.4 + Redis 7 thật**), và `frontend-test-build`.
  - Observability: Spring Boot Actuator (`/actuator/health`, `/actuator/metrics` khóa quyền `*:r`), `X-Request-Id` + SLF4J `MDC` (`reqId`, `user`), cảnh báo slow request (`>= 500 ms`).
  - Bảo vệ biên & Kiểm toán: Rate limit đăng nhập bằng Caffeine (`GioiHanDangNhap`, HTTP `429 Too Many Requests`), bảng nhật ký kiểm toán bất biến `nhat_ky_kiem_toan` (Flyway `V5`, append-only INSERT, `GET /api/nhat-ky` chỉ dành cho `QUAN_TRI`).
  - Script smoke test cụm Docker Compose (`scripts/smoke-test-docker.sh`).
- **Benchmark hiệu năng (NFR-002 yêu cầu ≥ 95% yêu cầu ≤ 2.000 ms):**
  - *Đo trên H2 (500 hộ, 12.000 giao dịch, 100 lượt/phép đo):* Tìm hộ P95 `< 1 ms`, Lọc công nợ P95 `0–1 ms`, Lịch sử nộp P95 `< 1 ms`, Thống kê cả năm P95 `11–13 ms`.
  - *Đo tải HTTP thực tế (`HieuNangThucTeTest`, 20 người dùng ảo đồng thời):* **2.669 req/s**, trung vị `6 ms`, P95 `12 ms`, `0` lỗi.

---

## 6. Quá trình rà soát & Phân loại nguyên nhân lỗi đã khắc phục
Trong quá trình kiểm toán kỹ thuật nhiều vòng, các lỗi phát hiện và đã xử lý triệt để chia thành 3 nhóm rõ rệt:
1. **Di sản kiến trúc từ bản MVP ban đầu:** Chưa phân trang API công nợ/kỳ thu/tài khoản (gây payload 1,39 MB ở quy mô 5.000 hộ), truy vấn dư ở `/api/nop-tien/ho/{hoId}`, Controller gọi thẳng Repository, lặp chuỗi quyền/tên sự kiện SSE giữa Backend và Frontend, phân trang kiểu `rows.length === 100`.
2. **Lỗi logic cục bộ:** Đếm `count(k)` thay vì `count(distinct k.ho.id)` cho hộ chưa lập được, thiếu nhánh cảnh báo `soChuaLapDuoc > 0` trên UI, lệch ngày do `.toISOString()` chuyển sang UTC, quên phát SSE ở `VaiTroApiController`, quên reset form đóng góp khi đổi hộ/đợt, gán cứng vai trò mặc định khi API vai trò lỗi, cập nhật số trang trước khi API thành công.
3. **Lỗi đồng thời & Race Condition:** 2 câu SQL đọc rời nhau (hoặc ở mức `READ_COMMITTED` trên H2) gây lệch danh sách vs tổng tiền; phản hồi API cũ ghi đè kết quả mới trên React; lập kỳ xong sau khi đổi khoản thu làm UI nhảy ngược; SSE Live đến giữa lúc chuyển trang hoặc áp nhầm bộ lọc đang gõ dở.

---

## Gợi ý prompt khi đưa file này cho Opus
> "Dựa trên file `BRIEF_BAO_CAO_OPUS.md` này, hãy viết báo cáo kỹ thuật / báo cáo đồ án hoàn chỉnh cho hệ thống BlueMoon bằng tiếng Việt học thuật, rõ ràng, có sơ đồ kiến trúc, bảng phân tích bảo mật/hiệu năng/kiểm thử và mục bài học kinh nghiệm từ quá trình rà soát lỗi. Không bịa thêm số liệu ngoài tài liệu."
