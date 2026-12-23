# Hàm của module cudan: căn hộ, hộ, nhân khẩu, tạm trú

Luật chung: mỗi căn hộ một hộ đang hoạt động. Hộ có nhân khẩu thì chủ hộ là một người đang ở trong hộ. Hộ đã đóng thì không ai còn ở, không nợ, không sửa được nữa.
Việc nào dựa vào hộ (thêm người, ghi tạm trú) thì `canDua` hộ. Việc nào đổi hộ hoặc chủ hộ thì `canSua` hộ ngay từ đầu, cùng mọi người đang ở.

## Entity
### `cudan.entity.CanHo`
- `Long getId()`, `String getMaCanHo()`, `Integer getTang()`, `BigDecimal getDienTich()`, `Long getPhienBan()`: diện tích có thể null.
- `void capNhat(Integer tang, BigDecimal dienTich, String ghiChu)`: mã căn hộ không sửa được.

### `cudan.entity.Ho`
- `Long getId()`, `String getMaHo()`, `CanHo getCanHo()`, `String getNguoiDaiDien()`, `String getSoDienThoai()`, `LocalDate getNgayLap()`, `Long getPhienBan()`: thông tin hộ.
- `LocalDate getNgayDong()`: null khi đang hoạt động.
- `Long getChuHoId()`: null khi chưa có chủ hộ.
- `void doiChuHo(NhanKhau chuHoMoi)`: đổi cả tên người đại diện. Quan hệ của từng người phải tự đặt lại.
- `void boChuHo()`: chỉ khi người cuối cùng rời đi.
- `void dong(LocalDate ngay)`: đóng hộ, bỏ chủ hộ, trả căn hộ. Chỉ sửa dòng hộ. Phải tự chuyển hết người đi trước.
- `String lyDoDaDong()`: null khi đang hoạt động; dùng trong `@Luat`.
- `void capNhat(String nguoiDaiDien, String soDienThoai)`: sửa thông tin liên hệ; 400 nếu hộ đã đóng, hoặc đổi tên người đại diện khi hộ có chủ hộ.

### `cudan.entity.NhanKhau`
- `Long getId()`, `String getMaNhanKhau()`, `String getHoTen()`, `LocalDate getNgaySinh()`, `String getSoCccd()`, `String getQuanHeChuHo()`, `Long getPhienBan()`: thông tin người.
- `Ho getHo()`, `TrangThaiCuTru getTrangThai()`: hộ hiện tại; đã chuyển đi thì là hộ cuối cùng.
- `void chuyenDen(Ho hoMoi, String quanHeChuHo)`: đổi hộ và thành đang ở. Lịch sử phải tự ghi bằng `SoBienDong`.
- `boolean dangOHo(Long hoId)`: đang ở đúng hộ này. Chủ hộ có `quanHeChuHo` là `NhanKhau.CHU_HO`.
- `void chuyenDi()`, `void datQuanHeChuHo(String quanHeChuHo)`: tương tự, không tự ghi lịch sử.

### `cudan.entity.TamTruTamVang`
- `NhanKhau getNhanKhau()`, `Ho getHo()`, `LoaiTamTru getLoai()`, `LocalDate getTuNgay()`, `LocalDate getDenNgay()`: một đợt của một người tại một hộ.
- `LocalDate getNgayDung()`: null khi còn hiệu lực hết đợt.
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
- `MoiCanHo()`, `MoiHo()`, `HoKhopTuKhoa(String tuKhoa)`: `List<CanHo>`, `List<Ho>`; không phân trang.
- `HoSoNhanKhauCuaHo(Long hoId, TrangThaiCuTru trangThai)`: `List<NhanKhau>`, xếp theo mã.
- `LoHoDangOGiuLai(Long sauId, Pageable trang)`: `List<Ho>`, giữ các hộ tới khi commit. Chỉ dùng khi lập kỳ.
- `LichSuBienDong(Long hoId)`: `List<BienDong>`.
- `BienDongGanNhat(Long nhanKhauId)`: `Optional<BienDong>`.
- `TamTruCuaHo(Long hoId)`, `TamTruConHieuLuc(Long nhanKhauId, LocalDate ngay)`, `TamTruSapHetHan(LocalDate tuNgay, LocalDate denNgay)`: `List<TamTruTamVang>`.
- `TamTruGiaoNhau(Long nhanKhauId, Long hoId, LocalDate tu, LocalDate den)`: các đợt trùng khoảng ngày này.

DTO để hiển thị, có phân trang:
- `DanhSachCanHo(Pageable trang)`, `ThongTinCanHo(Long id)`: `List<CanHoDto>`, `Optional<CanHoDto>`.
- `DanhSachHo(Pageable trang)`, `HoDungMa(String ma, Pageable trang)`, `HoDauMa(String dau, Pageable trang)`, `HoChua(String tuKhoa, Pageable trang)`: `List<HoDto>`. `HoChua` tìm trong mã hộ, mã căn hộ và tên người đại diện.
- `LoHoDeXuat(Long sauId, String mau, boolean chiMaHo, Pageable trang)`: `List<HoXuatDto>` theo lô. Tạo bằng `LoHoDeXuat.dungMa`, `dauMa`, `chua`.
- `TraCuuNhanKhau(TrangThaiCuTru trangThai, String maHo, String maCanHo, String hoTen, LocalDate homNay, String loaiLoc, Pageable trang)`, `TraCuuNhanKhauSauId(TrangThaiCuTru trangThai, String maHo, String maCanHo, String hoTen, LocalDate homNay, String loaiLoc, Long sauId, Pageable trang)`: `List<TraCuuNhanKhauDto>`; tiêu chí trống thì bỏ qua.
- `SoHoTheoTungDienTich()`: `List<SoHoTheoDienTich>`, để tính thử tiền kỳ thu.
- `CanThieuDienTich(Pageable trang)`: `List<String>`, mã căn đang có người ở mà chưa có diện tích.
- `MaTheoCccd(String soCccd, Long tru)`: `List<String>`, mã những người mang số này, trừ người có ID `tru`.

Lệnh hàng loạt:
- `DungTamTru(Collection<Long> nhanKhauIds, Long hoId, LocalDate ngay)`: dừng mọi đợt còn hiệu lực của những người này tại hộ, trả số đợt. Danh sách rỗng thì không làm gì. Phải đang giữ những người đó.

## Service
### `cudan.service.HoService`
- `Ho lay(Long id)`: để xem; 404 nếu không có.
- `Ho tao(HoForm f)`, `Ho capNhat(Long id, HoForm f)`: thêm, sửa hộ.

### `cudan.service.BienDongHoService`
- `Ho doiChuHo(Long hoId, DoiChuHoForm f)`: cần quan hệ mới của mọi người còn lại.
- `Ho tachHo(Long hoId, TachHoForm f, String nguoiGhi)`: trả hộ mới.
- `Ho dongHo(Long hoId, DongHoForm f, String nguoiGhi)`: cả hộ chuyển đi; còn nợ thì từ chối.

### `cudan.service.NhapHoService`
- `Ho nhap(Long hoId, NhapHoForm f, String nguoiGhi)`: mọi người của hộ này sang hộ `hoDichId` rồi đóng hộ này; trả hộ nhận.

### `cudan.service.NhanKhauService`
- `NhanKhau them(Long hoId, NhanKhauForm f, String nguoiGhi)`, `NhanKhau sua(Long hoId, Long nhanKhauId, NhanKhauForm f)`: thêm, sửa người trong hộ.
- `NhanKhau chuyenDen(Long hoId, NhanKhauForm f, String nguoiGhi)`: người mới, hoặc người đã chuyển đi quay lại (cùng mã).
- `NhanKhau chuyenDi(Long hoId, Long nhanKhauId, ChuyenDiForm f, String nguoiGhi)`: chủ hộ chỉ đi được khi là người cuối cùng.

### `cudan.service.CanHoService`
- `CanHo lay(Long id)`, `CanHo tao(CanHoForm f)`, `CanHo capNhat(Long id, CanHoForm f)`: danh mục căn hộ.

### `cudan.service.TamTruService`
- `TamTruTamVang ghi(Long hoId, TamTruForm f, String nguoiGhi)`: từ chối nếu trùng thời gian.
- `TamTruTamVang ketThuc(Long hoId, Long id, DungTamTruForm f)`: dừng sớm một đợt.
- `String trangThai(Long nhanKhauId, LocalDate ngay)`: chữ để hiển thị, ví dụ "Thường trú".

### `cudan.service.SoBienDong`
- `void ghi(NhanKhau nk, Ho ho, LoaiBienDong loai, LocalDate ngay, String diaDiem, String nguoiGhi)`: thêm một dòng lịch sử. `diaDiem` là nơi đi hoặc nơi đến, tối đa 255 ký tự. Phải đang giữ cả người và hộ.
- `void chuyenHo(NhanKhau nk, Ho moi, String quanHe, LocalDate ngay, String noiDen, String noiTu, String nguoiGhi)`: đổi hộ cho một người và ghi cả hai dòng lịch sử. Phải đang giữ người và hai hộ.

### `cudan.service.LuatCuDan`
Mỗi thao tác một record luật, gắn bằng `@TheoLuat`. Thao tác mới thì thêm một record vào đây. Thao tác trên một hộ thì cài `TrenHo` (cần `DaLay d`, `Long hoId`): có sẵn luật "hộ đang hoạt động", `ho()` và `nguoi()`.
- `static String truocBienDongGanNhat(DbGateway db, String ngayNhap, Stream<NhanKhau> nguoi)`: câu báo nếu ngày này trước biến động gần nhất của ai đó. Mọi thao tác ghi `BienDong` đều cần luật này.
- `static String cccdDaCo(DbGateway db, String soCccd, Long tru)`: câu báo nếu người khác đã mang số này.

### `cudan.service.DieuKienDongHo`
- `long soKhoanConNo(Long hoId)`: số khoản phí chưa nộp đủ, không cần quyền xem công nợ. Muốn số này không tăng nữa thì phải đang `canSua` hộ, nên chỉ hỏi trong `@Luat`: `DieuKienDongHo dieuKien` là một thành phần của record.

## DTO
### `cudan.dto.HoDto`
- `static HoDto tu(Ho h)`: cần căn hộ đã nạp.

`QuanHeForm` (`nhanKhauId` bắt buộc, `quanHe` tối đa 50 ký tự): quan hệ của một người với chủ hộ. Chủ hộ ghi đúng `NhanKhau.CHU_HO`.

### `cudan.dto.QuanHeForm`
- `static Map<Long, String> theoNguoi(List<QuanHeForm> ds)`: quan hệ theo ID nhân khẩu; người khai hai lần thì lấy dòng sau.
