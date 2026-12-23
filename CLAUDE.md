# BlueMoon: viết nghiệp vụ mà không cần đọc code

Chỉ cần đọc trang này và file hàm của module mình dùng: [cudan](docs/ham/cudan.md) (căn hộ, hộ, nhân khẩu, tạm trú), [thuphi](docs/ham/thuphi.md) (khoản thu, kỳ, nộp tiền, đóng góp), [taikhoan](docs/ham/taikhoan.md) (tài khoản, vai trò, nhật ký).
Mỗi hàm ghi kèm điều nó bảo đảm. Chữ ký được `HamTaiLieuTest` đối chiếu với code nên luôn đúng. Chỉ mở code khi hợp đồng ghi không rõ, và khi đó bổ sung vào file.
Tên lớp viết thiếu phần đầu `vn.edu.hust.bluemoon.`. Chỉ đọc `QUY_TAC_THIET_KE.md` khi sửa phần lõi (`cauhinh/`, `chung/`).

## Đường đi duy nhất
controller (`api/`) → service → `DbGateway db` → repository → CSDL. Mỗi tầng chỉ nhìn thấy tầng ngay dưới nó. Service không biết có repository, chỉ hỏi `db` bằng câu hỏi có sẵn trong file hàm.

```java
// lớp service có @Service và @Transactional; mọi thứ tiêm qua constructor
@YeuCauQuyen(ghi = {Ho.class, NhanKhau.class})
@TheoLuat(LuatCuDan.ChuyenNguoi.class)
public Ho chuyenNguoi(Long hoCu, Long hoMoi, @Valid ChuyenForm f) {              // form đã đúng khi vào tới đây
    DaLay d = db.lay(canDua(Ho.class, hoCu, hoMoi), canSua(NhanKhau.class, f.getNhanKhauId())); // giữ mọi dòng, rồi tự xét luật
    Ho ho = d.mot(Ho.class, hoMoi);                                               // không có thì tự báo 404
    d.mot(NhanKhau.class, f.getNhanKhauId()).chuyenDen(ho, "Con");                // chỉ còn nghiệp vụ; tự lưu khi commit
    return ho;
}

// trong LuatCuDan
record ChuyenNguoi(DaLay d, Long hoCu, Long hoMoi, ChuyenForm f) {
    @Luat(chan = true)                                                            // String: null là đúng, có chữ là câu báo
    String hoMoiDangHoatDong() { return d.mot(Ho.class, hoMoi).lyDoDaDong(); }

    @Luat(truong = "nhanKhauId", loi = "Người này không còn ở trong hộ")          // boolean: true là đúng
    boolean dangOHoCu() { return d.mot(NhanKhau.class, f.getNhanKhauId()).dangOHo(hoCu); }
}
```

## Kiểm tra nằm ở đâu
Thân hàm service không kiểm tra gì và không ném `NghiepVuException`.

| Luật dựa vào | Đặt ở | Chạy lúc |
|---|---|---|
| Riêng dữ liệu gửi lên (trống, dài, sai dạng, trùng mã) | Annotation trên form, tham số service gắn `@Valid` | Sau kiểm quyền, trước giao dịch |
| Dữ liệu trong CSDL (hộ đã đóng, còn nợ, ai còn ở hộ) | Hàm `@Luat` trong lớp `Luat…` của module, hàm service gắn `@TheoLuat` | Trong `db.lay`, ngay khi đã giữ mọi dòng |
| Thao tác của chính entity không được làm sai (nộp quá số còn thiếu) | Trong hàm entity đó, ví dụ `p.nop(soTien)` | Khi gọi |

Cả ba đều thành HTTP 400 với lỗi theo từng ô. Hai loại đầu báo mọi lỗi cùng lúc.

## Hàm lõi
### `cauhinh.db.DbGateway`
- `<T> T hoi(CauHoi<T> cauHoi)`: đọc, ví dụ `db.hoi(new SoKhoanConNo(hoId))`. Không giữ dòng, người khác có thể sửa ngay sau đó, nên đừng quyết định việc ghi dựa vào nó trừ khi đang giữ dòng mà nó phụ thuộc.
- `<T extends ThucThe> T tim(Class<T> loai, Long id)`: một dòng để xem; 404 nếu không có.
- `DaLay lay(CanDong<?>... can)`: giữ mọi dòng cần dùng tới khi commit, với dữ liệu mới nhất, rồi xét `@TheoLuat` của hàm. Viết thứ tự nào cũng được, một bảng có thể có cả `canSua` lẫn `canDua`. Mỗi thao tác chỉ gọi một lần cho mỗi bảng. Không phải lo khóa hay deadlock.
- `<T extends ThucThe> T layDeSua(Class<T> loai, Long id)`: như `lay` khi chỉ cần một dòng để sửa; 404 nếu không có.
- `<T extends CoPhienBan> T layDeSua(Class<T> loai, Long id, Long phienBanDangXem)`: thêm 400 (`chung`) nếu người khác đã sửa dòng đó. Phiên bản null thì bỏ qua.
- `<T extends ThucThe> T them(T dong)`: thêm một dòng, có ID ngay. Dòng cha mà nó trỏ tới phải nằm trong `lay`.
- `<T> T chay(Lenh<T> lenh)`: sửa, xóa hàng loạt. Entity của bảng đó đã nạp từ trước vẫn là bản cũ, đừng dùng tiếp.
- `<T> T hoiCaNhan(String tenDangNhap, CauHoi<T> cauHoi)`, `<T extends CuaCaNhan> T layCaNhanDeSua(Class<T> bang, String tenDangNhap, CauHoi<List<Long>> timId)`: dòng của chính người đang đăng nhập, không cần quyền trên cả bảng.

### `cauhinh.db.CanDong`
- `static <T extends ThucThe> CanDong<T> canSua(Class<T> loai, Long... ids)`, `static <T extends ThucThe> CanDong<T> canSua(Class<T> loai, Collection<Long> ids)`: sẽ sửa các dòng này. ID null thì bỏ qua.
- `static <T extends ThucThe> CanDong<T> canDua(Class<T> loai, Long... ids)`: không sửa, nhưng quyết định dựa vào chúng, hoặc bản ghi mới trỏ tới chúng.
- `static <T extends ThucThe> CanDong<T> canSua(Class<T> loai, CauHoi<List<Long>> ids)`: khi phải đọc mới biết cần dòng nào, ví dụ `canSua(NhanKhau.class, NhanKhauCuaHo.dangO(hoId))`. Câu hỏi chạy sau khi các bảng cha đã được giữ, nên danh sách không đổi nữa. Không dùng cho bảng có `@KhoaCung` (`KhoanPhaiThu`, `LanNop`, `TamTruTamVang`).
- `static <T extends ThucThe> CanDong<T> khoaHet(Class<T> loai, CauHoi<List<Long>> ids)`: chờ mọi thao tác dở trên một nhóm lớn, không nạp lên.
- `CanDong<T> phienBan(Long dangXem)`: từ chối nếu dòng đã đổi kể từ bản người dùng đang xem.

### `cauhinh.db.DaLay`
- `boolean duocSua(ThucThe d)`: dòng này lấy bằng `canSua`.
- `<T extends ThucThe> T mot(Class<T> loai, Long id)`: 404 theo `@TenGoi` của entity nếu không có dòng đó.
- `<T extends ThucThe> List<T> het(Class<T> loai)`: mọi dòng đã lấy của bảng, ID tăng dần.

### `cauhinh.baomat.YeuCauQuyen`
- `Class<? extends ThucThe>[] ghi()`: mọi bảng nghiệp vụ mà hàm ghi. Bắt buộc trên hàm ghi: thiếu thì `lay` báo lỗi và không được tự chạy lại khi deadlock.
- `Class<? extends ThucThe>[] doc()`, `Class<? extends ThucThe>[] xuat()`: thêm vào khi hàm đọc cần chặn từ đầu, hoặc xuất tệp. Không bắt buộc, vì `db.hoi` đã kiểm quyền đọc từng bảng.

## Annotation kiểm tra
Đặt trên trường của form hoặc tham số của service. Trống thì bỏ qua, trừ chỗ ghi "bắt buộc". Setter của form dùng `Chuoi` để cắt khoảng trắng trước.

### `cauhinh.db.KhongTrung`
- `Class<? extends CauHoi<Boolean>> value()`: câu hỏi nhận đúng giá trị của trường, ví dụ `@KhongTrung(value = MaHoDaCo.class, message = "Mã hộ đã tồn tại", groups = TaoMoi.class)`. Hai người cùng thêm một mã thì người sau cũng nhận đúng câu này.

### `cauhinh.db.PhaiCo`
- `Class<? extends CauHoi<Boolean>> value()`: ngược lại, giá trị phải trỏ tới thứ có thật.

### `cauhinh.db.ChayLaiKhiTrungKhoa`
Đặt trên hàm service: gặp UNIQUE thì chạy lại cả hàm, dùng khi lần chạy lại sẽ tìm ra bản ghi người kia vừa thêm (ghi trùng `maPhien`).

### `cauhinh.db.UuTien`
- `int value()`: điểm ưu tiên của hàm ghi, ví dụ `@UuTien(10)`; không khai là 0, càng cao càng được đi trước khi bảng đang xếp hàng. Mỗi điểm bằng 100 ms chờ, nên 10 điểm là đi trước người thường đến sớm hơn dưới 1 giây. Chỉ khai khi có người đứng chờ, như nộp tiền.

### Gói `chung.rangbuoc`
- `@SoTienHopLe(ten = "Số tiền", batBuoc = true, duocBang0 = false)`: số nguyên đồng. Bắt buộc nếu không đặt `batBuoc = false`.
- `@NgayHopLe`, `@NgayHieuLuc` (bắt buộc, không ở tương lai), `@ThuTuNgay(tu, den)` trên form.
- `@ThangHopLe`, `@NamHopLe`: bắt buộc.
- `@ToiDaTrim(entity = X.class, field = "…", tenHienThi = "…")`: không dài quá cột.
- `@SoDienThoaiHopLe`, `@TrungKhop(truong, voi, message)` trên form.
- Nhóm `TaoMoi`: luật chỉ xét khi thêm mới; hàm service gắn `@Validated(TaoMoi.class)`.

Ngoài ra dùng annotation của Jakarta (`@NotBlank`, `@NotNull`, `@Pattern`). Danh sách form con thì đặt `@Valid`; lỗi có tên dạng `thanhVien[0].quanHe`.

## Luật cần dữ liệu đang giữ
### `cauhinh.db.TheoLuat`
- `Class<? extends Record> value()`: đặt trên hàm service. Thành phần của record tự điền: `DaLay` là các dòng vừa giữ; trùng tên và kiểu với tham số của hàm thì lấy tham số đó; còn lại là bean (`DbGateway db`, `Clock`…).

### `cauhinh.db.Luat`
Đặt trên hàm không tham số của record. Xét theo thứ tự viết. Hàm chỉ đọc: `db.hoi` được, ghi thì bị từ chối.
- `String truong()`, `String loi()`: ô hiện lỗi (mặc định `chung`) và câu báo. Mỗi ô giữ lỗi đầu tiên. Hàm trả `String` thì không đặt `loi`.
- `boolean chan()`: sai thì dừng, không xét các luật sau.
- `boolean khongTimThay()`: sai thì báo 404.

Luật dùng chung cho nhiều thao tác thì viết thành hàm `default` có `@Luat` trong interface mà các record cùng cài đặt, ví dụ `TrenHo` trong `LuatCuDan`.

## Tiện ích
### `chung.Chuoi`
- `static String chuanHoa(String s)`, `static String ma(String s)`: cắt khoảng trắng, rỗng thành null; `ma` thêm viết hoa.
- `static String mauChua(String s)`: mẫu LIKE "chứa chuỗi", chữ thường; câu truy vấn phải có `escape '!'`.

### `chung.NghiepVuException`
- `NghiepVuException(String truong, String thongBao)`: thành HTTP 400. Chỉ ném trong entity; lỗi không thuộc trường nào thì `truong` là `chung`.

### `chung.KhongTimThayException`
- `KhongTimThayException(String thongBao)`: thành HTTP 404.

### `chung.NgayThang`
- `static LocalDate doc(String s)`: nhận yyyy-MM-dd hoặc dd/MM/yyyy; null nếu trống hoặc không tồn tại. Hiện ra màn hình thì `format(NgayThang.HIEN_THI)`.

### `chung.SoTien`
- `static BigDecimal doc(String s)`: đọc "500.000"; null nếu không phải số nguyên từ 0 trở lên.
- `static String hienThi(BigDecimal x)`, `static BigDecimal lamTron(BigDecimal x)`: "528.500 đ"; làm tròn tới đồng.

### `chung.PhanTrang`
- `static Pageable tao(int page, int size)`: mọi danh sách đều phân trang, không dùng `findAll()`. Xuất tệp thì duyệt theo lô `KICH_THUOC_LO`.

### `taikhoan.service.NhatKyKiemToanService`
- `void ghi(String hanhDong, String doiTuong, String chiTiet)`: lưu vết người đang đăng nhập, cùng giao dịch với nghiệp vụ. Bảng nhật ký không phải khai trong `@YeuCauQuyen`.

### `api.live.LiveService`
- `void phat(Class<? extends ThucThe> entityClass, HanhDongLive hanhDong)`: gọi trong controller sau khi service trả về, để màn hình khác tự cập nhật.

### `api.ExcelHttp`
- `static void ghi(HttpServletResponse response, String ten, String sheet, List<String> cot, NguonDong nguon)`: xuất Excel từ controller.

Thời gian hiện tại lấy từ `Clock` (tiêm vào): `LocalDate.now(clock)`. Người đang đăng nhập: controller nhận `Principal p`, truyền `p.getName()` xuống service.
Controller đọc entity sau khi giao dịch đã đóng, nên quan hệ nào nó cần thì service phải nạp trước, hoặc trả DTO.

## Phần lõi đã lo, đừng tự cài
Kiểm quyền bằng tay, `@Lock` cho một dòng, khóa dòng cha đã có `@KhoaCung`, chạy lại khi deadlock, xóa cache, đổi exception thành JSON, lớp gateway riêng cho từng bảng, repository, JDBC hay `EntityManager` trong service.

## Sai thì máy báo ngay
- Service hoặc controller nhắc tới repository, lớp `…Service` ném `NghiepVuException`. Tầng dưới gọi ngược tầng trên, module phụ thuộc vòng.
- Câu hỏi không repository nào trả lời, có hai nơi trả lời, lệch kiểu, hoặc `CauHoi` mà lại ghi dữ liệu: ứng dụng không khởi động.
- Gọi `db.lay` hai lần cho một bảng. Sửa entity chưa lấy bằng `lay`. Thêm bản ghi trỏ tới dòng chưa lấy.
- Form có annotation mà tham số service quên `@Valid`. Luật viết sai kiểu hoặc không gắn vào hàm nào. Ghi khi `@TheoLuat` chưa được xét.
- Hàm ghi của service hoặc câu hỏi chưa có trong file hàm, hoặc file hàm sai chữ ký.

## Máy chưa báo, phải tự nhớ
1. Đọc bằng `db.hoi` rồi dựa vào đó để ghi. Câu trả lời là một con số (như số khoản còn nợ) thì chỉ đáng tin khi đang giữ hộ hoặc dòng mà nó phụ thuộc: hỏi sau `db.lay`.
2. Lệnh `@Modifying` kiểu update không đặt `clearAutomatically`: Hibernate sẽ quên entity đang sửa và thay đổi sau đó mất âm thầm.
3. Ghi tiền phải có `maPhien` chống ghi trùng, xem [thuphi](docs/ham/thuphi.md).

## Cần đọc một thứ chưa có câu hỏi
Thêm một `record` vào `<module>/truyvan/Hoi….java` và một hàm trong repository, không sửa `DbGateway`:

```java
public record SoXeCuaHo(Long hoId) implements CauHoi<Long> {}          // Lenh<Integer> nếu là lệnh sửa, xóa hàng loạt

@TraLoi(SoXeCuaHo.class)                                               // tham số, kiểu trả về phải khớp record
long countByHoId(Long hoId);
```

## Thêm nghiệp vụ mới
Migration `V<n>__...sql` → `entity/` (implements `ThucThe`, `@TenGoi`) → `truyvan/` → `repo/` → `dto/` → `service/` → `api/` → thêm hàm vào `docs/ham/`. Không sửa phần lõi.
Mẫu ngắn để làm theo: `NhapHoService` (nhiều dòng, nhiều bảng), `CanHoService` (thêm, sửa đơn giản).

## Chạy test
`mvn -o test` (H2), `npx vitest run` trong `frontend/`. Đụng tới khóa thì chạy thêm trên MySQL, vì H2 không có khóa đọc:
`"-DargLine=-Dspring.datasource.url=jdbc:mysql://... -Dspring.datasource.username=... -Dspring.datasource.password=..."`, dùng CSDL trống riêng.
Test chạy đồng thời: lớp test không đặt `@Transactional`, gắn `@VoiQuyenQuanTri`, gọi `GiaoDichNopTienTest.chayCungLucBatLoi`, tự dọn bảng. Mẫu: `NhapHoTest`.
Thêm thao tác ghi mới thì thêm một `case` vào `TronThaoTacTest`: có một lần deadlock là test đỏ.
Không chạy ứng dụng với `data/` thật khi thử nghiệm.
