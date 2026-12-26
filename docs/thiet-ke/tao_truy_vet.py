"""Sinh UserStory_ViTriCode.md: mỗi user story -> vị trí mã (REST API, Service, Repository, React UI, test).

Chạy từ gốc repo:  python3 docs/thiet-ke/tao_truy_vet.py
Số dòng được dò lại từ mã nguồn mỗi lần chạy, nên chạy lại sau khi sửa mã.
"""
import re
from pathlib import Path

GOC = Path(__file__).resolve().parents[2]
JAVA = GOC / "src/main/java/vn/edu/hust/bluemoon"
TEST = GOC / "src/test/java/vn/edu/hust/bluemoon"
UI = GOC / "frontend/src/pages"
OUT = Path(__file__).with_name("UserStory_ViTriCode.md")
REL = "../../"  # từ docs/thiet-ke về gốc repo

# (mã, tên, epic, sprint, SP, ưu tiên, vai trò, [mã], [test], [màn hình React])
# Mỗi mục mã: "goi/Lop" (cả lớp), "goi/Lop.phuongThuc", "goi/Lop=chuỗi cần tìm".
US = [
    ("US-001", "Quản lý căn hộ", "E1", 1, 3, "Must", "Cán bộ cư dân",
     ["api/cudan/CanHoApiController.danhSach", "api/cudan/CanHoApiController.them", "api/cudan/CanHoApiController.sua",
      "cudan/service/CanHoService.tao", "cudan/service/CanHoService.capNhat", "cudan/entity/CanHo", "cudan/repo/CanHoRepository", "cudan/dto/CanHoForm"],
     ["CuDanTest.US001_CanHo", "ThuPhiTest.US001_AC3_KyDaLapKhongDoi", "Sprint1ApiTest"], ["CanHoPage"]),
    ("US-002", "Thêm hộ", "E1", 1, 2, "Must", "Cán bộ cư dân",
     ["api/cudan/HoApiController.them", "api/cudan/HoApiController.chiTiet",
      "cudan/service/HoService.tao", "cudan/entity/Ho", "cudan/repo/HoRepository.existsByMaHoIgnoreCase", "cudan/dto/HoForm"],
     ["CuDanTest.US002_Ho", "Sprint1ApiTest"], ["HoListPage", "HoDetailPage"]),
    ("US-003", "Tìm, sửa hộ", "E1", 2, 3, "Should", "Cán bộ cư dân",
     ["api/cudan/HoApiController.danhSach", "api/cudan/HoApiController.sua",
      "cudan/service/HoService.capNhat", "cudan/repo/HoRepository.timKiemDto", "chung/Chuoi.mauChua"],
     ["CuDanTest.US003_TimSuaHo", "Sprint1ApiTest", "HieuNangTest.NFR002_timHo"], ["HoListPage", "HoDetailPage"]),
    ("US-004", "Thêm nhân khẩu", "E1", 1, 2, "Must", "Cán bộ cư dân",
     ["api/cudan/HoApiController.themNhanKhau", "cudan/service/NhanKhauService.them", "cudan/service/NhanKhauService.dangO", "cudan/entity/NhanKhau",
      "cudan/repo/NhanKhauRepository", "cudan/dto/NhanKhauForm"],
     ["CuDanTest.US004_NhanKhau", "Sprint1ApiTest"], ["HoDetailPage"]),
    ("US-005", "Ghi chuyển đến, chuyển đi", "E1", 1, 3, "Must", "Cán bộ cư dân",
     ["api/cudan/HoApiController.chuyenDen", "api/cudan/HoApiController.chuyenDi", "cudan/service/NhanKhauService.chuyenDen",
      "cudan/service/NhanKhauService.chuyenDi", "cudan/service/SoBienDong.ghi", "cudan/entity/BienDong", "cudan/entity/LoaiBienDong",
      "cudan/repo/BienDongRepository", "cudan/dto/ChuyenDiForm", "cudan/entity/TrangThaiCuTru"],
     ["CuDanTest.US005_BienDong"], ["HoDetailPage"]),
    ("US-006", "Ghi tạm trú, tạm vắng", "E1", 2, 3, "Should", "Cán bộ cư dân",
     ["api/cudan/CuDanMoRongApiController.dsTamTru", "api/cudan/CuDanMoRongApiController.ghiTamTru",
      "cudan/service/TamTruService.ghi", "cudan/service/TamTruService.cuTru",
      "cudan/entity/TamTruTamVang", "cudan/repo/TamTruTamVangRepository.giaoNhau",
      "cudan/entity/LoaiTamTru", "cudan/dto/TamTruForm"],
     ["CuDanTest.US006_TamTruTamVang", "Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi"], ["HoDetailPage"]),
    ("US-007", "Tra cứu, xuất danh sách cư dân", "E1", 3, 5, "Should", "Cán bộ cư dân",
     ["api/cudan/CuDanMoRongApiController.traCuu", "api/cudan/CuDanMoRongApiController.xuatExcel", "cudan/service/TraCuuService.traCuu", "cudan/service/TraCuuService.duyet",
      "cudan/repo/NhanKhauRepository.traCuuDto", "cudan/dto/TraCuuNhanKhauDto",
      "cudan/entity/LoaiCuTru", "chung/XuatExcel.ghiStream"],
     ["TraCuuCuDanTest.US007_TraCuuXuatDanhSach", "GoiApiNgauNhienTest.tepExcelKhopVoiTrang", "Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi"], ["TraCuuPage"]),
    ("US-008", "Tạo khoản thu, mở đợt đóng góp", "E2", 2, 3, "Must", "Cán bộ thu phí",
     ["api/thuphi/KhoanThuApiController.danhSach", "api/thuphi/KhoanThuApiController.tao", "api/thuphi/KhoanThuApiController.chiTiet",
      "api/thuphi/KhoanThuApiController.moDot", "thuphi/service/KhoanThuService.tao", "thuphi/service/KhoanThuService.moDot",
      "thuphi/entity/KhoanThu", "thuphi/entity/LoaiKhoanThu", "thuphi/entity/CachTinh", "thuphi/entity/DotDongGop", "thuphi/dto/KhoanThuForm",
      "thuphi/dto/DotDongGopForm", "thuphi/repo/KhoanThuRepository"],
     ["ThuPhiTest.US008_KhoanThu", "Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi"], ["KhoanThuPage"]),
    ("US-009", "Tính số phải thu theo kỳ", "E2", 2, 5, "Must", "Cán bộ thu phí",
     ["api/thuphi/KhoanThuApiController.lapKy", "api/thuphi/KhoanThuApiController.chiTietKy", "api/thuphi/KhoanThuApiController.lapLai",
      "thuphi/service/KyThuService.lapKy", "thuphi/service/KyThuService.lapLai", "thuphi/service/KyThuService.tinh", "thuphi/entity/KyThu",
      "thuphi/entity/KhoanPhaiThu.capNhatKetQuaTinh", "thuphi/entity/KhoanPhaiThu.chuaLapDuoc", "thuphi/dto/KetQuaLapKy", "thuphi/dto/KyThuForm", "thuphi/entity/TrangThaiPhaiThu"],
     ["ThuPhiTest.US009_LapKy", "Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi"], ["KhoanThuPage"]),
    ("US-010", "Ghi lần nộp", "E3", 2, 5, "Must", "Thủ quỹ",
     ["api/thuphi/NopTienDongGopApiController.lichSuGanDay", "api/thuphi/NopTienDongGopApiController.thuPhiCuaHo",
      "api/thuphi/NopTienDongGopApiController.ghiNop", "api/thuphi/NopTienDongGopApiController.chiTietLanNop",
      "thuphi/service/NopTienService.ghi", "thuphi/service/LuatThuPhi.NopTien", "thuphi/entity/KhoanPhaiThu.nopThem",
      "thuphi/entity/KhoanPhaiThu.getSoConThieu", "thuphi/entity/LanNop", "thuphi/dto/LanNopDto", "thuphi/dto/NopTienForm",
      "thuphi/dto/KetQuaGhiNop", "chung/SoTien.doc"],
     ["ThuPhiTest.US010_GhiNop", "GiaoDichNopTienTest.US010_AC4_loiGiuaChungThiKhongGhiGiVaSoConThieuGiuNguyen",
      "GiaoDichNopTienTest.US010_AC5_haiLanNopKhacNhauCungLucKhongVuotSoConThieu", "Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi"],
     ["NopTienPage"]),
    ("US-011", "Chống ghi trùng lần nộp", "E3", 2, 3, "Must", "Thủ quỹ",
     ["api/thuphi/NopTienDongGopApiController.ghiNop", "thuphi/service/NopTienService.ghi",
      "thuphi/repo/LanNopRepository.findByMaPhien", "thuphi/entity/GiaoDichThu=private String maPhien"],
     ["ThuPhiTest.US011_ChongGhiTrung", "GiaoDichNopTienTest.US011_haiLanLuuCungLucChiGhiMotLan"], ["NopTienPage"]),
    ("US-012", "Ghi đóng góp tự nguyện", "E3", 3, 2, "Must", "Thủ quỹ",
     ["api/thuphi/NopTienDongGopApiController.dotDangMo", "api/thuphi/NopTienDongGopApiController.chiTietDot",
      "api/thuphi/NopTienDongGopApiController.ghiDongGop",
      "thuphi/service/DongGopService.ghi", "thuphi/service/DongGopService.chiTietDot", "thuphi/entity/DongGop", "thuphi/dto/DongGopDto",
      "thuphi/repo/DongGopRepository", "thuphi/repo/DotDongGopRepository", "thuphi/dto/DongGopForm", "thuphi/dto/KetQuaDongGop"],
     ["DongGopTest.US012_DongGop", "Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi"], ["NopTienPage"]),
    ("US-013", "Xuất xác nhận giao dịch", "E3", 3, 2, "Should", "Thủ quỹ",
     ["api/thuphi/NopTienDongGopApiController.xacNhanNopTien", "api/thuphi/NopTienDongGopApiController.xacNhanDongGop",
      "thuphi/repo/LanNopRepository.layDto", "thuphi/repo/DongGopRepository.layDto", "chung/SoTien.bangChu"],
     ["HoiQuyThuPhiTest.US013_AC1_giayXacNhanDuMaHoKhoanTienNgayNguoiThu", "Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi"], ["NopTienPage"]),
    ("US-014", "Lọc hộ còn thiếu", "E4", 3, 5, "Must", "Cán bộ BQT",
     ["api/thuphi/CongNoThongKeApiController.locConThieu", "thuphi/service/CongNoService.locConThieu",
      "thuphi/repo/KhoanPhaiThuRepository.conThieuDto", "thuphi/repo/KhoanPhaiThuRepository.demChuaLapDuoc", "thuphi/repo/KyThuRepository.coKy"],
     ["CongNoThongKeTest.US014_LocHoConThieu", "HieuNangTest.NFR002_locHoConThieu",
      "Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi"], ["CongNoPage"]),
    ("US-015", "Thống kê thực thu", "E4", 3, 3, "Must", "Cán bộ BQT",
     ["api/thuphi/CongNoThongKeApiController.thongKe", "api/thuphi/CongNoThongKeApiController.xuatExcel", "thuphi/service/ThongKeService.thongKe",
      "thuphi/repo/LanNopRepository.thongKe", "thuphi/repo/DongGopRepository.thongKe", "thuphi/dto/DongThongKe", "chung/XuatExcel.ghiStream"],
     ["CongNoThongKeTest.US015_ThongKeThucThu", "HieuNangTest.NFR002_thongKeThucThu",
      "Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi"], ["ThongKePage"]),
    ("US-016", "Đăng nhập", "E5", 1, 2, "Must", "Thành viên BQT",
     ["cauhinh/baomat/SecurityConfig.apiSecurityFilterChain", "api/taikhoan/AuthApiController.dangNhap", "api/taikhoan/AuthApiController.hienTai",
      "cauhinh/baomat/JwtService.taoToken", "cauhinh/baomat/JwtAuthFilter", "taikhoan/service/TaiKhoanCacheService.lay",
      "taikhoan/repo/TaiKhoanRepository.findByTenDangNhapIgnoreCase"],
     ["Sprint1ApiTest"], ["LoginPage", "DashboardPage"]),
    ("US-017", "Đăng ký tài khoản, phân quyền", "E5", 1, 5, "Must", "Quản trị viên",
     ["api/taikhoan/TaiKhoanApiController.danhSach", "api/taikhoan/TaiKhoanApiController.dangKy", "api/taikhoan/TaiKhoanApiController.doiVaiTro",
      "api/taikhoan/TaiKhoanApiController.khoa", "api/taikhoan/VaiTroApiController.danhSach", "api/taikhoan/VaiTroApiController.tao",
      "taikhoan/service/TaiKhoanService.dangKy", "taikhoan/service/TaiKhoanService.doiMaVaiTro",
      "taikhoan/service/TaiKhoanService.khoa", "taikhoan/service/VaiTroService.tao", "taikhoan/entity/TaiKhoan", "taikhoan/entity/VaiTro",
      "taikhoan/entity/VaiTroEntity", "cauhinh/baomat/QuyenChuoi", "cauhinh/db/DbGateway", "cauhinh/db/BaoVeTruyCapDbAspect",
      "taikhoan/service/KhoiTaoQuanTri.run"],
     ["RbacDongVaRollbackTest", "Sprint1ApiTest"], ["TaiKhoanPage"]),
    ("US-018", "Đổi mật khẩu, thông tin cá nhân", "E5", 3, 2, "Should", "Thành viên BQT",
     ["api/taikhoan/CaNhanApiController.thongTin", "api/taikhoan/CaNhanApiController.capNhatThongTin", "api/taikhoan/CaNhanApiController.doiMatKhau",
      "taikhoan/service/CaNhanService.doiMatKhau", "taikhoan/service/CaNhanService.capNhatThongTin", "taikhoan/dto/DoiMatKhauForm",
      "taikhoan/dto/ThongTinCaNhanForm"],
     ["CaNhanTest.US018_DoiMatKhauThongTinCaNhan", "Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi"], ["CaNhanPage"]),
]

EPIC = {"E1": "Quản lý cư dân", "E2": "Khoản thu và kỳ thu", "E3": "Thu phí", "E4": "Công nợ và thống kê",
        "E5": "Tài khoản và phân quyền"}
LOP_HINH = [("Controller", "Controller"), ("Service", "Service"), ("Repository", "Repository"), ("Form", "Form"), ("Dto", "DTO")]
_cache = {}


def lines(p):
    if p not in _cache:
        _cache[p] = p.read_text(encoding="utf-8").splitlines()
    return _cache[p]


def tim(p, sym):
    """Trả về số dòng (1-based) khai báo của sym trong tệp p."""
    ls = lines(p)
    if sym is None:
        pat = re.compile(r"^\s*(public\s+|abstract\s+|final\s+)*(class|interface|enum|record)\s+%s\b" % re.escape(p.stem))
    elif sym.startswith("="):
        key = sym[1:]
        for i, l in enumerate(ls, 1):
            if key in l:
                return i
        raise SystemExit("Không thấy %r trong %s" % (key, p))
    else:
        pat = re.compile(r"^\s*(?!return\b)[\w<>\[\],.? ]*[\w>\]]\s+%s\s*\(|^\s*(class|record)\s+%s\b" % (re.escape(sym), re.escape(sym)))
    for i, l in enumerate(ls, 1):
        if pat.search(l):
            return i
    raise SystemExit("Không thấy %s trong %s" % (sym, p))


def route(p, line):
    """Đường dẫn HTTP của phương thức controller (đọc @XxxMapping phía trên)."""
    ls = lines(p)
    lop = next(i for i, l in enumerate(ls) if re.search(r"\bclass\s+" + p.stem, l))
    base = ""
    for l in ls[:lop]:
        m = re.search(r'@RequestMapping\("([^"]*)"\)', l)
        if m:
            base = m.group(1)
    for j in range(line - 2, max(line - 6, lop), -1):
        m = re.search(r'@(Get|Post|Put|Patch|Delete|Request)Mapping(?:\("([^"]*)")?', ls[j])
        if m:
            verb = {"Get": "GET", "Post": "POST", "Put": "PUT", "Patch": "PATCH", "Delete": "DELETE", "Request": "GET/POST"}[m.group(1)]
            return "%s %s" % (verb, (base + (m.group(2) or "")) or "/")
    return ""


def tang(path):
    n = path.stem
    if "/cauhinh/" in str(path):
        return "Cấu hình"
    for suf, ten in LOP_HINH:
        if n.endswith(suf):
            return ten
    return "Miền / tiện ích"


def link(p, line=None):
    rel = REL + str(p.relative_to(GOC))
    return "%s#L%d" % (rel, line) if line else rel


def test_info(spec):
    if "." not in spec:
        p = TEST / (spec + ".java")
        ls = lines(p)
        n = sum(1 for t in ls if t.strip() == "@Test" or t.strip().startswith("@ParameterizedTest"))
        ln = next((i for i, l in enumerate(ls, 1) if re.search(r"\bclass\s+%s\b" % re.escape(spec), l)), 1)
        return p, ln, n
    cls, name = spec.split(".", 1)
    p = TEST / (cls + ".java")
    ls = lines(p)
    for i, l in enumerate(ls, 1):
        if re.search(r"\b(class|void)\s+%s\b" % re.escape(name), l):
            if "class" in l:
                ind = len(l) - len(l.lstrip())
                n, k = 0, i
                while k < len(ls):
                    t = ls[k]
                    if t.strip() and (len(t) - len(t.lstrip())) <= ind and t.strip().startswith("}"):
                        break
                    if t.strip() == "@Test" or t.strip().startswith("@ParameterizedTest"):
                        n += 1
                    k += 1
                return p, i, n
            return p, i, 1
    raise SystemExit("Không thấy test %s" % spec)


def main():
    out = []
    w = out.append
    w("# Truy vết User Story → vị trí mã nguồn (BlueMoon REST API + React)\n")
    w("> Tệp sinh tự động bởi `docs/thiet-ke/tao_truy_vet.py` từ mã nguồn hiện tại. Số dòng được dò lại mỗi lần chạy:")
    w("> sau khi sửa mã, chạy lại `python3 docs/thiet-ke/tao_truy_vet.py`. Bấm vào tên tệp để mở đúng dòng.\n")
    w("Gốc gói Java: `src/main/java/vn/edu/hust/bluemoon/` · Giao diện React: `frontend/src/pages/` · "
      "Test: `src/test/java/vn/edu/hust/bluemoon/`.\n")

    # Bảng tổng quan
    w("## 1. Tổng quan\n")
    w("| User story | Tên | Epic | Sprint | SP | Ưu tiên | REST API Controller | Service chính | Màn hình React | Số test |")
    w("|---|---|---|:-:|:-:|:-:|---|---|---|:-:|")
    tong_test = 0
    for us in US:
        ma, ten, ep, sp_, pt, ut, vai, code, tests, views = us
        ctrl = sorted({c.split(".")[0].split("=")[0].split("/")[-1] for c in code if "Controller" in c.split(".")[0]})
        svc = sorted({c.split(".")[0].split("=")[0].split("/")[-1] for c in code if c.split(".")[0].endswith("Service")})
        n = sum(test_info(t)[2] for t in tests)
        tong_test += n
        w("| [%s](#%s) | %s | %s | %d | %d | %s | %s | %s | %s | %d |" % (
            ma, ma.lower(), ten, ep, sp_, pt, ut, ", ".join(ctrl) or "–", ", ".join(svc) or "–",
            ", ".join("`%s.jsx`" % v for v in views), n))
    w("\nTổng: 18 user story, %d SP. Cột *Số test* đếm các `@Test` trong lớp/phương thức test mang mã user story "
      "(một test có thể phục vụ nhiều story)." % sum(u[4] for u in US))

    w("\n## 2. Chi tiết từng user story\n")
    for ep in EPIC:
        w("### %s – %s\n" % (ep, EPIC[ep]))
        for us in [u for u in US if u[2] == ep]:
            ma, ten, _, sp_, pt, ut, vai, code, tests, views = us
            w('<a id="%s"></a>\n#### %s · %s\n' % (ma.lower(), ma, ten))
            w("Vai trò: **%s** · Sprint %d · %d SP · %s\n" % (vai, sp_, pt, ut))
            w("| Tầng | Lớp / thành phần | Vị trí | Endpoint API |")
            w("|---|---|---|---|")
            for c in code:
                if "=" in c:
                    f, sym = c.split("=", 1)
                    sym = "=" + sym
                    hien = "%s (`%s`)" % (f.split("/")[-1], c.split("=", 1)[1])
                elif "." in c:
                    f, sym = c.split(".", 1)
                    hien = "%s.%s()" % (f.split("/")[-1], sym) if sym[0].islower() else "%s.%s" % (f.split("/")[-1], sym)
                else:
                    f, sym, hien = c, None, c.split("/")[-1]
                p = JAVA / (f + ".java")
                ln = tim(p, sym)
                r = route(p, ln) if p.stem.endswith("Controller") and sym and not sym.startswith("=") else ""
                w("| %s | `%s` | [%s:%d](%s) | %s |" % (tang(p), hien, p.relative_to(JAVA), ln, link(p, ln),
                                                       "`%s`" % r if r else ""))
            for v in views:
                p = UI / (v + ".jsx")
                assert p.exists(), p
                w("| Giao diện | `%s.jsx` | [frontend/src/pages/%s.jsx](%s) | |" % (v, v, link(p)))
            for t in tests:
                p, ln, n = test_info(t)
                w("| Test (%d) | `%s` | [%s:%d](%s) | |" % (n, t, p.name, ln, link(p, ln)))
            w("")

    # Ma trận ngược: tệp -> user story
    w("## 3. Ma trận ngược: tệp mã nguồn → user story\n")
    w("Dùng khi sửa một tệp để biết cần chạy lại test của những story nào.\n")
    rev = {}
    for us in US:
        for c in us[7]:
            f = c.split("=")[0].split(".")[0]
            rev.setdefault(f, set()).add(us[0])
    w("| Tệp | User story |")
    w("|---|---|")
    for f in sorted(rev):
        p = JAVA / (f + ".java")
        w("| [%s.java](%s) | %s |" % (f, link(p), ", ".join(sorted(rev[f]))))
    dung = {f.split("/")[0] + "/" + f.split("/")[-1] for f in rev}
    tat_ca = sorted(str(p.relative_to(JAVA))[:-5] for p in JAVA.rglob("*.java"))
    khong = [f for f in tat_ca if f not in dung]
    w("\nCác tệp không gắn trực tiếp với một story (hạ tầng dùng chung): " + ", ".join("`%s`" % f for f in khong) + ".")
    OUT.write_text("\n".join(out) + "\n", encoding="utf-8")
    print("Đã ghi", OUT.relative_to(GOC), "-", len(US), "user story,", tong_test, "lượt test")


if __name__ == "__main__":
    main()
