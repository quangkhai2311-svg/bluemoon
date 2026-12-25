# Ma trận tiêu chí chấp nhận → test tự động

60/60 tiêu chí chấp nhận của 18 user story có test tự động đạt (88 test khác nhau), theo lần chạy 25/12/2026 18:43.

Sinh bởi [tao_ma_tran_ac.py](tao_ma_tran_ac.py) từ kết quả surefire và vitest, không sửa tay. Các sheet *Kiểm thử AC* trong `docs/sprint-*/` là hồ sơ tại cuối từng sprint, một phần test ở đó đã được thay khi chuyển sang REST API + React.

| User story | AC | Nội dung | Test | Kết quả |
|---|---|---|---|---|
| US-001 | AC1 | Given mã căn hộ chưa có, When lưu căn hộ với diện tích lớn hơn 0, Then căn hộ có trong danh mục. | `CuDanTest.US001_CanHo.AC1_luuCanHoMoiVoiDienTichDuong` | Đạt |
| US-001 | AC2 | Given mã căn hộ đã có hoặc diện tích ≤ 0, When lưu, Then từ chối. | `CuDanTest.US001_CanHo.AC2_tuChoiDienTichKhongDuong`<br>`CuDanTest.US001_CanHo.AC2_tuChoiMaTrung` | Đạt |
| US-001 | AC3 | Given căn hộ đã có, When sửa diện tích, Then các kỳ lập sau dùng diện tích mới, kỳ đã lập không đổi. | `CuDanTest.US001_CanHo.AC3_suaDienTich`<br>`ThuPhiTest.US001_AC3_KyDaLapKhongDoi.suaDienTichThiKyDaLapGiuNguyenKyLapSauDungDienTichMoi` | Đạt |
| US-002 | AC1 | Given căn hộ có trong danh mục và mã hộ chưa có, When lưu hộ kèm người đại diện, Then tạo hộ gắn căn hộ đó. | `CuDanTest.US002_Ho.AC1_taoHoGanCanHo` | Đạt |
| US-002 | AC2 | Given mã hộ đã có, When lưu, Then từ chối, báo trùng. | `CuDanTest.US002_Ho.AC2_tuChoiMaHoTrung` | Đạt |
| US-002 | AC3 | Given thiếu mã hộ, căn hộ hoặc người đại diện, When lưu, Then từ chối, chỉ ra trường thiếu. | `CuDanTest.US002_Ho.AC3_chiRaTungTruongThieu` | Đạt |
| US-003 | AC1 | Given hộ tồn tại, When tìm theo mã hộ hoặc căn hộ, Then hiện đúng hộ đó. | `CuDanTest.US003_TimSuaHo.AC1_timTheoMaHoHoacCanHo` | Đạt |
| US-003 | AC2 | Given không hộ nào khớp, When tìm, Then báo không tìm thấy. | `CuDanTest.US003_TimSuaHo.AC2_khongKhopThiDanhSachRong`<br>`khong-tim-thay.test.jsx.US-003 AC2 Tìm hộ: hỏi không được thì báo lỗi, không nói là không có`<br>`khong-tim-thay.test.jsx.US-003 AC2 Tìm hộ: không ai khớp thì báo rõ`<br>`khong-tim-thay.test.jsx.US-003 AC2 Tìm hộ: đang chờ trả lời thì chưa kết luận` | Đạt |
| US-003 | AC3 | Given hộ tồn tại, When sửa người đại diện và lưu, Then thông tin hộ được cập nhật. | `CuDanTest.US003_TimSuaHo.AC3_suaNguoiDaiDien` | Đạt |
| US-003 | AC4 | Given đang sửa hộ, When xóa trống trường bắt buộc rồi lưu, Then từ chối, giữ dữ liệu cũ. | `CuDanTest.US003_TimSuaHo.AC4_xoaTrongTruongBatBuocThiTuChoiGiuDuLieuCu` | Đạt |
| US-003 | AC5 | Given dữ liệu theo NFR-002, When đo 100 lần tìm hộ, Then đạt ngưỡng của NFR-002. | `HieuNangTest.NFR002_timHo` | Đạt |
| US-004 | AC1 | Given hộ tồn tại, When thêm nhân khẩu đủ thông tin, Then lưu vào hộ. | `CuDanTest.US004_NhanKhau.AC1_themNhanKhauVaoHo` | Đạt |
| US-004 | AC2 | Given thiếu họ tên hoặc ngày sinh sai (tương lai, không tồn tại), When lưu, Then từ chối. | `CuDanTest.US004_NhanKhau.AC2_tuChoiNgaySinhKhongTonTai`<br>`CuDanTest.US004_NhanKhau.AC2_tuChoiNgaySinhTuongLai`<br>`CuDanTest.US004_NhanKhau.AC2_tuChoiThieuHoTen` | Đạt |
| US-004 | AC3 | Given mã nhân khẩu đã có, When thêm, Then từ chối. | `CuDanTest.US004_NhanKhau.AC3_tuChoiMaNhanKhauTrung` | Đạt |
| US-005 | AC1 | Given người đang ở hộ, When ghi chuyển đi, Then không còn trong danh sách đang ở, vẫn giữ lịch sử. | `CuDanTest.US005_BienDong.AC1_chuyenDiThiKhongConTrongDanhSachNhungGiuLichSu` | Đạt |
| US-005 | AC2 | Given hộ tồn tại, When ghi chuyển đến, Then người đó có trong danh sách hộ. | `CuDanTest.US005_BienDong.AC2_chuyenDenThiCoTrongDanhSachHo`<br>`CuDanTest.US005_BienDong.AC2_nguoiDaChuyenDiCoTheChuyenDenHoKhac` | Đạt |
| US-005 | AC3 | Given đã ghi biến động, When xem lịch sử, Then thấy loại biến động, ngày hiệu lực, người ghi. | `CuDanTest.US005_BienDong.AC3_lichSuCoLoaiNgayHieuLucNguoiGhi`<br>`BienDongHoTest.lichSuGhiDungHoLoaiNoiDiNoiDenVaNguoiGhi`<br>`NhapHoTest.lichSuGhiMotDongDiMotDongDenChoTungNguoi` | Đạt |
| US-006 | AC1 | Given nhân khẩu có hồ sơ, When ghi tạm trú có ngày bắt đầu và kết thúc, Then trong khoảng đó hiển thị Tạm trú. | `CuDanTest.US006_TamTruTamVang.AC1_trongKhoangThiHienTamTru` | Đạt |
| US-006 | AC2 | Given nhân khẩu đang thuộc hộ, When ghi tạm vắng có ngày bắt đầu và kết thúc, Then trong khoảng đó hiển thị Tạm vắng, vẫn thuộc hộ cũ. | `CuDanTest.US006_TamTruTamVang.AC2_tamVangVanThuocHoCu` | Đạt |
| US-006 | AC3 | Given ngày kết thúc trước ngày bắt đầu, When lưu, Then từ chối. | `CuDanTest.US006_TamTruTamVang.AC3_ngayKetThucTruocNgayBatDauThiTuChoi` | Đạt |
| US-007 | AC1 | Given có tiêu chí lọc (hộ, căn hộ, họ tên, loại cư trú), When tra cứu, Then hiện đúng các nhân khẩu khớp tiêu chí. | `TraCuuCuDanTest.US007_TraCuuXuatDanhSach.AC1_dongTamTruCoThoiHanVaNoiThuongTru`<br>`TraCuuCuDanTest.US007_TraCuuXuatDanhSach.AC1_hienDungNhanKhauKhopTieuChi` | Đạt |
| US-007 | AC2 | Given danh sách đã lọc, When xuất file, Then file có đúng các dòng và cột đang hiển thị. | `GoiApiNgauNhienTest.tepExcelKhopVoiTrang` | Đạt |
| US-007 | AC3 | Given không ai khớp tiêu chí, When tra cứu, Then báo không tìm thấy. | `TraCuuCuDanTest.US007_TraCuuXuatDanhSach.AC3_khongAiKhopThiTraDanhSachRong`<br>`khong-tim-thay.test.jsx.US-007 AC3 Tra cứu cư dân: hỏi không được thì báo lỗi, không nói là không có`<br>`khong-tim-thay.test.jsx.US-007 AC3 Tra cứu cư dân: không ai khớp thì báo rõ`<br>`khong-tim-thay.test.jsx.US-007 AC3 Tra cứu cư dân: đang chờ trả lời thì chưa kết luận`<br>`khong-tim-thay.test.jsx.US-007 AC3: đang có người mà lọc ra rỗng thì bảng cũ mất, thay bằng câu báo` | Đạt |
| US-008 | AC1 | Given mã khoản thu chưa có, When tạo và chọn bắt buộc hoặc tự nguyện, Then lưu đúng loại. | `ThuPhiTest.US008_KhoanThu.AC1_luuDungLoaiBatBuocHoacTuNguyen` | Đạt |
| US-008 | AC2 | Given đơn giá âm, When lưu, Then từ chối. | `ThuPhiTest.US008_KhoanThu.AC2_donGiaAmThiTuChoi` | Đạt |
| US-008 | AC3 | Given mã khoản thu trùng, When lưu, Then từ chối. | `ThuPhiTest.US008_KhoanThu.AC3_maTrungThiTuChoi` | Đạt |
| US-008 | AC4 | Given khoản thu tự nguyện, When mở đợt với ngày bắt đầu và ngày kết thúc, Then đợt nhận đóng góp trong khoảng thời gian đó. | `ThuPhiTest.US008_KhoanThu.AC4_dotCoNgayKetThucTruocNgayBatDauThiTuChoi`<br>`ThuPhiTest.US008_KhoanThu.AC4_dotNhanDongGopTrongKhoangThoiGian` | Đạt |
| US-009 | AC1 | Given hộ có diện tích và khoản thu có đơn giá, When lập kỳ, Then số phải thu bằng diện tích × đơn giá. | `ThuPhiTest.US009_LapKy.AC1_khoanCoDinhTheoHo`<br>`ThuPhiTest.US009_LapKy.AC1_lamTronDenDong`<br>`ThuPhiTest.US009_LapKy.AC1_soPhaiThuBangDienTichNhanDonGia` | Đạt |
| US-009 | AC2 | Given hộ đã có khoản trong kỳ, When lập lại, Then không tạo trùng. | `ThuPhiTest.US009_LapKy.AC2_lapLaiKhongDoiSoDaThu`<br>`ThuPhiTest.US009_LapKy.AC2_lapLaiKhongTaoTrung` | Đạt |
| US-009 | AC3 | Given hộ thiếu diện tích, When lập kỳ, Then đánh dấu chưa lập được, không ghi 0 đ. | `ThuPhiTest.US009_LapKy.AC3_thieuDienTichThiDanhDauChuaLapDuoc` | Đạt |
| US-010 | AC1 | Given hộ còn thiếu tiền trong kỳ, When ghi một lần nộp, Then số còn thiếu giảm đúng bằng số vừa nộp. | `ThuPhiTest.US010_GhiNop.AC1_soConThieuGiamDungBangSoVuaNop` | Đạt |
| US-010 | AC2 | Given số tiền ≤ 0 hoặc không phải số, When lưu, Then từ chối. | `ThuPhiTest.US010_GhiNop.AC2_soTienKhongDuongHoacKhongPhaiSoThiTuChoi` | Đạt |
| US-010 | AC3 | Given hộ đã có lần nộp, When xem lịch sử, Then thấy hộ, khoản, kỳ, số tiền, người thu, thời điểm. | `ThuPhiTest.US010_GhiNop.AC3_lichSuCoHoKhoanKyTienNguoiThuThoiDiem` | Đạt |
| US-010 | AC4 | Given đang ghi một lần nộp, When việc lưu bị lỗi giữa chừng, Then không lần nộp nào được ghi và số còn thiếu giữ nguyên. | `GiaoDichNopTienTest.US010_AC4_loiGiuaChungThiKhongGhiGiVaSoConThieuGiuNguyen` | Đạt |
| US-010 | AC5 | Given số tiền vượt số còn thiếu, When lưu, Then từ chối. | `ThuPhiTest.US010_GhiNop.AC5_vuotSoConThieuThiTuChoi`<br>`GiaoDichNopTienTest.US010_AC5_haiLanNopKhacNhauCungLucKhongVuotSoConThieu` | Đạt |
| US-011 | AC1 | Given lần nộp đã lưu, When bấm lưu lại cùng lần nộp đó, Then không ghi thêm, số đã thu không đổi. | `ThuPhiTest.US011_ChongGhiTrung.AC1_luuLaiCungLanNopKhongGhiThem`<br>`GiaoDichNopTienTest.US011_haiLanLuuCungLucChiGhiMotLan` | Đạt |
| US-011 | AC2 | Given hai lần nộp khác nhau cùng số tiền, When lưu lần lượt, Then ghi đủ cả hai. | `ThuPhiTest.US011_ChongGhiTrung.AC2_haiLanNopKhacNhauCungSoTienDeuDuocGhi` | Đạt |
| US-012 | AC1 | Given đợt đóng góp đang mở, When ghi số tiền hộ đóng, Then lưu theo hộ và đợt. | `DongGopTest.US012_DongGop.AC1_dotDangMoThiLuuTheoHoVaDot` | Đạt |
| US-012 | AC2 | Given hộ không tham gia, When xem nợ, Then hộ không bị tính nợ. | `DongGopTest.US012_DongGop.AC2_hoKhongThamGiaKhongBiTinhNo` | Đạt |
| US-012 | AC3 | Given số tiền ≤ 0, When lưu, Then từ chối. | `DongGopTest.US012_DongGop.AC3_soTienKhongDuongHoacKhongPhaiSoThiTuChoi` | Đạt |
| US-012 | AC4 | Given đợt đóng góp đã kết thúc, When ghi đóng góp, Then từ chối. | `DongGopTest.US012_DongGop.AC4_dotDaKetThucThiTuChoi` | Đạt |
| US-013 | AC1 | Given giao dịch đã lưu, When xuất xác nhận, Then có mã giao dịch, hộ, khoản, số tiền, ngày, người thu. | `HoiQuyThuPhiTest.US013_AC1_giayXacNhanDuMaHoKhoanTienNgayNguoiThu` | Đạt |
| US-013 | AC2 | Given xác nhận đã xuất, When xuất lại, Then giữ nguyên mã và số tiền, không tạo giao dịch mới. | `NghiepVuMoRongApiTest.luongThuPhiDieuChinhHuyInBanSaoVaChotMoSoQuaHttp`<br>`HoiQuySuaLoiTest.lanNopDaHuyKhacNoiDungTra409VaBanSaoInPhieuChinhXac` | Đạt |
| US-014 | AC1 | Given hộ mới nộp một phần, When lọc, Then hiện hộ đó với số còn thiếu bằng số phải nộp trừ số đã nộp. | `CongNoThongKeTest.US014_LocHoConThieu.AC1_hoNopMotPhanHienVoiSoConThieuDung` | Đạt |
| US-014 | AC2 | Given hộ đã nộp đủ, When lọc, Then không hiện. | `CongNoThongKeTest.US014_LocHoConThieu.AC2_hoDaNopDuKhongHien` | Đạt |
| US-014 | AC3 | Given không hộ nào thiếu, When lọc, Then báo không có hộ còn thiếu. | `CongNoThongKeTest.US014_LocHoConThieu.AC3_khongHoNaoThieuThiDanhSachRong`<br>`khong-tim-thay.test.jsx.US-014 AC3 Hộ còn thiếu: hỏi không được thì báo lỗi, không nói là không có`<br>`khong-tim-thay.test.jsx.US-014 AC3 Hộ còn thiếu: không ai khớp thì báo rõ`<br>`khong-tim-thay.test.jsx.US-014 AC3 Hộ còn thiếu: đang chờ trả lời thì chưa kết luận` | Đạt |
| US-014 | AC4 | Given dữ liệu theo NFR-002, When đo 100 lần lọc, Then đạt ngưỡng của NFR-002. | `HieuNangTest.NFR002_locHoConThieu` | Đạt |
| US-015 | AC1 | Given các giao dịch trong khoảng chọn, When thống kê, Then tổng thực thu bằng tổng các giao dịch đó. | `CongNoThongKeTest.US015_ThongKeThucThu.AC1_tongThucThuBangTongCacGiaoDichTrongKhoang` | Đạt |
| US-015 | AC2 | Given giao dịch ngoài khoảng chọn, When thống kê, Then không cộng. | `CongNoThongKeTest.US015_ThongKeThucThu.AC2_giaoDichNgoaiKhoangKhongCong` | Đạt |
| US-015 | AC3 | Given có cả phí bắt buộc và đóng góp tự nguyện, When thống kê, Then tách riêng hai loại. | `CongNoThongKeTest.US015_ThongKeThucThu.AC3_tachRiengPhiBatBuocVaDongGopTuNguyen` | Đạt |
| US-016 | AC1 | Given tài khoản đang hoạt động và đúng mật khẩu, When đăng nhập, Then vào được hệ thống. | `Sprint1ApiTest.US016_dangNhapJwtVaChanChuaDangNhap` | Đạt |
| US-016 | AC2 | Given sai mật khẩu, When đăng nhập, Then từ chối, không nói sai ở trường nào. | `Sprint1ApiTest.US016_dangNhapJwtVaChanChuaDangNhap` | Đạt |
| US-016 | AC3 | Given chưa đăng nhập, When mở bất kỳ chức năng nào, Then yêu cầu đăng nhập. | `Sprint1ApiTest.US016_dangNhapJwtVaChanChuaDangNhap`<br>`GoiApiNgauNhienTest.khongDangNhapThiKhongVaoDuocApiNao` | Đạt |
| US-017 | AC1 | Given tên đăng nhập chưa có, When đăng ký tài khoản và chọn vai trò, Then tài khoản đăng nhập được với quyền của vai trò đó. | `Sprint1ApiTest.US017_phanQuyenVaKhoaTaiKhoanThuHoiJwtNgayLapTuc`<br>`RbacDongVaRollbackTest.taoVaiTroMoiVaThuHoiQuyenDongKhongCanSuaCode` | Đạt |
| US-017 | AC2 | Given tài khoản chỉ có quyền xem, When sửa dữ liệu, Then từ chối. | `Sprint1ApiTest.US017_phanQuyenVaKhoaTaiKhoanThuHoiJwtNgayLapTuc`<br>`GoiApiNgauNhienTest.nguoiChiXemKhongDoiDuocDongNao` | Đạt |
| US-017 | AC3 | Given tài khoản không có quyền xem, xuất hồ sơ cư dân, When yêu cầu, Then từ chối. | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi`<br>`GoiApiNgauNhienTest.tungVaiTroDungBangQuyenTrongReadme` | Đạt |
| US-017 | AC4 | Given tài khoản đang hoạt động, When quản trị viên khóa tài khoản, Then tài khoản không đăng nhập được nữa. | `Sprint1ApiTest.US017_phanQuyenVaKhoaTaiKhoanThuHoiJwtNgayLapTuc` | Đạt |
| US-018 | AC1 | Given đúng mật khẩu cũ, mật khẩu mới 8–64 ký tự, nhập lại khớp, When lưu, Then lần đăng nhập sau chỉ mật khẩu mới dùng được. | `CaNhanTest.US018_DoiMatKhauThongTinCaNhan.AC1_doDaiBienTam8Va64KyTuDuocNhan`<br>`CaNhanTest.US018_DoiMatKhauThongTinCaNhan.AC1_doiThanhCongThiLanSauChiMatKhauMoiKhop`<br>`HoiQuySuaLoiTest.doiMatKhauTraTokenMoiGhiNhatKyVaThuHoiTokenCu` | Đạt |
| US-018 | AC2 | Given sai mật khẩu cũ, nhập lại không khớp hoặc mật khẩu mới ngoài 8–64 ký tự, When lưu, Then từ chối. | `CaNhanTest.US018_DoiMatKhauThongTinCaNhan.AC2_saiMatKhauCuNhapLaiKhongKhopHoacDoDaiSaiThiTuChoi` | Đạt |
| US-018 | AC3 | Given đang đăng nhập, When sửa họ tên, số điện thoại và lưu, Then thông tin cá nhân được cập nhật. | `CaNhanTest.US018_DoiMatKhauThongTinCaNhan.AC3_hoTenTrongHoacSoDienThoaiSaiThiTuChoiGiuDuLieuCu`<br>`CaNhanTest.US018_DoiMatKhauThongTinCaNhan.AC3_suaHoTenSoDienThoai` | Đạt |
