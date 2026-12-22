# Quy tắc thiết kế & phát triển — BlueMoon

Tài liệu ghi lại các quy tắc kỹ thuật cốt lõi được rút ra trong quá trình phát triển và rà soát dự án BlueMoon. Mọi thay đổi mới đều phải tuân thủ các quy tắc dưới đây.

---

## 1. Truy cập CSDL, Phân quyền & Chống đi lách
- Chỉ các lớp trong `gateway/` của từng domain được gọi Repository. Controller nhận request và định dạng response. Service điều phối giao dịch và nghiệp vụ, gọi gateway theo kiểu dữ liệu, không phụ thuộc trực tiếp JPA, JDBC hay HTTP.
- Các truy vấn hạ tầng được gọi trong phạm vi `@DocHeThong`. Repository JDBC phải khai báo `@BangJdbc` để kiểm tra đúng bảng và quyền ghi. `DbGateway.ghiNhatKy` chỉ thêm một bản ghi gắn với phiên và giao dịch hiện tại.
- `KienTrucTest` dùng `jdeps` trong JDK để rà chiều phụ thuộc khi chạy test.
- **Mọi lệnh truy cập DB nghiệp vụ phải đi qua `DbGateway`** (`db.doc`, `db.ghi`, `db.thucThi`, `db.docCaNhan`, `db.ghiCaNhan`) đúng Entity (`CanHo.class`, `Ho.class`, … — tự lấy tên bảng từ `@Table(name = "...")` qua `BangEntity`, không lặp enum/map thủ công) và đúng mức đọc/ghi (`HanhDongDb`).
- **Khai báo phân quyền an toàn lúc biên dịch bằng `@YeuCauQuyen`** (`@YeuCauQuyen(ghi = CanHo.class)`, `@YeuCauQuyen(xuat = {LanNop.class, DongGop.class})`, …) — không viết chuỗi `"can_ho:w"` rời rạc trong `@PreAuthorize`.
- **Luôn tạo backup snapshot trước khi sửa code lớn** (tag `backup/<mô-tả>-<timestamp>` chụp toàn bộ trạng thái hiện tại trước khi thay đổi).
- **Không hardcode tên hàm ngoại lệ bằng chuỗi** trong `BaoVeTruyCapDbAspect`. Mọi hàm hạ tầng cần đọc nội bộ phải gắn `@DocHeThong` (chỉ mở quyền đọc `!laGhi`, tuyệt đối không cho ghi).
- **Không tạo cửa sau bỏ qua quyền** (như `ghiNoiBo`). Thao tác cá nhân tự kiểm danh tính `auth.getName()` ngay tại `docCaNhan` / `ghiCaNhan` để chống IDOR.
- **Khóa cứng quản trị tối cao:** Vai trò `QUAN_TRI` và tài khoản `admin` gốc luôn giữ `*:rwe`, không thể sửa quyền, hạ vai trò hoặc khóa.
- **Thống nhất quyền xuất file (`:e`):** Mọi endpoint xuất Excel (`/xuat`) bắt buộc có `@PreAuthorize` đòi quyền `:e` tương ứng, chặn vai trò `CHI_XEM` (`403`).

## 2. Hiệu năng RAM, Truy vấn & Streaming
- **Cấm `findAll()`** trong code chính. Luôn dùng `WHERE`, `COUNT(*)`, `existsBy...`, phân trang (`size <= 200`) hoặc **Keyset Pagination (`id > :sauId`)**.
- **CQRS Read bằng DTO Projection (`SELECT new ...`)** cho toàn bộ API đọc nặng — không nạp JPA Entity vào Hibernate Session khi chỉ đọc.
- **Giữ `spring.jpa.open-in-view=false`** và mọi `@ManyToOne` dùng `FetchType.LAZY`; hàm trả Entity ra Controller bắt buộc có `@EntityGraph` / `JOIN FETCH`.
- **Không bao giờ giữ dữ liệu xuất gửi cho client trên RAM quá lâu:** Xuất Excel/file lớn bắt buộc **ghi thẳng từng dòng** ra `OutputStream` (`XuatExcel.ghiStream`, $O(1)$ RAM) kết hợp Keyset Pagination — không gom `List<List<Object>>`, `StringBuilder` toàn bảng hay `ByteArrayOutputStream`.
- **Xuất Excel qua `ExcelHttp.ghi`:** đọc CSDL ghi ra tệp tạm trước, đóng giao dịch rồi mới gửi. Mạng chậm không giữ kết nối CSDL, lỗi khi đang đọc luôn trả JSON đúng mã. Tệp tạm có dữ liệu cá nhân nên phải xóa ngay sau khi gửi. Dữ liệu nhiều lô phải duyệt trong một giao dịch `REPEATABLE_READ` (`duyet`, `duyetDot`, `duyetCongNo`). Giao diện vẫn kiểm tra bản ghi kết thúc ZIP phòng khi rớt mạng.
- **Xử lý lô lớn ($O(200)$ RAM):** Lập kỳ thu duyệt theo lô 200 hộ, dùng batch insert trong cùng transaction và `flush()` + `entityManager.clear()` cuối mỗi lô.

## 3. Cache & Chống bão Cache
- **Phân biệt rõ 2 loại cache:**
  - *Cache metadata bất biến theo mã nguồn* (`boNhoLaGhi`, `boNhoBang`, `static final Pattern`…): giữ **vĩnh viễn theo vòng đời JVM**, không TTL, không evict (chỉ giải phóng khi tắt hệ thống để cập nhật).
  - *Cache dữ liệu nghiệp vụ đọc* (`TAI_KHOAN_AUTH`, `TONG_QUAN`): có **2 mức hết hạn** (Hard Write TTL + Jitter chống Avalanche & Idle Access TTL), bật **`@Cacheable(sync = true)`** chống Cache Stampede, và chỉ xóa tự động qua AOP **`afterCommit`** theo đúng mục bị đổi (*what-changed / key-level*).
- **Xóa cache khi đang nạp:** Caffeine bỏ qua mục đang nạp dở khi xóa tất cả. Cache đếm số lần xóa (`dotXoa`); nạp xong mà số này đã đổi thì bỏ giá trị vừa nạp.
- **Tuyệt đối không dùng Write-Behind** (ghi trên Caffeine/Redis rồi flush định kỳ) cho dữ liệu tài chính/nghiệp vụ — mọi lệnh ghi phải commit trực tiếp vào CSDL để đảm bảo ACID.
- **Cụm nhiều máy chủ (`BLUEMOON_REDIS_ENABLED=true`):** Dùng Cache 2 tầng **L1 Caffeine (TTL ngắn) + L2 Redis (TTL dài)** kèm Redis Pub/Sub đồng bộ xóa L1 ngay lập tức.

## 4. Đồng thời, Idempotency & Chứng từ tài chính
- **Idempotency (`maPhien`) luôn phải khớp ngữ cảnh:** Khi tìm thấy `maPhien` đã lưu, bắt buộc đối chiếu khớp đầy đủ (`khoanPhaiThuId` / `dotId` + `hoId`, `soTien`, người nộp, ghi chú, người thu). Khớp mới trả `ghiTrung = true`; lệch trả **`409 Conflict`**.
- **Chứng từ tài chính phải bất biến (Snapshot):** Mọi thông tin in trên biên lai (`chuHo`, `tenNguoiThu`, `soTien`, `donGia`, `dienTich`) phải chụp cứng tại thời điểm phát sinh — không `JOIN` sống về bảng danh mục có thể bị sửa sau này.
- **Tranh chấp DB không được lọt ra 500:** Khóa bi quan (`@Lock(PESSIMISTIC_WRITE)`) kèm `lock.timeout = 3000ms` và `@Version phienBan`; mọi xung đột khóa hoặc trùng `UNIQUE` đồng thời (`SQLState 23505` / MySQL `1062`) phải trả **`409 Conflict`**.
- **Chốt sổ và ghi tiền**. `chotKy` khóa kỳ rồi khóa mọi khoản phải thu của kỳ. Giao dịch thu tiền mới dùng `READ_COMMITTED`, khóa khoản trước khi đọc cờ chốt từ CSDL. Khi tham gia giao dịch ngoài với `REPEATABLE_READ` hoặc cao hơn, gateway khóa đọc kỳ trước khi khóa khoản. Cả hai đường lập lại dùng `DbGateway.khoaDeGhi` để làm mới kỳ nếu đã đọc trước đó.
- **Quyền sửa phiếu**. Backend trả `coTheSuaHuy` và `lyDoKhongSuaHuy` theo cùng quy tắc được kiểm tra lại khi ghi. Giao diện dùng `coTheNop` cho khoản phải thu và không tự tính ngày lập phiếu.
- **Điều chỉnh phiếu giữ ngày thu và người thu gốc** (`LanNop.thayThe`), để doanh thu không nhảy sang tháng sửa phiếu. Người sửa và lúc sửa nằm ở phần hủy của phiếu gốc và nhật ký.
- **Không khóa rộng 1 dòng nóng không cần thiết:** Khi ràng buộc `UNIQUE(ma_phien)` đã đủ chống ghi trùng (như `DongGopService.ghi`), dùng `DbGateway.ghiNguyenTu` + bắt `DataIntegrityViolationException` thay vì khóa cả dòng cha `dot_dong_gop`.

### Đồng thời theo lý thuyết Hệ điều hành
1. **Miền găng (chống race):** khóa trước, đọc điều kiện sau, rồi mới ghi. Dòng cần khóa là dòng mà quyết định dựa vào. Race không báo lỗi nên không thể trông chờ rollback, bắt buộc phải ngăn từ đầu.
2. **Mức cô lập:** mặc định `READ_COMMITTED` cho mọi giao dịch ghi (`application.properties`), để đọc được dữ liệu mới nhất sau khi chờ khóa. `REPEATABLE_READ` chỉ dành cho báo cáo `readOnly = true`.
3. **Thứ tự khóa**. Lập kỳ khóa khoản thu rồi khóa kỳ. Chốt sổ khóa kỳ rồi khóa khoản phải thu. Hủy và sửa khóa phiếu trước, sau đó dùng `khoaDeThu` theo mức cô lập ở trên. Khi khóa nhiều dòng cùng bảng, dùng ID tăng dần.
4. **Giữ tài nguyên ít nhất:** truy vấn có `@Lock` không dùng hàm (`lower`) hay `like` trên cột; tìm ID trước rồi khóa theo khóa chính.
5. **Phát hiện và phục hồi**. Khi CSDL báo deadlock và rollback, `ThuLaiKhiDeadlockAspect` chỉ chạy lại thao tác ghi ngoài cùng có khai báo bảng, tối đa 3 lần tính cả lần đầu. Bỏ qua giao dịch chỉ đọc, xuất báo cáo và lỗi hết giờ chờ khóa. Không tự chạy lại callback đã ghi dữ liệu ra HTTP.
6. **Đổi cách xử lý theo tần suất:** `DieuTietDeadlock` đếm deadlock riêng từng bảng. Điểm = 0,5 × (số trong 1 giờ) + 0,3 × (số trong 12 giờ ÷ 12) + 0,2 × (số trong 24 giờ ÷ 24). Từ 3 điểm thì các thao tác ghi bảng đó xếp hàng trước khi mở giao dịch; dưới 1 điểm thì trở lại chạy song song. Lấy bảng ghi từ `@YeuCauQuyen` qua `ghi` và `ghiXuat`. Với thao tác cá nhân hoặc ghi nhật ký dùng cơ chế riêng, đánh dấu `@BangGhiBoSung` trên phương thức ghi. Annotation này chỉ phục vụ điều tiết và thử lại. Quyền truy cập vẫn do DbGateway kiểm tra.

`QuyTacDongThoiTest` và `DieuTietDeadlockTest` kiểm tra giới hạn thử lại, mức cô lập và hàng đợi. `HoiQuyThuPhiTest` và `ExcelHttpTest` kiểm tra xuất nhiều lô và lỗi khi đang đọc dữ liệu.

## 5. Validation, Xử lý lỗi & Dữ liệu lịch sử
- **1 nguồn chuẩn duy nhất (Single Source of Truth):**
  - Mọi cột `VARCHAR(N)` / `DECIMAL(p,s)` trong Flyway phải có annotation `@ToiDaTrim(entity = ..., field = ...)` / `@Digits` / `@SoDienThoaiHopLe` / `@NgayHopLe` trên **100% các Form/Request DTO** và gọi `KiemTra.tu(form, ...)` — không viết tay rải rác, không chừa bất kỳ form nào.
  - Biên cho phép lúc **ghi** phải $\le$ biên mà các hàm **đọc/in** (`SoTien.bangChu`) xử lý được.
  - Quy tắc tiền nằm gọn trong một dòng thì thêm `CHECK` ở Flyway làm lớp chặn cuối (`ck_phai_thu_so_da_thu`: số đã thu từ 0 đến số phải thu). Java vẫn kiểm tra trước để báo lỗi dễ hiểu; quy tắc liên quan nhiều bảng thì dùng khóa.
  - Luôn tái sử dụng helper có sẵn (`MaGiaoDich`, `KiemTra`), không tự nối chuỗi lại.
- **`@RestControllerAdvice` toàn cục (không giới hạn `basePackages`):** Đảm bảo cả lỗi 404/405 ở tầng routing lẫn 400/409/500 đều trả JSON chuẩn `{"thongBao": ...}`.
- **Dữ liệu lịch sử & ngày hiệu lực:** Khi `JOIN` bảng lịch sử có thời hạn cho thực thể đổi được chủ sở hữu (`nhan_khau` đổi `ho`), luôn kèm đủ khóa ngữ cảnh (`t.ho.id = h.id` và trạng thái dừng). Nếu thao tác đổi trạng thái tức thì (`chuyenDi`/`chuyenDen`), phải chặn ngày hiệu lực ở tương lai.

## 6. Giao diện React & Kiểm thử
- **Không dùng `<select>` tĩnh cho danh sách đã phân trang ở Backend:** Mọi ô chọn thực thể lớn (`ho`, `can_ho`, `nhan_khau`) phải dùng tìm kiếm (`?q=...`) + phân trang.
- **Reset state con ngay khi đổi thực thể cha:** Khi đổi `hoId` / `dotId`, lập tức reset form con, sinh `maPhien` mới, xóa thông báo lỗi cũ, khóa nút khi đang lưu (`saving`) và dùng `AbortController` hủy request cũ.
- **Test phải chạy đúng đường code thật:** Không giữ service/hàm chết chỉ để test gọi; mọi API đều cần test HTTP qua JWT + phân quyền + trường hợp âm tính (400, 403, 404, 409) song song với test nghiệp vụ.

## 7. Cấu trúc mã nguồn & Thứ tự đọc theo chiều phụ thuộc
Giữ tên package chuẩn Java (không gắn tiền tố số). Khi đọc hoặc mở rộng code, đi theo thứ tự từ gốc → ngọn:

1. **`chung/`** (+ `chung/rangbuoc/`): Tầng nền **0 phụ thuộc** — helper chuẩn hóa (`KiemTra`, `SoTien`, `MaGiaoDich`, `XuatExcel`), exception, custom validation annotation.
2. **`cauhinh/`**: Hạ tầng hệ thống chia 3 nhóm con (`ThoiGianConfig` ở gốc):
   - `cauhinh/db/`: `BangEntity`, `HanhDongDb`, `DbGateway`, `DocHeThong`, `BaoVeTruyCapDbAspect`.
   - `cauhinh/baomat/`: `SecurityConfig`, `JwtService`, `JwtAuthFilter`, `BoKiemTraQuyen`, `QuyenChuoi`.
   - `cauhinh/cache/`: `CacheConfig`, `RedisCacheConfig`, `TuDongXoaCacheAspect`.
3. **`taikhoan/`** & **`cudan/`**: Các domain lõi (cùng bậc, mỗi domain gồm `entity/` → `dto/` → `repo/` → `gateway/` → `service/`).
4. **`thuphi/`**: Domain nghiệp vụ thu phí (phụ thuộc vào `cudan` và `taikhoan`, gồm `entity/` → `dto/` → `repo/` → `gateway/` → `service/`).
5. **`api/`**: REST Controllers chia theo mảng (`ApiExceptionHandler`, `HeThongApiController`, `TongQuanCacheService` ở gốc):
   - `api/cudan/`, `api/thuphi/`, `api/taikhoan/`, `api/live/` (SSE + Redis Pub/Sub).
6. **`khoitao/`**: `DuLieuMau` (seed dữ liệu mẫu lúc khởi động, nằm ở tầng ngoài cùng để không tạo vòng lặp với `chung/`).

Trong mỗi domain (`cudan/`, `taikhoan/`, `thuphi/`), 5 tầng con phụ thuộc **1 chiều**:
`entity/` → `dto/` → `repo/` → `gateway/` → `service/` (không để wildcard import dư kéo ngược chiều).
