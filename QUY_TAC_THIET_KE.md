# Quy tắc thiết kế & phát triển — BlueMoon

Tài liệu ghi lại các quy tắc kỹ thuật cốt lõi được rút ra trong quá trình phát triển và rà soát dự án BlueMoon. Mọi thay đổi mới đều phải tuân thủ các quy tắc dưới đây.

---

## 1. Truy cập CSDL, Phân quyền & Chống đi lách
- **Mỗi tầng chỉ thấy một hộp đen là tầng ngay dưới:** controller → service → `DbGateway` → repository. Controller nhận request và định dạng response. Service chỉ có nghiệp vụ, hỏi `db` bằng `record` chỉ chứa dữ liệu (`CauHoi`, `Lenh`), không nhắc tới repository, JPA, JDBC hay HTTP. Không tạo lớp gateway riêng cho từng bảng. `KienTrucTest` chặn.
- **Câu hỏi nối với repository bằng `@TraLoi`.** `DanhBaTruyVan` lập bảng nối lúc khởi động và dừng ứng dụng nếu câu hỏi thiếu người trả lời, có hai người trả lời, lệch kiểu, hoặc `CauHoi` mà lại ghi. Thêm bảng mới không phải sửa `DbGateway`.
- **Mọi kiểm tra là annotation**, service không gọi bước kiểm tra nào và không ném `NghiepVuException` (`KienTrucTest` chặn). Dữ liệu gửi lên: annotation trên form, `KiemTraNhapLieuAspect` chạy sau kiểm quyền, trước giao dịch.
- **Luật cần dữ liệu trong CSDL** viết bằng `@Luat` trong lớp `Luat…`, gắn vào hàm bằng `@TheoLuat`. Kiểm trước khi khóa là race, nên `ChayLuatAspect` không tự chạy luật: nó chỉ ghi lại luật đang chờ, `DbGateway.lay` xét khi đã khóa xong, và mọi lệnh ghi bị từ chối nếu luật chưa xét. Sai cấu hình (thiếu tham số, sai kiểu trả về) thì ứng dụng không khởi động. Entity vẫn tự bảo vệ thao tác của nó (`p.nopThem`, `ky.chot`).
- **`DbGateway` là nơi duy nhất lo quyền, khóa và mức cô lập.** Đổi cách kiểm tra quyền hay cách khóa thì sửa ở `cauhinh/db/`, không sửa service. Deadlock do `ThuLaiKhiDeadlockAspect` tự chạy lại. Service chỉ nói cần sửa dòng nào (`canSua`) và chỉ dựa vào dòng nào (`canDua`), trong một lần `db.lay(...)`. Dòng cha cần khóa kèm khai báo một lần ở Entity bằng `@KhoaCung`, `DbGateway` tự lo.
- Các truy vấn hạ tầng được gọi trong phạm vi `@DocHeThong`. Repository JDBC phải khai báo `@BangJdbc` để kiểm tra đúng bảng và quyền ghi. `DbGateway.themNhatKy` chỉ thêm một bản ghi gắn với phiên và giao dịch hiện tại.
- `KienTrucTest` dùng `jdeps` trong JDK để rà chiều phụ thuộc khi chạy test.
- Người viết nghiệp vụ chỉ cần đọc `CLAUDE.md` và `docs/ham/<module>.md`: tên hàm kèm điều hàm bảo đảm. `HamTaiLieuTest` đỏ khi tài liệu nhắc hàm không có trong code, hoặc khi hàm ghi mới của service chưa có trong tài liệu.
- Lệnh update hàng loạt (`@Modifying`) không đặt `clearAutomatically`: Hibernate quên các entity đang sửa, thay đổi sau đó mất mà không báo lỗi.
- **Mọi lệnh truy cập DB nghiệp vụ phải đi qua `DbGateway`** (`db.hoi`, `db.tim`, `db.them`, `db.chay`, `db.lay`, `db.layDeSua`, `db.hoiCaNhan`, `db.layCaNhanDeSua`) đúng Entity (`CanHo.class`, `Ho.class`, … — tự lấy tên bảng từ `@Table(name = "...")` qua `BangEntity`, không lặp enum/map thủ công) và đúng mức đọc/ghi (`HanhDongDb`).
- **Khai báo phân quyền an toàn lúc biên dịch bằng `@YeuCauQuyen`** (`@YeuCauQuyen(ghi = CanHo.class)`, `@YeuCauQuyen(xuat = {LanNop.class, DongGop.class})`, …) — không viết chuỗi `"can_ho:w"` rời rạc trong `@PreAuthorize`.
- **Luôn tạo backup snapshot trước khi sửa code lớn** (tag `backup/<mô-tả>-<timestamp>` chụp toàn bộ trạng thái hiện tại trước khi thay đổi).
- **Không hardcode tên hàm ngoại lệ bằng chuỗi** trong `BaoVeTruyCapDbAspect`. Mọi hàm hạ tầng cần đọc nội bộ phải gắn `@DocHeThong` (chỉ mở quyền đọc `!laGhi`, tuyệt đối không cho ghi).
- **Không rõ ai đang hỏi thì từ chối:** `DbGateway` chặn cả khách chưa đăng nhập lẫn luồng không mang theo phiên. Việc chạy lúc khởi động khai đúng quyền nó cần bằng `PhienHeThong.chay("tai_khoan:rw", ...)`; hàm này không dùng được khi đang phục vụ một yêu cầu.
- **Không tạo cửa sau bỏ qua quyền** (như `ghiNoiBo`). Thao tác cá nhân tự kiểm danh tính `auth.getName()` ngay tại `hoiCaNhan` / `layCaNhanDeSua` để chống IDOR.
- **Khóa cứng quản trị tối cao:** Vai trò `QUAN_TRI` và tài khoản `admin` gốc luôn giữ `*:rwe`, không thể sửa quyền, hạ vai trò hoặc khóa.
- **Thống nhất quyền xuất file (`:e`):** Mọi endpoint xuất Excel (`/xuat`) bắt buộc có `@PreAuthorize` đòi quyền `:e` tương ứng, chặn vai trò `CHI_XEM` (`403`).

## 2. Hiệu năng RAM, Truy vấn & Streaming
- **Cấm `findAll()`** trong code chính. Luôn dùng `WHERE`, `COUNT(*)`, `existsBy...`, phân trang (`size <= 200`) hoặc **Keyset Pagination (`id > :sauId`)**.
- **Danh sách nhiều bảng, sắp theo thời gian: lấy một trang trước rồi mới nối** (mẫu: `LanNopRepository.lichSuDto`). Nối trước thì MySQL đọc và sắp xếp cả bảng cho mỗi lần mở trang. Câu con phải có `limit`; câu con `group by` làm H2 chạy lại nó cho từng dòng. `HieuNangThucTeTest` tự xét mọi địa chỉ có tham số `size`.
- **CQRS Read bằng DTO Projection (`SELECT new ...`)** cho toàn bộ API đọc nặng — không nạp JPA Entity vào Hibernate Session khi chỉ đọc.
- **Giữ `spring.jpa.open-in-view=false`** và mọi `@ManyToOne` dùng `FetchType.LAZY`; hàm trả Entity ra Controller bắt buộc có `@EntityGraph` / `JOIN FETCH`.
- **Không bao giờ giữ dữ liệu xuất gửi cho client trên RAM quá lâu:** Xuất Excel/file lớn bắt buộc **ghi thẳng từng dòng** ra `OutputStream` (`XuatExcel.ghiStream`, $O(1)$ RAM) kết hợp Keyset Pagination — không gom `List<List<Object>>`, `StringBuilder` toàn bảng hay `ByteArrayOutputStream`.
- **Xuất Excel qua `ExcelHttp.ghi`:** đọc CSDL ghi ra tệp tạm trước, đóng giao dịch rồi mới gửi. Mạng chậm không giữ kết nối CSDL, lỗi khi đang đọc luôn trả JSON đúng mã. Tệp tạm có dữ liệu cá nhân nên phải xóa ngay sau khi gửi. Dữ liệu nhiều lô phải duyệt trong một giao dịch `REPEATABLE_READ` (`duyet`, `duyetDot`, `duyetCongNo`). Giao diện vẫn kiểm tra bản ghi kết thúc ZIP phòng khi rớt mạng.
- **Xử lý lô lớn ($O(200)$ RAM):** Lập kỳ thu duyệt theo lô 200 hộ, dùng batch insert trong cùng transaction và `flush()` + `entityManager.clear()` cuối mỗi lô.

## 3. Cache & Chống bão Cache
- **Phân biệt rõ 2 loại cache:**
  - *Cache metadata bất biến theo mã nguồn* (`boNhoLaGhi`, `boNhoBang`, `static final Pattern`…): giữ **vĩnh viễn theo vòng đời JVM**, không TTL, không evict (chỉ giải phóng khi tắt hệ thống để cập nhật).
  - *Cache dữ liệu nghiệp vụ đọc* (`TAI_KHOAN_AUTH`, `TONG_QUAN`): có **2 mức hết hạn** (Hard Write TTL + Jitter chống Avalanche & Idle Access TTL), bật **`@Cacheable(sync = true)`** chống Cache Stampede, và chỉ xóa tự động qua AOP **`afterCommit`** theo đúng mục bị đổi (*what-changed / key-level*).
- **Chốt cache (`ChotCache`):** CSDL đọc nhầm thì rollback được, thứ lấy từ cache đã gửi đi thì không, nên cache phải chặn trước:
  - Dòng vừa được giữ để ghi là mục liên quan bị bỏ qua cho tới khi giao dịch xong hẳn. Ai cần thì đọc CSDL, không ai phải chờ. Rollback thì mở lại bản cũ, còn lại thì xóa rồi mới mở.
  - Bị gọi từ trong một giao dịch khác thì đọc nhưng không cất: có thể là bản chụp cũ hoặc thứ sắp bị rollback.
  - Đang nạp mà có người ghi thì dùng một lần rồi bỏ.
  - Câu SQL đọc bảng nào được nghe tự động (`BangDaDoc`). Có bảng không khai trong `xoaKhi` thì không cất và ghi log lỗi; `QuanHeCacheTest` thử mọi hàm `@Cacheable`.
  - Chỉ chặn tức thì trên máy đang ghi. Máy khác trong cụm biết sau khi Redis báo.
- **Tuyệt đối không dùng Write-Behind** (ghi trên Caffeine/Redis rồi flush định kỳ) cho dữ liệu tài chính/nghiệp vụ — mọi lệnh ghi phải commit trực tiếp vào CSDL để đảm bảo ACID.
- **Cụm nhiều máy chủ (`BLUEMOON_REDIS_ENABLED=true`):** Dùng Cache 2 tầng **L1 Caffeine (TTL ngắn) + L2 Redis (TTL dài)** kèm Redis Pub/Sub đồng bộ xóa L1 ngay lập tức.
  - Khóa trong RAM chỉ có tác dụng trong một máy. Để máy khác không cất lại giá trị cũ, mỗi mục trên Redis nằm trong một **đợt** (`DotChung`). Xóa là đổi mã đợt; máy đọc CSDL từ trước đó sẽ cất vào đợt cũ, nơi không ai đọc nữa.
  - Redis lỗi lúc xóa thì máy đó gửi lại tới khi được, và trong lúc còn nợ thì không đọc Redis. Máy nào nghe lại được kênh sau khi đứt kết nối thì bỏ hết L1, vì tin gửi trong lúc đứt đã mất.
  - **Không chắc còn nghe được lệnh xóa thì không tin L1** (`NhipNghe`): mỗi giây máy tự gửi một nhịp qua kênh xóa, quá 3 giây không nghe lại được thì đọc thẳng CSDL. Mất Redis nên chỉ chậm hơn, không trả quyền cũ. Ngoại lệ còn lại: máy đang ghi mất Redis mà máy kia vẫn nghe được, lúc đó máy kia chờ L1 hết hạn (tối đa khoảng 45 giây).
  - Lệnh Redis phải báo lỗi ngay khi đứt kết nối, không được chờ (`RedisConfig`). Thử với Redis thật bằng `mvn test -Dbluemoon.redis.enabled=true -Dspring.data.redis.port=...`; `MatRedisThatTest` cắt đường mạng ở giữa.
  - Luôn dùng `@Cacheable(sync = true)`. Không có `sync` thì cache không biết giá trị được đọc từ lúc nào nên không chống được.

## 4. Đồng thời, Idempotency & Chứng từ tài chính
- **Idempotency (`maPhien`) luôn phải khớp ngữ cảnh:** Khi tìm thấy `maPhien` đã lưu, bắt buộc đối chiếu khớp đầy đủ (`khoanPhaiThuId` / `dotId` + `hoId`, `soTien`, người nộp, ghi chú, người thu). Khớp mới trả `ghiTrung = true`; lệch trả **`409 Conflict`**.
- **Chứng từ tài chính phải bất biến (Snapshot):** Mọi thông tin in trên biên lai (`chuHo`, `tenNguoiThu`, `soTien`, `donGia`, `dienTich`) phải chụp cứng tại thời điểm phát sinh — không `JOIN` sống về bảng danh mục có thể bị sửa sau này.
- **Tranh chấp DB không được lọt ra 500:** Khóa bi quan (`@Lock(PESSIMISTIC_WRITE)`) kèm `lock.timeout = 3000ms` và `@Version phienBan`; mọi xung đột khóa hoặc trùng `UNIQUE` đồng thời (`SQLState 23505` / MySQL `1062`) phải trả **`409 Conflict`**.
- **Chốt sổ và ghi tiền**. `chotKy` khóa kỳ rồi khóa mọi khoản phải thu của kỳ. Giao dịch thu tiền mới dùng `READ_COMMITTED`, khóa khoản trước khi đọc cờ chốt từ CSDL. Khi tham gia giao dịch ngoài với `REPEATABLE_READ` hoặc cao hơn, `DbGateway` khóa đọc kỳ trước khi khóa khoản. Service không phải chọn, vì `KhoanPhaiThu.kyThu` đã khai báo `@KhoaCung`. Cả hai đường lập lại lấy kỳ qua `DbGateway` để có dữ liệu mới nhất.
- **Quyền sửa phiếu**. Backend trả `coTheSuaHuy` và `lyDoKhongSuaHuy` theo cùng quy tắc được kiểm tra lại khi ghi. Giao diện dùng `coTheNop` cho khoản phải thu và không tự tính ngày lập phiếu.
- **Điều chỉnh phiếu giữ ngày thu và người thu gốc** (`LanNop.thayThe`), để doanh thu không nhảy sang tháng sửa phiếu. Người sửa và lúc sửa nằm ở phần hủy của phiếu gốc và nhật ký.
- **Không khóa rộng 1 dòng nóng không cần thiết:** Khi ràng buộc `UNIQUE(ma_phien)` đã đủ chống ghi trùng (như `DongGopService.ghi`), không khóa ghi dòng cha `dot_dong_gop`: người thua tự chạy lại và nhận phiếu đã lưu; chỉ `canDua` đợt và hộ, nên nhiều người vẫn ghi cùng lúc được.

### Đồng thời theo lý thuyết Hệ điều hành
1. **Miền găng (chống race):** khóa trước, đọc điều kiện sau, rồi mới ghi. Dòng cần khóa là dòng mà quyết định dựa vào. Race không báo lỗi nên không thể trông chờ rollback, bắt buộc phải ngăn từ đầu.
2. **Mức cô lập:** mặc định `READ_COMMITTED` cho mọi giao dịch ghi (`application.properties`), để đọc được dữ liệu mới nhất sau khi chờ khóa. `REPEATABLE_READ` chỉ dành cho báo cáo `readOnly = true`.
3. **Chống chờ vòng: một yêu cầu, một thứ tự.** Service khai báo mọi dòng cần dùng trong một lần `db.lay(canSua(...), canDua(...))`, viết thứ tự nào cũng được. `DbGateway` thêm dòng cha, bỏ dòng trùng, sắp theo `ThuTuKhoa` (bảng, rồi ID) rồi mới khóa.
   - Thứ tự bảng tính một lần lúc khởi động từ các quan hệ `@ManyToOne(optional = false)`, cha trước con sau. Cùng bậc thì theo tên từ Z về A, nên `ky_thu` đứng trước `ho`.
   - Mỗi thao tác chỉ xin mỗi bảng một lần, và chỉ được xin tiếp bảng đứng sau. Sai thì ném lỗi ngay, cả khi chạy thật, dù lúc đó chỉ có một người dùng.
   - Phải đọc mới biết cần dòng nào (mọi người trong hộ) thì truyền câu hỏi thay cho ID: `canSua(NhanKhau.class, NhanKhauCuaHo.dangO(hoId))`. Câu hỏi chỉ chạy sau khi các bảng đứng trước đã khóa, nên danh sách không đổi nữa. Nhóm lớn chỉ cần chờ, không cần nạp thì dùng `khoaHet`.
   - **Khóa ngầm qua khóa ngoại:** MySQL tự khóa đọc dòng cha khi INSERT hoặc đổi khóa ngoại. Mọi dòng mà bản ghi mới trỏ tới phải nằm trong `db.lay(...)`; `ChanSuaChuaKhoa` báo nếu thiếu. Lớp này cũng chặn sửa entity chỉ lấy ra để đọc. Lệnh JDBC hàng loạt không đi qua Hibernate nên phải tự giữ dòng cha.
   - `@KhoaCung` trên quan hệ: lấy dòng con thì `DbGateway` lo luôn dòng cha. Chỉ gắn khi quyết định dựa vào cha, và quan hệ phải `updatable = false`. Đừng gắn tràn lan: gắn `khoan_thu` vào `ky_thu` chẳng hạn thì sửa đơn giá phải chờ mọi lần nộp tiền. `NhanKhau.ho` đổi được khi chuyển hộ nên không gắn.
   - Hủy kỳ luôn dùng `canSua` cha và `khoaHet` các dòng con. Chốt sổ qua `db.layDeChot` dùng giao thức cố định cho toàn cụm, xem cách chuyển bên dưới.
   - Thêm người, ghi tạm trú, đóng góp, người thường chuyển đi: `canDua` hộ. Đổi chủ, tách, đóng hộ, chủ hộ chuyển đi: `canSua` hộ ngay từ đầu. Lập kỳ khóa đọc từng lô hộ tới hết giao dịch, để hộ không bị đóng khi đang tính phí.
   - **Ràng buộc nằm ở bảng khác** (còn nợ thì không đóng hộ): không ai phải khai hay nhớ khóa. `KiemTraCuoi` tự lo cho mọi thao tác ghi, kể cả nghiệp vụ thêm sau này:
     - *Biết đã đọc gì:* mọi câu hỏi qua `DbGateway`, mọi dòng Hibernate nạp (kể cả đi theo quan hệ), và mọi câu SQL đi qua `DataSource`.
     - *Trước lệnh ghi đầu tiên:* khóa đọc các dòng đã đọc mà chưa giữ (quá 500 dòng thì giữ cổng của bảng cho rẻ), giữ **riêng** cổng của các bảng đã hỏi, rồi so và hỏi lại. Khác lần trước thì ném `XungDotException`, rollback và chạy lại như deadlock.
     - *Trước khi commit:* giữ **chung** cổng của các bảng đã ghi. Các bên chỉ ghi không cản nhau. Cổng là một dòng trong bảng `cong_ghi`; bảng mới tự có dòng khi khởi động. H2 không có khóa đọc nên các bên phải lần lượt.
     - *Hỏi sau khi đã ghi* để trả kết quả cho màn hình thì không giữ gì. Nếu sau đó còn ghi tiếp thì hàm phải chạy lại một lần, và từ đó giữ cổng ngay từ đầu.
     - `KinhNghiem` nhớ từng hàm đọc những bảng nào mà không giữ, và bảng nào đang hay làm ai đó hỏng. Gặp cả hai thì `db.lay` khóa sẵn dòng cha đó, đúng thứ tự, cho tới khi yên 10 phút. Bảng hay hỏng là chung cho mọi hàm, để bên luôn thắng cũng đổi thứ tự khóa. Chưa học được gì thì vẫn đúng, chỉ có thể phải chạy lại.
     - `@KhongCanHoiLai("lý do")` trên câu hỏi chỉ để chạy nhanh hơn, và chỉ dùng khi đã có UNIQUE hoặc dòng khác bảo đảm. Quên khai thì chậm chứ không sai. Chỉ miễn việc hỏi lại: dòng nạp lên mà chưa khóa thật vẫn bị so.
     - Bị chen ngang thì lần chạy lại giữ cổng của những bảng đã gây xung đột ngay từ lần đọc đầu; lần cuối thì giữ cổng của mọi bảng hàm đó đọc mà không khóa. Nhờ vậy thao tác dài như lập kỳ không thua mãi.
     - Câu có `@Lock` không được `join fetch` hay `@EntityGraph`: MySQL chỉ khóa bảng chính nhưng Hibernate vẫn tưởng đã khóa cả hai. Ứng dụng từ chối khởi động nếu gặp.
     - Thao tác duyệt nhiều dòng thì đọc hết rồi mới ghi. Đọc xen với ghi làm khoảng dễ bị chen ngang dài bằng cả thao tác.
     - Không giữ những gì chỉ dẫn tới quyết định *không ghi*: thao tác đọc rồi thôi thì kết quả đúng ở thời điểm đọc, không chắc còn đúng lúc commit.
     - Không thấy được: cache, và dữ liệu đọc ở giao dịch khác. Mọi máy trong cụm phải cùng chạy bản có cơ chế này.
4. **Giữ tài nguyên ít nhất:** truy vấn có `@Lock` không dùng hàm (`lower`) hay `like` trên cột; tìm ID trước rồi khóa theo khóa chính. Khóa một dòng luôn qua `DbGateway`; repository chỉ giữ truy vấn khóa cả nhóm dòng, và chỉ chứa câu lệnh CSDL, không có logic.
5. **Phát hiện và phục hồi**. Khi CSDL báo deadlock và rollback, `ThuLaiKhiDeadlockAspect` chỉ chạy lại thao tác ghi ngoài cùng có khai báo bảng, tối đa 3 lần tính cả lần đầu. Bỏ qua giao dịch chỉ đọc, xuất báo cáo và lỗi hết giờ chờ khóa. Không tự chạy lại callback đã ghi dữ liệu ra HTTP.
6. **Điều tiết trước khi mở giao dịch**. Với `@DieuTietTheo`, dùng tên bảng và ID đầu vào làm khóa hàng đợi. Nộp tiền và sửa khoản dùng ID khoản, hủy và sửa phiếu dùng ID phiếu, thao tác trên hộ dùng ID hộ. Hai ID khác nhau vẫn có thể đụng cùng dữ liệu nên mọi đường ghi vẫn cần khóa CSDL.
   - Khi khởi động, `KeHoachTranhChap` kiểm tra getter và tính số dòng theo các quan hệ `@KhoaCung`. Khi chạy, lấy thêm số dòng xin khóa thực tế qua `DbGateway.lay`. Đây là ước lượng chi phí, không bao gồm các khóa ngầm của CSDL.
   - Mỗi máy giữ tối đa 8.192 lịch sử, bỏ sau 10 phút không dùng. Mỗi ID có cửa sổ 64 lần thử thành công, deadlock hoặc timeout khóa. Lỗi nghiệp vụ không vào mẫu. Bật xếp hàng khi có ít nhất hai xung đột và tỷ lệ từ 1/8. Ưu tiên dương làm ngưỡng giảm một nửa. Từ 3 dòng thì chia ngưỡng cho 1,5, trên 500 dòng thì chia cho 2 thay vì 1,5. Tắt khi tỷ lệ xuống dưới nửa ngưỡng bật. Đây là tham số ban đầu cần hiệu chỉnh theo tải thực.
   - Retry theo ID vào hàng ngay. Sau deadlock, nếu kế hoạch có đúng một cha đọc và tối đa hai dòng ghi, lần trước xin không quá ba dòng, lấy thêm khóa đọc cha theo thứ tự chuẩn. Không tự phát lại thao tác bị timeout, vi phạm nghiệp vụ hoặc chưa biết kết quả commit.
   - **Khi thiếu ID hoặc không có khai báo**, `DieuTietDeadlock` đếm deadlock riêng từng bảng. Điểm = 0,5 × (số trong 1 giờ) + 0,3 × (số trong 12 giờ ÷ 12) + 0,2 × (số trong 24 giờ ÷ 24). Từ 3 điểm thì các thao tác ghi bảng đó xếp hàng trước khi mở giao dịch; dưới 1 điểm thì trở lại chạy song song. Lấy bảng ghi từ `@YeuCauQuyen` qua `ghi` và `ghiXuat`. Với thao tác cá nhân hoặc ghi nhật ký dùng cơ chế riêng, đánh dấu `@BangGhiBoSung` trên phương thức ghi. Annotation này chỉ phục vụ điều tiết và thử lại. Quyền truy cập vẫn do DbGateway kiểm tra.
   - **Ai đi trước trong hàng:** điểm = số khai ở `@UuTien` (mặc định 0) + 1 cho mỗi 100 ms đã chờ, tính từ lúc thao tác bắt đầu, kể cả các lần bị rollback. Điểm thấp vì vậy không bị chen mãi. Người đang chạy thì không bị ngắt. Chờ quá 3 giây thì chạy luôn, nên khai quá 30 điểm là luôn đi trước mọi người ở mức 0. Đừng khai cao tràn lan: ai cũng cao thì bằng không khai.
   - **Khi chạy cụm** (`RedisDieuTietCum`): với đường dự phòng theo bảng, các máy chia sẻ deadlock qua Pub/Sub. Lịch sử tỷ lệ theo ID tính riêng trên từng máy. Khi một máy quyết định xếp hàng theo ID hoặc theo bảng, người đứng đầu hàng của từng máy phải lấy thêm một lượt chung, là khóa có hạn 20 giây trên Redis. Hàng chung cũng xếp theo điểm trên, trong một script Lua. Người đã đứng đầu hàng của máy mình thì không nhường cho người đến sau trên cùng máy. Mất Redis thì từng máy tự xếp hàng. Lượt này chỉ để giảm va chạm, không được dựa vào nó để bảo đảm tính đúng.

**Chọn giao thức chốt kỳ** qua `bluemoon.db.khoa-ky` khi khởi động.

- `CASCADE` (mặc định) giữ tương thích bản cũ. Khi chốt, khóa ghi kỳ và các khoản con. Ở READ_COMMITTED, bên ghi khoản có thể khóa khoản rồi đọc lại kỳ.
- `CHUAN_BI` giữ cả hai biện pháp. Khi ghi khoản hay sửa phiếu, khóa đọc kỳ trước khoản. Khi chốt vẫn khóa tất cả các khoản.
- `CHA` giữ khóa đọc kỳ trên đường ghi con. Chốt chỉ cần khóa ghi kỳ. Trên H2, khóa đọc này có thể tuần tự hóa các hộ cùng kỳ. Đo trên MySQL (24/12/2026, mỗi chế độ một lần chạy, trung vị): chốt kỳ 500 hộ 1,9 ms so với 3,7 ms của `CASCADE`, 10.000 hộ 1,5 so với 26 ms; nhưng nộp tiền 2.252 so với 3.172 lượt/giây. Chốt mỗi tháng một lần còn nộp thì liên tục, nên giữ `CASCADE`.
- **Không chạy lẫn CASCADE và CHA**. Khi nâng hoặc hạ phiên bản trên cụm, chuyển toàn bộ máy sang `CHUAN_BI` và đợi giao dịch cũ kết thúc trước khi chuyển tiếp. Khi dừng hẳn toàn bộ bên ghi, có thể khởi động lại đồng loạt với cùng chế độ. Không đổi giao thức theo tần suất cục bộ.

Đo riêng trên H2 bằng `mvn -Dtest=DoTranhChapTest -Ddo.tranhchap=true test`, thêm `-Dbluemoon.db.khoa-ky=CHA` để so sánh. Đo trên MySQL thì thêm `-Ddo.tranhchap.url=jdbc:mysql://...` trỏ tới một CSDL trống. Số đo chốt là mili giây và KiB cấp phát trên luồng hiện tại. Nộp dùng 8 luồng, 3 vòng làm nóng và 5 vòng đo. Cột `hot` là phần trăm yêu cầu cùng một khoản. Các vòng `loi=6` đo lại các khoản độc lập sau khi chủ động gây sáu lỗi SQLState 40001 trên khoản 1 ngay sau INSERT. Kiểm tra số phiếu và tổng tiền sau rollback và retry.

**Không dùng API nội bộ của Hibernate** (`org.hibernate.*.spi`, `org.hibernate.*.internal`), vì chúng đổi giữa các phiên bản mà không báo trước. Chỉ dùng JPA và API công khai, tránh cả hàm đánh dấu `@Incubating`. `KienTrucTest` chặn hai gói trên, `KhoaDongTest` giữ hành vi khóa khi nâng cấp.

`TronThaoTacTest` cho tám người bấm ngẫu nhiên mọi thao tác ghi, có một lần deadlock là đỏ (chạy lâu hơn bằng `-Dtron.giay=60`). Thêm thao tác ghi mới thì thêm vào đó. `QuyTacDongThoiTest` và `DieuTietDeadlockTest` kiểm tra giới hạn thử lại, mức cô lập và hàng đợi. `HoiQuyThuPhiTest` và `ExcelHttpTest` kiểm tra xuất nhiều lô và lỗi khi đang đọc dữ liệu.

## 5. Validation, Xử lý lỗi & Dữ liệu lịch sử
- **1 nguồn chuẩn duy nhất (Single Source of Truth):**
  - Mọi cột `VARCHAR(N)` / `DECIMAL(p,s)` trong Flyway phải có annotation `@ToiDaTrim(entity = ..., field = ...)` / `@Digits` / `@SoDienThoaiHopLe` / `@NgayHopLe` trên **100% các Form/Request DTO**, và tham số service nhận form phải gắn `@Valid` — không viết tay rải rác, không chừa bất kỳ form nào.
  - Mã trùng, ID không có thật thì dùng `@KhongTrung`, `@PhaiCo`. Hai yêu cầu cùng lọt qua thì UNIQUE loại người sau; aspect kiểm tra lại để vẫn báo đúng trường.
  - Biên cho phép lúc **ghi** phải $\le$ biên mà các hàm **đọc/in** (`SoTien.bangChu`) xử lý được.
  - Quy tắc tiền nằm gọn trong một dòng thì thêm `CHECK` ở Flyway làm lớp chặn cuối (`ck_phai_thu_so_da_thu`: số đã thu từ 0 đến số phải thu). Java vẫn kiểm tra trước để báo lỗi dễ hiểu; quy tắc liên quan nhiều bảng thì dùng khóa.
  - Luôn tái sử dụng helper có sẵn (`MaGiaoDich`, `Chuoi`, `SoTien`), không tự nối chuỗi lại.
- **`@RestControllerAdvice` toàn cục (không giới hạn `basePackages`):** Đảm bảo cả lỗi 404/405 ở tầng routing lẫn 400/409/500 đều trả JSON chuẩn `{"thongBao": ...}`.
- **Dữ liệu lịch sử & ngày hiệu lực:** Khi `JOIN` bảng lịch sử có thời hạn cho thực thể đổi được chủ sở hữu (`nhan_khau` đổi `ho`), luôn kèm đủ khóa ngữ cảnh (`t.ho.id = h.id` và trạng thái dừng). Nếu thao tác đổi trạng thái tức thì (`chuyenDi`/`chuyenDen`), phải chặn ngày hiệu lực ở tương lai.
- **Chủ hộ là một nhân khẩu (`ho.chu_ho_id`)**. `nguoi_dai_dien` chỉ để hiện và tìm kiếm, khi đã gắn chủ hộ thì luôn bằng họ tên người đó. Đổi chủ hộ phải gửi lại quan hệ của mọi người còn lại. Chủ hộ không tự tách hay chuyển đi khi hộ còn người khác.
- **Đơn giá theo tháng (`don_gia_khoan_thu`)**. Kỳ lấy giá qua `KhoanThu.donGiaTai(ngày đầu tháng)` rồi chụp vào `ky_thu.don_gia`. Không nhận giá mới cho tháng đã có kỳ. Không đọc thẳng `KhoanThu.getDonGia()` để tính tiền, vì đó chỉ là giá ban đầu.
- **Sửa số phải thu**. Điều chỉnh từng hộ phải có lý do và giữ số tính lần đầu (`so_tinh_ban_dau`). Chỉ hủy được kỳ chưa chốt và chưa từng có phiếu thu, kể cả phiếu đã hủy. Hai việc này đòi quyền ghi cả `ky_thu` và `khoan_phai_thu`, để thủ quỹ không tự giảm số phải thu.
- **Số CCCD** chỉ trả về cho người có quyền ghi hoặc xuất `nhan_khau` (`QuyenXemCccd`), và không chép vào nhật ký.
- **Đóng hộ, không xóa:** hộ đã đóng giữ nguyên lịch sử và phiếu thu, không lập kỳ thu mới, không nhận thêm người. Còn khoản chưa nộp đủ thì không đóng được. `UNIQUE(can_ho_dang_o_id)` bảo đảm mỗi căn một hộ đang ở.
- **Không có mật khẩu mặc định** ngoài profile `demo`. Thiếu `BLUEMOON_ADMIN_PASSWORD` thì máy đơn tự sinh ngẫu nhiên, chạy cụm thì dừng.
- **Đăng nhập sai:** đếm lượt trước khi so mật khẩu, đếm chung trên Redis khi chạy cụm; Redis lỗi thì đếm trong RAM chứ không bỏ giới hạn. Ghi nhật ký khi tài khoản có thật; tên không tồn tại thì không ghi tên đó ra đâu cả vì có thể là mật khẩu gõ nhầm ô.
- **IP khách** chỉ lấy từ `X-Forwarded-For` khi đứng sau nginx (`BLUEMOON_FORWARD_HEADERS=native`), và nginx phải ghi đè chứ không nối thêm header này.
- **CSDL trước Flyway** do `ChuyenCsdlCu` đưa về đúng V1 rồi mới nâng cấp. Không bật lại `baseline-on-migrate`, vì nó coi CSDL cũ là V1 và hỏng ở V4.

## 6. Giao diện React & Kiểm thử
- **Không dùng `<select>` tĩnh cho danh sách đã phân trang ở Backend:** Mọi ô chọn thực thể lớn (`ho`, `can_ho`, `nhan_khau`) phải dùng tìm kiếm (`?q=...`) + phân trang.
- **Reset state con ngay khi đổi thực thể cha:** Khi đổi `hoId` / `dotId`, lập tức reset form con, sinh `maPhien` mới, xóa thông báo lỗi cũ, khóa nút khi đang lưu (`saving`) và dùng `AbortController` hủy request cũ.
- **Test phải chạy đúng đường code thật:** Không giữ service/hàm chết chỉ để test gọi; mọi API đều cần test HTTP qua JWT + phân quyền + trường hợp âm tính (400, 403, 404, 409) song song với test nghiệp vụ.
- **Trang có nhiều khối** thì mỗi khối một file và tự gọi máy chủ (mẫu: `KhoanThuPage`). Khối dùng chung `useThaoTac` để báo lỗi, chống bấm đúp và bỏ qua trả lời về muộn sau khi người dùng đã chọn thứ khác. Chữ đang gõ mà phải còn khi đổi lựa chọn thì để trang cha giữ.

## 7. Cấu trúc mã nguồn & Thứ tự đọc theo chiều phụ thuộc
Giữ tên package chuẩn Java (không gắn tiền tố số). Khi đọc hoặc mở rộng code, đi theo thứ tự từ gốc → ngọn:

1. **`chung/`** (+ `chung/rangbuoc/`): Tầng nền **0 phụ thuộc** — helper chuẩn hóa (`Chuoi`, `SoTien`, `MaGiaoDich`, `XuatExcel`), exception, custom validation annotation.
2. **`cauhinh/`**: Hạ tầng hệ thống chia 3 nhóm con (`ThoiGianConfig` ở gốc):
   - `cauhinh/db/`: `HanhDongDb`, `DbGateway`, `CauHoi`, `Lenh`, `TraLoi`, `DanhBaTruyVan`, `KhongTrung`, `PhaiCo`, `CanDong`, `DaLay`, `ThuTuKhoa`, `ChanSuaChuaKhoa`, `DocHeThong`, `BaoVeTruyCapDbAspect`.
     - Service chỉ thấy `DbGateway`; nó xét quyền rồi giao việc cho các lớp chỉ dùng trong gói: `LayDong` (khóa dòng nào, theo thứ tự nào) → `KhoaDong` (câu khóa thật), `ChayCauHoi` (hỏi repository), `PhamViDb` (bảng nào vừa được duyệt).
     - `KiemTraCuoi` quyết định khi nào nhớ và khi nào so lại; dòng đã đọc nằm ở `DongDaDoc`, cổng ở `CongDangGiu`, so hai câu trả lời ở `ChuanTraLoi`.
   - `cauhinh/baomat/`: `SecurityConfig`, `JwtService`, `JwtAuthFilter`, `BoKiemTraQuyen`, `QuyenChuoi`.
   - `cauhinh/cache/`: `CacheConfig`, `RedisCacheConfig`, `NhipNghe`, `KhaiBaoCache`, `ChotCache`, `TuDongXoaCacheAspect`.
   - Không được biết module nghiệp vụ nào; `KienTrucTest` chặn.
3. **`taikhoan/`** & **`cudan/`**: Các domain lõi (cùng bậc, mỗi domain gồm `entity/`, `dto/`, `truyvan/`, `repo/`, `service/`).
4. **`thuphi/`**: Domain nghiệp vụ thu phí (phụ thuộc vào `cudan` và `taikhoan`, gồm `entity/`, `dto/`, `truyvan/`, `repo/`, `service/`).
   **`tongquan/`**: số liệu trang Tổng quan, gom từ `cudan` và `taikhoan`.
5. **`api/`**: REST Controllers chia theo mảng (`ApiExceptionHandler`, `HeThongApiController` ở gốc):
   - `api/cudan/`, `api/thuphi/`, `api/taikhoan/`, `api/live/` (SSE + Redis Pub/Sub).
6. **`khoitao/`**: `DuLieuMau` (seed dữ liệu mẫu lúc khởi động, nằm ở tầng ngoài cùng để không tạo vòng lặp với `chung/`).

Trong mỗi domain (`cudan/`, `taikhoan/`, `thuphi/`), các tầng con phụ thuộc **1 chiều**:
`entity/` → `dto/`, `truyvan/` → `repo/`, `service/` (không để wildcard import dư kéo ngược chiều). `service/` và `repo/` không thấy nhau, chỉ cùng biết các câu hỏi trong `truyvan/`.

### Thêm nghiệp vụ mới
Tạo module mới, không sửa file Java cũ: migration `V<n>__...sql` (bảng, và quyền cho vai trò bằng `UPDATE vai_tro`), `entity/` (implements `ThucThe`, `@TenGoi`), `truyvan/`, `repo/` (`@TraLoi`), `dto/`, `service/` (`@YeuCauQuyen`, `@Transactional`, mọi lệnh DB qua `DbGateway`), `api/<module>/...Controller`.
- Cần cache thì khai báo một `@Bean KhaiBaoCache` ngay trong module, `xoaKhi` kể đủ mọi bảng hàm đó đọc. Cache tự được tạo trên Caffeine hoặc Redis, tự chặn khi có người ghi và tự xóa sau commit.
- Có màn hình thì thêm trang mới và một `Route`, một `NavLink` trong `frontend/src/App.jsx`.
- Module cũ cần hỏi module mới thì module cũ khai báo interface, module mới cài đặt (như `DieuKienNgungHoatDong`). Các module không được phụ thuộc vòng.
- Đổi luật của luồng đang có thì sửa đúng service của luồng đó.
- Việc chạy sau commit (báo cập nhật, xóa cache) hỏng thì chỉ ghi log, không trả lỗi cho người vừa lưu.
- Báo màn hình khác cập nhật là tự động: mọi lệnh ghi qua `DbGateway` được `BaoDaLuu` gom lại và phát `DaLuu` sau commit. Controller không gọi gì. Ở giao diện, mỗi trang kể đủ các bảng nó hiển thị trong `tick(...)` của `App.jsx`.
