# Hàm của module thuphi: khoản thu, kỳ thu, nộp tiền, đóng góp

`KhoanThu` bắt buộc → `KyThu` theo tháng → `KhoanPhaiThu` của từng hộ → `LanNop` (phiếu thu). `KhoanThu` tự nguyện → `DotDongGop` → `DongGop`.

Luật tiền:
- `soDaThu` của khoản luôn bằng tổng phiếu hợp lệ và không vượt `soPhaiThu`. Sửa phiếu thì sửa cả khoản trong cùng thao tác.
- Phiếu không sửa, không xóa cứng. Sai thì hủy kèm lý do, hoặc hủy rồi lập phiếu thay thế.
- Kỳ đã chốt thì không ghi, hủy, điều chỉnh gì nữa.
- Người dùng có thể bấm Lưu hai lần, nên mỗi lần ghi tiền có `maPhien`. Thứ tự: `db.lay` khoản → tìm `maPhien` → đã có thì trả `cu.guiLai(moi)` → chưa có thì mới `p.nopThem(...)` hoặc `dot.nhanDongGopMoi(...)`. Vì vậy "còn thiếu bao nhiêu", "đợt còn mở không" nằm trong hai hàm entity đó, không viết thành `@Luat`: lần đầu thành công có thể đã làm chúng đổi.

`DbGateway` tự giữ dòng cha (`@KhoaCung`): lấy `LanNop` để sửa thì giữ luôn `KhoanPhaiThu` để sửa; lấy `KhoanPhaiThu` để sửa thì trạng thái chốt của `KyThu` là mới nhất. Có ID phiếu là đủ, lấy khoản và kỳ qua `getKhoanPhaiThu()`, `getKyThu()`.

## Entity
### `thuphi.entity.KhoanThu`
- `Long getId()`, `String getMaKhoanThu()`, `String getTenKhoanThu()`, `CachTinh getCachTinh()`: thông tin khoản.
- `boolean isBatBuoc()`, `boolean isNgungApDung()`: khoản bắt buộc lập kỳ, tự nguyện mở đợt.
- `BigDecimal donGiaTai(LocalDate ngay)`: đơn giá áp dụng vào ngày đó.
- `BigDecimal donGiaLapKy(LocalDate dauThang)`: như trên, 400 nếu là khoản tự nguyện.
- `String lyDoKhongThuTheoKy()`, `String lyDoNgungApDung()`: null nếu được; dùng trong `@Luat`.

### `thuphi.entity.KyThu`
- `Long getId()`, `KhoanThu getKhoanThu()`, `int getNam()`, `int getThang()`, `LocalDate getHanNop()`: thông tin kỳ.
- `BigDecimal getDonGia()`, `CachTinh getCachTinh()`: chụp lúc lập kỳ, không đổi theo khoản thu.
- `boolean isDaChot()`, `void chot(String nguoiChot, LocalDateTime luc)`, `void moChot()`: đổi trạng thái chốt thì phải `canSua` kỳ và `khoaHet` mọi khoản của kỳ. 400 nếu đã ở trạng thái đó.
- `String lyDoDaChot(String viec)`: null khi còn mở, không thì "… đã chốt sổ, không thể {viec}"; dùng trong `@Luat`.

### `thuphi.entity.KhoanPhaiThu`
- `Long getId()`, `KyThu getKyThu()`, `Ho getHo()`: một hộ trong một kỳ có đúng một dòng.
- `BigDecimal getSoPhaiThu()`, `BigDecimal getSoConThieu()`: null khi chưa lập được vì căn hộ thiếu diện tích.
- `BigDecimal getSoDaThu()`, `boolean isDaLap()`, `boolean isDaNopDu()`: tình trạng thu.
- `void congSoDaThu(BigDecimal soTien)`, `void truSoDaThu(BigDecimal soTien)`: cộng, trừ số đã thu. Không tự kiểm tra; nộp mới thì dùng `nopThem`.
- `void nopThem(BigDecimal soTien)`: hộ nộp thêm; 400 nếu kỳ đã chốt, chưa lập được, đã đủ hoặc vượt số còn thiếu.
- `void dieuChinh(BigDecimal soMoi, String lyDo)`: đổi số phải thu, giữ lại số tính ban đầu; 400 nếu kỳ đã chốt hoặc thấp hơn số đã nộp.
- `static String lyDoChanNop(boolean kyDaChot, TrangThaiPhaiThu trangThai, BigDecimal conThieu)`: null nếu được nộp.

### `thuphi.entity.GiaoDichThu`
Lớp cha của `LanNop` và `DongGop`: mọi thứ chung của một lần thu tiền. Mỗi loại vẫn có bảng riêng.
- `Long getId()`, `String getMaPhien()`, `BigDecimal getSoTien()`, `String getNguoiThu()`, `LocalDateTime getThoiDiem()`, `String getGhiChu()`, `HinhThucThanhToan getHinhThuc()`: nội dung phiếu.
- `boolean isDaHuy()`, `void huy(String lyDo, String nguoiHuy, LocalDateTime luc)`: chỉ đánh dấu. Với `LanNop` phải tự gọi `truSoDaThu` trên khoản.

### `thuphi.entity.LanNop`
- `LanNop(String maPhien, KhoanPhaiThu khoanPhaiThu, BigDecimal soTien, String nguoiNop, String nguoiThu, LocalDateTime thoiDiem, String ghiChu, String tenNguoiThu, HinhThucThanhToan hinhThuc)`: phiếu mới; chụp luôn tên chủ hộ.
- `KhoanPhaiThu getKhoanPhaiThu()`, `String getNguoiNop()`: nộp cho khoản nào, ai nộp.
- `String getMaGiaoDich()`: mã in trên giấy, có sau khi đã lưu.
- `LanNop guiLai(LanNop moi)`: `maPhien` đã có. Trả lại phiếu này; 409 nếu nội dung khác, 400 nếu phiếu đã hủy.
- `LanNop thayThe(String maPhien, BigDecimal soTienMoi, HinhThucThanhToan hinhThucMoi, String ghiChuMoi)`: phiếu thay thế, giữ ngày thu và người thu gốc.

### `thuphi.entity.DongGop`
- `DotDongGop getDotDongGop()`, `Ho getHo()`: phiếu đóng góp, không có số phải thu.
- `DongGop guiLai(DongGop moi)`: như phiếu thu.

### `thuphi.entity.DotDongGop`
- `KhoanThu getKhoanThu()`, `LocalDate getNgayBatDau()`, `LocalDate getNgayKetThuc()`, `boolean dangNhanDongGop(LocalDate ngay)`: đợt đóng góp.
- `DongGop nhanDongGopMoi(DongGop moi, LocalDate ngay)`: trả lại `moi` để `db.them`; 400 nếu đợt chưa bắt đầu, đã kết thúc, hoặc hộ đã đóng.

### `thuphi.entity.CachTinh`
- Giá trị `THEO_DIEN_TICH`, `THEO_HO`

### `thuphi.entity.HinhThucThanhToan`
- Giá trị `TIEN_MAT`, `CHUYEN_KHOAN`

### `thuphi.entity.TrangThaiGiaoDich`
- Giá trị `HOP_LE`, `DA_HUY`

## Câu hỏi và lệnh, dùng với `db.hoi`, `db.chay`
`khoanThuId` null nghĩa là mọi khoản.

### `thuphi.truyvan.HoiThuPhi`
Có hay không (`Boolean`):
- `MaKhoanThuDaCo(String ma)`: mã đã dùng, cho `@KhongTrung`.
- `KhoanThuCoKy(Long khoanThuId)`, `CoKyTuThang(Long khoanThuId, int nam, int thang)`, `CoKyTrongThang(int nam, int thang, Long khoanThuId)`: đã lập kỳ.
- `KyCoPhieuThu(Long kyThuId)`: kể cả phiếu đã hủy.

Chống ghi trùng:
- `LanNopTheoMaPhien(String maPhien)`, `DongGopTheoMaPhien(String maPhien)`: `Optional<LanNop>`, `Optional<DongGop>`.

Danh sách ID:
- `IdKy(Long khoanThuId, int nam, int thang)`: dùng trong `canSua(KyThu.class, …)`; rỗng nếu chưa lập.
- `IdKhoanCuaKy(Long kyThuId)`: dùng trong `khoaHet(KhoanPhaiThu.class, …)`.

Một con số (`Long`):
- `SoKhoanConNo(Long hoId)`: số khoản hộ chưa nộp đủ.
- `SoHoChuaLapDuoc(int nam, int thang, Long khoanThuId)`: hộ thiếu diện tích.

Entity để xem:
- `MoiKhoanThu()`, `DotCuaKhoanThu(Long khoanThuId)`, `DotDangMo(LocalDate ngay)`, `KyCuaKhoanThu(Long khoanThuId)`: `List<KhoanThu>`, `List<DotDongGop>`, `List<DotDongGop>`, `List<KyThu>`.
- `KhoanPhaiThuCuaKy(Long kyThuId)`, `KhoanPhaiThuCuaNhomHo(Long kyThuId, Collection<Long> hoIds)`, `KhoanCuaHoTrongKy(Long hoId, int nam, int thang)`, `NoTruocKy(Long hoId, int nam, int thang)`: `List<KhoanPhaiThu>`; `NoTruocKy` là khoản còn nợ của các kỳ trước tháng này.

DTO để hiển thị, báo cáo:
- `PhaiThuCuaHo(Long hoId)`, `TrangPhaiThuCuaKy(Long kyThuId, Pageable trang)`: `List<PhaiThuDto>`, `Slice<PhaiThuDto>`.
- `ConThieu(int nam, int thang, Long khoanThuId, LocalDate hanTruoc)`, `TrangConThieu(int nam, int thang, Long khoanThuId, LocalDate hanTruoc, Pageable trang)`: khoản còn thiếu. `hanTruoc` khác null thì chỉ lấy khoản có hạn nộp trước ngày đó.
- `LoConThieu(int nam, int thang, Long khoanThuId, LocalDate hanTruoc, String sauMaHo, String sauMaKhoan, Pageable trang)`: như trên, duyệt theo lô sau dòng có hai mã này.
- `TongConThieu(int nam, int thang, Long khoanThuId, LocalDate hanTruoc)`: `TongHopConThieu` gồm số hộ và tổng tiền.
- `TinhHinhThu(int nam, Integer thang, Long khoanThuId)`: `List<TinhHinhKy>`; `thang` null là cả năm.
- `LichSuNop(int soDong, long boQua)`, `LanNopCuaHo(Long hoId)`, `ThongTinLanNop(Long id)`: `List<LanNopDto>`, câu cuối là `Optional`.
- `DongGopCuaDot(Long dotId)`, `DongGopCuaHo(Long hoId)`, `ThongTinDongGop(Long id)`: `List<DongGopDto>`, câu cuối là `Optional`.
- `LoDongGopCuaDot(Long dotId, LocalDateTime luc, Long sauId, Pageable trang)`: duyệt theo lô.
- `ThucThuBatBuoc(LocalDateTime tu, LocalDateTime den)`, `ThucThuTuNguyen(LocalDateTime tu, LocalDateTime den)`: `List<DongThongKe>`, tính từ `tu` đến trước `den`.
- `ThucThuBatBuocTheoHinhThuc(LocalDateTime tu, LocalDateTime den)`, `ThucThuTuNguyenTheoHinhThuc(LocalDateTime tu, LocalDateTime den)`: `List<TongHinhThuc>`.

Lệnh hàng loạt. Chạy xong thì mọi entity đã nạp trước đó không dùng tiếp được, `db.tim` lại nếu cần:
- `ThemLoKhoan(List<KetQuaTinh> khoan)`: thêm nhanh cả lô, mỗi dòng lấy từ `KhoanPhaiThu.tinhChoHo(…)`. Phải đang giữ kỳ; máy không kiểm tra giúp.
- `XoaKhoanCuaKy(Long kyThuId)`, `XoaKy(Long kyThuId)`: xóa khoản trước, kỳ sau. Phải đang giữ kỳ cùng mọi khoản, và kỳ chưa có phiếu.

## Service
### `thuphi.service.NopTienService`
- `KetQuaGhiNop ghi(NopTienForm f, String nguoiThu)`: `ghiTrung` là true khi trả lại phiếu đã lưu.
- `LanNopDto huy(Long lanNopId, HuyGiaoDichForm f, String nguoiSua)`, `LanNopDto dieuChinh(Long lanNopId, DieuChinhGiaoDichForm f, String nguoiSua)`: sửa phiếu ghi nhầm. Hộ đã đóng thì chỉ Quản trị viên được làm, và khoản đó hiện lại là còn nợ để thu tiếp.
- `LanNopDto danhDauDaIn(Long lanNopId)`: trả trạng thái phiếu và số lần in trong cùng giao dịch.
- `LanNopDto layLanNopDto(Long id)`: để trả về controller.

### `thuphi.service.LuatThuPhi`
Mỗi thao tác một record luật, gắn bằng `@TheoLuat`. Thao tác trên một phiếu thu thì cài `TrenPhieuThu` (cần `DaLay d`, `QuyenSuaPhieu quyen`, `Long lanNopId`, `String nguoiSua`): có sẵn luật "được sửa phiếu này" và `lan()`.

### `thuphi.service.QuyenSuaPhieu`
Cùng gói. Chỉ người lập trong ngày, hoặc quản trị, được sửa phiếu; kỳ đã chốt thì không ai được.
- `String lyDoChan(LanNop lan, String nguoiSua)`, `String lyDoChan(DongGop d, String nguoiSua)`: null nếu được; dùng trong `@Luat`.
- `String tenNguoiThu(String tenDangNhap)`: họ tên để in trên phiếu.

### `thuphi.service.DongGopService`
- `KetQuaDongGop ghi(DongGopForm f, String nguoiThu)`, `DongGopDto huy(Long dongGopId, HuyGiaoDichForm f, String nguoiHuy)`, `DongGopDto danhDauDaIn(Long dongGopId)`: phiếu đóng góp.

### `thuphi.service.KhoanThuService`
- `KhoanThu lay(Long id)`: để xem; 404 nếu không có.
- `KhoanThu tao(KhoanThuForm f, String nguoiTao)`, `KhoanThu capNhat(Long id, SuaKhoanThuForm f)` (có `phienBan` thì đối chiếu với bản đang xem): đã có kỳ hoặc đợt thì không đổi tên được.
- `KhoanThu doiDonGia(Long id, DonGiaForm f, String nguoiDat)` (có `phienBan` thì đối chiếu với bản đang xem): áp dụng từ một tháng chưa lập kỳ.
- `DotDongGop moDot(Long khoanThuId, DotDongGopForm f, String nguoiMo)`: chỉ khoản tự nguyện.

### `thuphi.service.ChungTuService`
- `GiayXacNhanDto inXacNhanNopTien(Long id)`, `GiayXacNhanDto inXacNhanDongGop(Long id)`: dùng dữ liệu đọc trong giao dịch tăng lượt in, gồm trạng thái, lý do hủy và cờ bản sao. Người chỉ đọc lấy lại giấy qua GET và in bản sao, không tăng lượt.

### `thuphi.service.KyThuService`
- `XemTruocKy xemTruoc(Long khoanThuId, ThangNam ky)`: kỳ mới tính theo nhóm diện tích. Kỳ đã lập giữ số đã điều chỉnh, dùng giá chụp để bổ sung hộ còn thiếu theo lô khi kỳ chưa chốt.
- `KyThu lay(Long id)`: để xem; 404 nếu không có.
- `KetQuaLapKy lapKy(Long khoanThuId, KyThuForm f, String nguoiLap)`, `KetQuaLapKy lapLai(Long kyThuId)`: lập lại chỉ bổ sung hộ chưa có, hộ đã lập giữ nguyên.
- `void dieuChinhPhaiThu(Long id, DieuChinhPhaiThuForm f)` (có `phienBan` thì đối chiếu với bản đang xem): sửa số phải thu của một hộ. Hộ đã đóng thì chỉ Quản trị viên được làm.
- `void huyKy(Long kyThuId, HuyGiaoDichForm f)`: chỉ khi chưa chốt và chưa có phiếu.
- `KyThu chotKy(Long kyThuId, String nguoiChot)`, `KyThu moChotKy(Long kyThuId, String nguoiMo)`: mở lại chỉ dành cho quản trị.

### `thuphi.service.CongNoService`
- `List<TinhHinhKy> tinhHinh(int nam)`: phải thu, đã thu, còn thiếu từng kỳ trong năm.
- `ThongBaoPhiDto thongBaoPhi(Long hoId, int thang, int nam)`: phiếu báo phí gồm cả nợ kỳ trước.

## DTO
### `thuphi.dto.ThangNam`
- `ThangNam(int thang, int nam)`, `static ThangNam tu(Integer thang, Integer nam, Clock clock)`: một tháng thu; trống thì lấy tháng hiện tại. Tham số service phải gắn `@Valid`.
- `LocalDate dauThang()`: ngày 1 của tháng.

### `thuphi.entity.HinhThucThanhToan`
- `static HinhThucThanhToan tuChuoi(String s)`: trống thì là tiền mặt. Form đã có `@HinhThucHopLe` nên không nhận null.
