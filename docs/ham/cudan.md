# Hàm của module cudan: căn hộ, hộ, nhân khẩu, tạm trú

Luật chung: mỗi căn hộ một hộ đang hoạt động. Hộ có nhân khẩu thì chủ hộ là một người đang ở trong hộ. Trong hộ, đúng một mình chủ hộ có quan hệ là "Chủ hộ": hộ chưa có chủ hộ mà có người khai như vậy thì người đó thành chủ hộ, hộ đã có thì từ chối. Hộ đã đóng thì không ai còn ở, không nợ, không sửa được nữa.
Việc nào dựa vào hộ (thêm người, ghi tạm trú) thì `canDua` hộ. Việc nào đổi hộ hoặc chủ hộ thì `canSua` hộ ngay từ đầu, cùng mọi người đang ở.

## Entity
### `cudan.entity.CanHo`
- `Long getId()`, `String getMaCanHo()`, `Integer getTang()`, `BigDecimal getDienTich()`, `Long getPhienBan()`: diện tích có thể null.
- `void capNhat(Integer tang, BigDecimal dienTich, String ghiChu)`: mã căn hộ không sửa được.

### `cudan.entity.Ho`
- `Long getId()`, `String getMaHo()`, `CanHo getCanHo()`, `String getNguoiDaiDien()`, `String getSoDienThoai()`, `LocalDate getNgayLap()`, `Long getPhienBan()`: thông tin hộ.
- `LocalDate getNgayNgungHoatDong()`: null khi đang hoạt động.
- `Long getChuHoId()`: null khi chưa có chủ hộ.
- `void doiChuHo(NhanKhau chuHoMoi)`: đổi cả tên người đại diện. Quan hệ của từng người phải tự đặt lại.
- `void boChuHo()`: chỉ khi người cuối cùng rời đi.
- `void ngungHoatDong(LocalDate ngay)`: đóng hộ, bỏ chủ hộ, trả căn hộ. Chỉ sửa dòng hộ. Phải tự chuyển hết người đi trước.
- `boolean daNgungHoatDong()`, `String lyDoDaNgungHoatDong()`: hộ đã đóng; câu báo là null khi đang hoạt động, dùng trong `@Luat`.
- `void capNhat(String nguoiDaiDien, String soDienThoai)`: sửa thông tin liên hệ; 400 nếu hộ đã đóng, hoặc đổi tên người đại diện khi hộ có chủ hộ.

### `cudan.entity.NhanKhau`
- `Long getId()`, `String getMaNhanKhau()`, `String getHoTen()`, `LocalDate getNgaySinh()`, `String getSoCccd()`, `String getQuanHeChuHo()`, `Long getPhienBan()`: thông tin người.
- `Ho getHo()`, `TrangThaiCuTru getTrangThai()`: hộ hiện tại; đã chuyển đi thì là hộ cuối cùng.
- `void chuyenDen(Ho hoMoi, String quanHeChuHo)`: đổi hộ và thành đang ở. Lịch sử phải tự ghi bằng `SoBienDong`.
- `boolean dangOHo(Long hoId)`: đang ở đúng hộ này. Chủ hộ có `quanHeChuHo` là `NhanKhau.CHU_HO`.
- `void chuyenDi()`, `void datQuanHeChuHo(String quanHeChuHo)`: tương tự, không tự ghi lịch sử.

### `cudan.entity.TamTruTamVang`
- `NhanKhau getNhanKhau()`, `Ho getHo()`, `LoaiTamTru getLoai()`, `LocalDate getTuNgay()`, `LocalDate getDenNgay()`: một đợt của một người tại một hộ.
- `LocalDate getNgayNgungHieuLuc()`: null khi còn hiệu lực hết đợt.
- `void ketThuc(LocalDate ngay, LocalDate homNay)`: dừng sớm; 400 nếu đã dừng hoặc ngày không hợp lệ.
- `boolean baoGom(LocalDate ngay)`: đợt có hiệu lực vào ngày đó.

Lấy đợt để sửa thì `DbGateway` tự giữ luôn nhân khẩu (`@KhoaCung`).

### `cudan.entity.TrangThaiCuTru`
- Giá trị `DANG_O`, `DA_CHUYEN_DI`

### `cudan.entity.LoaiBienDong`
- Giá trị `THEM_MOI`, `CHUYEN_DEN`, `CHUYEN_DI`

### `cudan.entity.LoaiTamTru`
- Giá trị `TAM_TRU`, `TAM_VANG`

## Câu hỏi và lệnh, dùng với `db.hoi`, `db.chay`
Mã so không phân biệt hoa thường.

### `cudan.truyvan.HoiCuDan`
Có hay không (`Boolean`):
- `MaCanHoDaCo(String ma)`, `MaHoDaCo(String ma)`, `MaNhanKhauDaCo(String ma)`: mã đã dùng, cho `@KhongTrung`.
- `CanHoCoThat(Long id)`, `HoCoThat(Long id)`, `NhanKhauCoThat(Long id)`: có trong CSDL, cho `@PhaiCo`.
- `CanHoDangCoHo(Long canHoId)`: căn hộ đang có một hộ hoạt động.
- `LaChuHo(Long hoId, Long nhanKhauId)`: chỉ để chọn `canSua` hay `canDua`; lấy xong phải xét lại.

Danh sách ID, dùng trong `canSua`:
- `NhanKhauCuaHo(Long hoId, TrangThaiCuTru trangThai)`: mọi người đang ở (hoặc đã chuyển đi) của hộ. Viết ngắn: `NhanKhauCuaHo.dangO(hoId)`.
- `NhanKhauTheoMa(String ma)`: rỗng nếu không có.

Một con số (`Long`):
- `SoCanHo()`, `SoHoDangO()`, `SoNhanKhau(TrangThaiCuTru trangThai)`: đếm toàn khu.

Entity để xem:
- `MoiCanHo()`, `MoiHo()`: `List<CanHo>`, `List<Ho>`; không phân trang.
- `HoSoNhanKhauCuaHo(Long hoId, TrangThaiCuTru trangThai)`: `List<NhanKhau>`, xếp theo mã.
- `LoHoDangO(Long sauId, Pageable trang)`: `List<HoLapKy>` gồm ID hộ, mã căn, diện tích, theo id. Đọc hết các lô rồi mới ghi; máy tự khóa đọc các hộ này (`@SeTroToi`), không phải gọi `lay`.
- `LichSuBienDong(Long hoId)`: `List<BienDong>`.
- `BienDongGanNhat(Long nhanKhauId)`, `BienDongDauTien(Long nhanKhauId)`: `Optional<BienDong>`.
- `TamTruCuaHo(Long hoId)`, `TamTruSapHetHan(LocalDate tuNgay, LocalDate denNgay)`: `List<TamTruTamVang>`.
- `TamTruGiaoNhau(Long nhanKhauId, Long hoId, LocalDate tu, LocalDate den)`: các đợt trùng khoảng ngày này.

DTO để hiển thị, có phân trang:
- `DanhSachCanHo(Pageable trang)`, `ThongTinCanHo(Long id)`: `List<CanHoDto>`, `Optional<CanHoDto>`.
- `CanHoTrong(String tuKhoa, Pageable trang)`: `List<CanHoDto>` những căn chưa có hộ nào đang ở; từ khóa trống thì lấy hết.
- `DanhSachHo(Pageable trang)`, `HoDungMa(String ma, Pageable trang)`, `HoDauMa(String dau, Pageable trang)`, `HoChua(String tuKhoa, Pageable trang)`: `List<HoDto>`. `HoChua` tìm trong mã hộ, mã căn hộ và tên người đại diện.
- `LoHoDeXuat(Long sauId, String mau, boolean chiMaHo, Pageable trang)`: `List<HoXuatDto>` theo lô. Tạo bằng `LoHoDeXuat.dungMa`, `dauMa`, `chua`.
- `TraCuuNhanKhau(TrangThaiCuTru trangThai, String maHo, String maCanHo, String hoTen, LocalDate homNay, String loaiLoc, Pageable trang)`, `TraCuuNhanKhauSauId(TrangThaiCuTru trangThai, String maHo, String maCanHo, String hoTen, LocalDate homNay, String loaiLoc, Long sauId, Pageable trang)`: `List<TraCuuNhanKhauDto>`; tiêu chí trống thì bỏ qua.
- `SoHoTheoTungDienTich()`: `List<SoHoTheoDienTich>`, để tính thử tiền kỳ thu.
- `CanThieuDienTich(Pageable trang)`: `List<String>`, mã căn đang có người ở mà chưa có diện tích.
- `MaTheoCccd(String soCccd, Long boQuaNhanKhauId)`: `List<String>`, mã những người mang số này, trừ người có ID `tru`. CSDL cũng có UNIQUE.

Lệnh hàng loạt:
- `NgungTamTru(Collection<Long> nhanKhauIds, Long hoId, LocalDate ngay)`: dừng mọi đợt còn hiệu lực của những người này tại hộ, trả số đợt. Danh sách rỗng thì không làm gì. Phải đang giữ những người đó.

## Service
### `cudan.service.HoService`
- `Ho lay(Long id)`: để xem; 404 nếu không có.
- `Ho tao(HoForm f)`, `Ho capNhat(Long id, HoForm f)`: thêm, sửa hộ.

### `cudan.service.BienDongHoService`
- `Ho doiChuHo(Long hoId, DoiChuHoForm f)`: cần quan hệ mới của mọi người còn lại.
- `Ho tachHo(Long hoId, TachHoForm f, String nguoiGhi)`: trả hộ mới.
- `Ho ngungHoatDongHo(Long hoId, NgungHoatDongHoForm f, String nguoiGhi)`: cả hộ chuyển đi; còn nợ thì từ chối.

### `cudan.service.NhapHoService`
- `Ho nhap(Long hoId, NhapHoForm f, String nguoiGhi)`: mọi người của hộ này sang hộ `hoDichId` rồi đóng hộ này; trả hộ nhận.

### `cudan.service.NhanKhauService`
- `NhanKhau them(Long hoId, NhanKhauForm f, String nguoiGhi)`, `NhanKhau sua(Long hoId, Long nhanKhauId, NhanKhauForm f)`: thêm, sửa người trong hộ. Ngày sinh không được sau biến động đầu tiên đã ghi.
- `NhanKhau chuyenDen(Long hoId, NhanKhauForm f, String nguoiGhi)`: người mới, hoặc người đã chuyển đi quay lại (cùng mã). Ngày chuyển đến phải từ ngày lập hộ.
- `NhanKhau chuyenDi(Long hoId, Long nhanKhauId, ChuyenDiForm f, String nguoiGhi)`: chủ hộ chỉ đi được khi là người cuối cùng.

### `cudan.service.CanHoService`
- `CanHo lay(Long id)`, `CanHo tao(CanHoForm f)`, `CanHo capNhat(Long id, CanHoForm f)`: danh mục căn hộ.

### `cudan.service.TamTruService`
- `TamTruTamVang ghi(Long hoId, TamTruForm f, String nguoiGhi)`: từ chối nếu trùng thời gian.
- `TamTruTamVang ketThuc(Long hoId, Long id, KetThucTamTruForm f)`: dừng sớm một đợt.
- `Map<Long, String> cuTruHomNay(Long hoId)`, `Map<Long, String> cuTru(Long hoId, LocalDate ngay)`: chữ để hiển thị theo id nhân khẩu, ví dụ "Tạm trú đến 31/05/2027". Không có mặt là thường trú.

### `cudan.service.SoBienDong`
- `void ghi(NhanKhau nhanKhau, LoaiBienDong loai, LocalDate ngay, String diaDiem, String nguoiGhi)`: thêm một dòng lịch sử vào hộ mà người đó đang thuộc về, nên đổi hộ trước rồi mới ghi dòng đến. `diaDiem` là nơi đi hoặc nơi đến, tối đa 255 ký tự. Phải đang giữ cả người và hộ.
- `void tachSang(NhanKhau nhanKhau, Ho moi, String quanHe, LocalDate ngay, String nguoiGhi)`, `void nhapVao(NhanKhau nhanKhau, Ho moi, String quanHe, LocalDate ngay, String nguoiGhi)`: đổi hộ cho một người và ghi cả hai dòng lịch sử. Phải đang giữ người và hai hộ.

### `cudan.service.LuatChungCuDan`
Mỗi thao tác một record luật, gắn bằng `@TheoLuat`, viết trong file luật của service: `LuatBienDongHo`, `LuatNhapHo`, `LuatNhanKhau`, `LuatTamTru`. Phần dùng chung nằm ở `LuatChungCuDan`. Thao tác trên một hộ thì cài `TrenHo` (cần `DaLay d`, `Long hoId`): có sẵn luật "hộ đang hoạt động", `ho()` và `nguoi()`. Thao tác nhận danh sách `QuanHeForm` thì cài `KhaiQuanHe`: có sẵn luật một hộ một chủ hộ và không khai trùng người.
- `static String truocBienDongGanNhat(DbGateway db, String ngayNhap, Stream<NhanKhau> nguoi)`: câu báo nếu ngày này trước biến động gần nhất của ai đó. Mọi thao tác ghi `BienDong` đều cần luật này.

### `cudan.service.LuatNhanKhau`
Thao tác ghi hồ sơ một người thì cài `GhiMotNguoi`: có sẵn luật của `TrenHo` và luật một hộ một chủ hộ.
- `static String cccdDaCo(DbGateway db, String soCccd, Long boQuaNhanKhauId)`: câu báo nếu người khác đã mang số này.

### `cudan.service.DieuKienNgungHoatDong`
- `long soKhoanConNo(Long hoId)`: số khoản phí chưa nộp đủ, không cần quyền xem công nợ. Muốn số này không tăng nữa thì phải đang `canSua` hộ, nên chỉ hỏi trong `@Luat`: `DieuKienNgungHoatDong dieuKien` là một thành phần của record.

## DTO

Tra cứu cư dân dùng cùng bộ lọc đã tải thành công. Khi xuất có `page`, dùng đúng phân trang tra cứu và `giaTriTrenTrang()` (9 cột). Khi bỏ `page`, duyệt theo lô với `giaTriExcel()` (11 cột). Cả hai cần quyền xuất nhân khẩu.
### `cudan.dto.HoDto`
- `static HoDto tu(Ho h)`: cần căn hộ đã nạp.

`QuanHeForm` (`nhanKhauId` bắt buộc, `quanHe` tối đa 50 ký tự): quan hệ của một người với chủ hộ. Chủ hộ ghi đúng `NhanKhau.CHU_HO`.

### `cudan.dto.QuanHeForm`
- `static Map<Long, String> theoNguoi(List<QuanHeForm> ds)`: quan hệ theo ID nhân khẩu; người khai hai lần thì lấy dòng sau.
