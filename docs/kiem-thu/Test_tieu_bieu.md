# Test tiêu biểu

Xếp theo thứ tự nên xem trước. Tên trong trang này được `TestTieuBieuTest` đối chiếu với mã nguồn, nên không thể trỏ vào test không có thật.

## 1. Hiệu năng (NFR-002)

Yêu cầu: ít nhất 95 trên 100 lần trả lời trong 2 giây, với 500 hộ và 12.000 lần nộp.

```bash
mvn test "-Dtest=HieuNangTest,HieuNangThucTeTest"
```

| Test | Đo gì |
|---|---|
| `HieuNangTest.NFR002_timHo` | Tìm hộ (US-003 AC5) |
| `HieuNangTest.NFR002_locHoConThieu` | Lọc hộ còn thiếu (US-014 AC4) |
| `HieuNangTest.NFR002_thongKeThucThu` | Thống kê thực thu cả năm (US-015) |
| `HieuNangTest.NFR002_xemCongNoCuaHo` | Mở khoản phải thu và lịch sử nộp của một hộ |
| `HieuNangTest.NFR002_lichSuNop` | Lịch sử nộp tiền, mỗi trang 200 phiếu |
| `HieuNangThucTeTest.benchmarkNhieuNguoiDungQuaTomcatThatVaMoPhongMangDia` | 20 người dùng cùng lúc qua HTTP thật, có và không có độ trễ mạng, đĩa mô phỏng |

Kết quả đo ngày 26/12/2026 trên một máy cá nhân, CSDL H2. Ba dòng đầu là thời gian trong máy chủ, hai dòng sau tính cả HTTP:

| Thao tác | Đạt | Trung vị | 95% nhanh hơn | Chậm nhất |
|---|---|---|---|---|
| Tìm hộ | 100/100 | dưới 1 ms | dưới 1 ms | dưới 1 ms |
| Lọc hộ còn thiếu | 100/100 | 1 ms | 1 ms | 2 ms |
| Thống kê thực thu cả năm | 100/100 | 33 ms | 44 ms | 53 ms |
| 20 người cùng lúc qua HTTP | 200/200 | 8 ms | 13 ms | 17 ms |
| 20 người cùng lúc, mô phỏng Internet và đĩa SSD | 200/200 | 40 ms | 45 ms | 47 ms |

## 2. Nhiều người dùng cùng lúc

| Test | Bảo đảm |
|---|---|
| `SongSongVaLanLuotTest.songSongPhaiGiongMotThuTuLanLuot` | Chạy song song phải ra kết quả giống một thứ tự chạy lần lượt |
| `TronThaoTacTest.khongDeadlockKhongLoiLaVaDuLieuVanDung` | Trộn mọi thao tác ghi: không lỗi lạ, dữ liệu vẫn đúng |
| `GiaoDichNopTienTest.US010_AC5_haiLanNopKhacNhauCungLucKhongVuotSoConThieu` | Hai người thu cùng một khoản không thu quá số còn thiếu |
| `GiaoDichNopTienTest.US011_haiLanLuuCungLucChiGhiMotLan` | Bấm lưu hai lần cùng lúc chỉ có một phiếu |
| `ChotSoVaSuaPhieuTest.chotSoPhaiChoLanNopDangGhiNenTongLucChotLaTongCuoiCung` | Chốt sổ chờ lần nộp đang ghi dở |

## 3. Tự tìm lỗi bằng thao tác ngẫu nhiên

| Test | Cách làm |
|---|---|
| `MoHinhThuPhiTest.giongCuonSo` | Thao tác thu phí ngẫu nhiên, so từng con số với một cuốn sổ viết riêng |
| `MoHinhCuDanTest.giongCuonSo` | Tương tự cho hộ, nhân khẩu, tạm trú |
| `GoiApiNgauNhienTest.khongLoi5xxVaKhongPhaBatBien` | Gọi mọi API với dữ liệu bất kỳ, không được có lỗi 500 |
| `gui-chac-chan.test.jsx` › thao tác, hỏng mạng và tải lại trang ngẫu nhiên: sổ luôn khớp đúng những lần người dùng muốn nộp | Rớt mạng lúc ghi tiền |

## 4. Phân quyền

| Test | Bảo đảm |
|---|---|
| `GoiApiNgauNhienTest.tungVaiTroDungBangQuyenTrongReadme` | Từng vai trò gọi được đúng những API ghi trong bảng quyền của README |
| `GoiApiNgauNhienTest.khongDangNhapThiKhongVaoDuocApiNao` | Chưa đăng nhập thì không API nào trả dữ liệu |
| `RbacDongVaRollbackTest.taoVaiTroMoiVaThuHoiQuyenDongKhongCanSuaCode` | Tạo vai trò mới, thu hồi quyền có hiệu lực ngay |

## 5. Tiêu chí chấp nhận

60 tiêu chí của 18 user story: [Ma_tran_AC_Test.md](Ma_tran_AC_Test.md).

## 6. Lỗi đã sửa và test giữ lỗi không quay lại

| Mã | Lỗi | Test |
|---|---|---|
| BUG-001 | Gửi form khi không có quyền thì ra lỗi 405 | `GoiApiNgauNhienTest.nguoiChiXemKhongDoiDuocDongNao` |
| BUG-002 | Ghi được biến động có ngày trước biến động gần nhất | `CuDanTest.tuChoiNgayChuyenDiTruocNgayVaoHo` |
| BUG-004 | Tìm hộ có ký tự đặc biệt sai trên MySQL | `TraCuuCuDanTest.kyTuDacBietKhongThanhKyTuDaiDien` |
| BUG-008 | Xem khoản tự nguyện bị lỗi 500 | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` |
| BUG-010 | Tài khoản Chỉ xem xuất được Excel thống kê | `GoiApiNgauNhienTest.tungVaiTroDungBangQuyenTrongReadme` |
| BUG-011 | Giấy xác nhận ghi tên người nộp vào ô Chủ hộ | `HoiQuyThuPhiTest.BUG011_giayXacNhanTachRoChuHoVaNguoiNop` |
| BUG-012 | Hai người tạo cùng mã một lúc thì một người gặp lỗi 500 | `HoiQuyThuPhiTest.BUG012_cungTaoMotMaThiChiMotNguoiDuocVaKhongAiGapLoi500` |
| BUG-013 | Chuỗi dài hơn cột bị lỗi 500 | `BangEntityDoDaiCotTest.moiAnnotationToiDaTrimDeuTroDungCotEntity`, `RangBuocDauVaoApiTest.bienMaCanHo20KyTu` |
| BUG-014 | Lỗi 404, 405 không có lời báo | `RangBuocDauVaoApiTest.duongDanKhongTonTaiTra404Json`, `RangBuocDauVaoApiTest.saiPhuongThucTra405Json` |
| BUG-015 | Đếm sai số hộ chưa lập được khoản thu | `ThuPhiTest.AC3_thieuDienTichThiDanhDauChuaLapDuoc`, `ui-regression.test.jsx` › CongNoPage: hiển thị cảnh báo khi có hộ CHUA_LAP_DUOC và ds rỗng (không báo xanh sai) |
| BUG-016 | Bộ lọc ngày lệch một ngày vào đầu ngày | `ui-regression.test.jsx` › ThongKePage: dùng ngày giờ địa phương và không áp dụng bộ lọc đang gõ khi Live update đến |
| BUG-017 | Danh sách công nợ và dòng tổng lệch nhau khi có người đang nộp | `HoiQuyThuPhiTest.BUG017_congNoVaTongTienKhopNhauDuCoNguoiNopChenGiua` |
| BUG-018 | Kết quả lọc cũ về muộn đè lên kết quả mới | `tra-loi-cham.test.jsx` › đổi từ hộ này sang hộ khác: không hiện dữ liệu hộ cũ dưới địa chỉ hộ mới |
| BUG-019 | Trang cuối vẫn hiện nút Trang sau | `ui-regression.test.jsx` › CongNoPage: không hiện nút Trang sau khi coTrangSau=false dù đủ 100 dòng |
| BUG-020 | Sửa họ tên của mình thì bị đăng xuất | `GoiApiNgauNhienTest.suaHoSoThiVanDangNhapConDoiQuyenHayMatKhauThiKhong` |
| BUG-021 | Kỳ lập khi chưa có hộ thì mất khỏi tình hình thu | `MoHinhThuPhiTest.kyChuaCoHoVanHienTrongTinhHinhThu` |
| BUG-022 | Một hộ có hai chủ hộ | `LuatHiemGapTest.hoDaCoChuHoThiKhongDuongNaoThemDuocChuHoNua` |
| BUG-023 | Nhiều máy chủ cùng khởi động làm hỏng lược đồ | `NangCapCsdlTest.nhieuMayKhoiDongLechNhau` |
| BUG-024 | Tài khoản bị khóa vẫn dùng được ở máy chủ khác khi Redis lỗi | `XoaCacheTrongCumTest.xoaLucMatRedisThiGuiBuKhiCoLai` |
| BUG-025 | Lập kỳ trộn diện tích cũ với mới | `LapKyNhieuHoTest.moiKyLaAnhChupMotThoiDiem` |
| BUG-026 | Màn hình hộ không hiện hạn tạm trú | `ui-regression.test.jsx` › hiện cư trú của từng người; không đọc được thì không bịa ra "Thường trú" |
| BUG-027 | Rớt mạng thoáng qua bị đẩy ra trang đăng nhập | `rot-mang.test.jsx` › mở trang đúng lúc rớt mạng thì được thử lại, không bắt đăng nhập lại |
| BUG-028 | Mất mạng khi đang ghi tiền thì có thể ghi trùng | `gui-chac-chan.test.jsx` › đã ghi nhưng mất trả lời, tải lại trang rồi gửi lại: chỉ có một phiếu |
| BUG-029 | Báo "Không tìm thấy" khi đang tải hoặc mất mạng | `khong-tim-thay.test.jsx` › US-007 AC3: đang có người mà lọc ra rỗng thì bảng cũ mất, thay bằng câu báo |
| BUG-030 | Thỉnh thoảng deadlock cả ba lần trên MySQL | `TronThaoTacTest.khongDeadlockKhongLoiLaVaDuLieuVanDung` |
| BUG-032 | Đọc, ghi được khi chưa ai đăng nhập | `ChuaDangNhapTest.khongMoDuocBangNao` |
| BUG-033 | Chuyển đến trước ngày lập hộ; ngày sinh sau ngày chuyển đến | `CuDanTest.khongChuyenDenTruocNgayLapHo`, `BienDongHoTest.khongSuaNgaySinhThanhSauBienDongDauTien` |
| BUG-034 | Quản trị viên không xem được tình trạng máy chủ | `HoiQuySuaLoiTest.actuatorNhanJwtQuanTriVaHealthKhongLoThongTinNoiBo` |
| BUG-035 | Rớt kết nối thì màn hình thôi tự cập nhật | `live.test.jsx` › vé chỉ dùng một lần: rớt kiểu nào cũng không để trình duyệt nối lại bằng vé cũ |
| BUG-036 | Mạng chậm tải tệp Excel lớn bị cụt | `MayKhachMatMangTest.khongNhanDuLieuThiBiBoConNhanChamThiVanDu`, `download.test.js` › từ chối lưu tệp Excel bị cắt giữa chừng dù HTTP trả 200 |
| BUG-038 | Tra cứu không có nơi đến của người đã chuyển đi | `MoHinhCuDanTest.giongCuonSo` |
| BUG-039 | Máy chủ trả thiếu phiếu thì trang quên lần nộp đang chờ | `audit-thiet-ke.test.jsx` › US-011: phản hồi 201 thiếu phiếu |
| BUG-040 | In được hai bản gốc của một phiếu | `audit-thiet-ke.test.jsx` › US-013: mất phản hồi lần in thứ hai không được in thêm bản gốc |
| BUG-041 | Đổi kỳ vẫn để phiếu báo phí của kỳ cũ | `audit-thiet-ke.test.jsx` › US-014: đổi kỳ phải bỏ phiếu kỳ trước |
| BUG-042 | So phiên bản và đọc tên bảng sai ở hai trường hợp hiếm | `AuditThietKeTest.doiChieuPhienBanCaKhiTimIdSauKhiGiuHo`, `AuditThietKeTest.phuThuocCachePhaiNhanRaCungMotBang` |
| BUG-043 | Lập kỳ tốn bộ nhớ theo số hộ | `AuditThietKeTest.lapKyChiGiuMotLoTrongPersistenceContext` |
| BUG-044 | Bấm Thông báo phí đúng lúc bảng vừa hiện thì phiếu không mở | `tra-loi-cham.test.jsx` › bấm Thông báo phí ngay khoảnh khắc bảng vừa hiện: phiếu vẫn mở |
| BUG-045 | Nộp xong mà form cũ vẫn nằm đó, lần nộp sau bị từ chối, khi khoản phải thu và hộ trùng số thứ tự | `giao-dien-chung.test.jsx` › mọi thứ trùng số thứ tự mà bấm qua lại vẫn không sót form cũ |
| BUG-046 | Bấm đúp nút "Thêm…" thì form mở rồi đóng ngay, trông như không bấm được | `chon-muc.test.jsx` › bấm đúp form vẫn mở, con trỏ ở ô đầu tiên |

Không có test riêng: BUG-003, BUG-007, BUG-037 là lỗi của chính bộ test; BUG-005, BUG-006 thuộc giao diện cũ đã bỏ;
BUG-009 chỉ sửa cấu hình. BUG-031 còn mở: hộ có khoản chưa lập được trong kỳ đã chốt thì phải mở chốt kỳ rồi mới đóng được hộ.
