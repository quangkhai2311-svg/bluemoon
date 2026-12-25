"""Chạy 23 bước kịch bản UAT lần 2 (docs/sprint-3/BlueMoon_Sprint3_Backlog.xlsx) qua HTTP trên bản demo MỚI NẠP.
Không cần thư viện ngoài. Chạy: python3 docs/kiem-thu/chay_uat_lan_2.py http://127.0.0.1:8080
Ba bước đã cập nhật theo thay đổi sau ngày viết kịch bản (18/12): bước 3 có thêm cột Số CCCD; bước 12 người chỉ có quyền đọc
được xem nhưng không được in phiếu; bước 19 vai Chỉ xem không được xuất tệp (BUG-010).
Bước 8, 16 là test tự động (DongGopTest, HieuNangTest); bước 23 chỉ áp dụng khi UAT lần 1 có bước không đạt."""
import io, json, re, secrets, sys, uuid, zipfile, urllib.error, urllib.parse, urllib.request
from datetime import date
from pathlib import Path

GOC = sys.argv[1].rstrip("/")
if urllib.parse.urlparse(GOC).hostname not in ("127.0.0.1", "localhost"):
    sys.exit("Chỉ chạy trên bản demo ở máy mình")
MK = re.search(r'MAT_KHAU_DEMO = "([^"]+)"', (Path(__file__).resolve().parents[2] / "src/main/java/vn/edu/hust/bluemoon/khoitao/DuLieuMau.java").read_text()).group(1)
kq = []


def goi(duong, vai=None, than=None, cach=None, tho=False):
    dau = {"Content-Type": "application/json"}
    if vai:
        dau["Authorization"] = "Bearer " + TOKEN[vai]
    r = urllib.request.Request(GOC + duong, data=None if than is None else json.dumps(than).encode(), method=cach, headers=dau)
    try:
        with urllib.request.urlopen(r) as p:
            b = p.read()
            return p.status, b if tho else (json.loads(b) if b else None)
    except urllib.error.HTTPError as e:
        b = e.read()
        try:
            return e.code, json.loads(b)
        except ValueError:
            return e.code, b.decode(errors="replace")


def vao(ten, mk):
    return goi("/api/auth/login", than={"tenDangNhap": ten, "matKhau": mk})


def buoc(so, mo_ta, dung, thay):
    kq.append(bool(dung))
    print(f"{'ĐẠT      ' if dung else 'KHÔNG ĐẠT'} {so:>2}. {mo_ta} → {thay}")


def dong_excel(b):
    z = zipfile.ZipFile(io.BytesIO(b))
    return [[re.sub("<[^>]+>", "", o) for o in re.findall(r"<c[ >].*?</c>|<c [^>]*/>", d, re.S)]
            for d in re.findall(r"<row.*?</row>", z.read("xl/worksheets/sheet1.xml").decode(), re.S)]


def loi(r, o):
    return r[1].get("loi", {}).get(o) if isinstance(r[1], dict) else None


TOKEN = {}
for v in ("canbo", "canbothu", "thuquy", "xem"):
    TOKEN[v] = vao(v, MK)[1]["token"]
NK = "/api/nhan-khau?"
q = urllib.parse.quote

r = goi(NK + "maHo=H001", "canbo")[1]
c = [x for x in r if x["maNhanKhau"] == "NK003"][0]
buoc(1, "Tra cứu H001", [x["maNhanKhau"] for x in r] == ["NK001", "NK002", "NK003"] and c["loai"] == "TAM_VANG" and c["thoiHan"] and "Ký túc xá" in c["diaDiem"], f"{len(r)} người, NK003 {c['tenLoai']} ({c['diaDiem']})")
r = goi(NK + "loai=DA_CHUYEN_DI", "canbo")
r2 = r[1]
buoc(2, "Lọc đã chuyển đi", r[0] == 200 and [x["maNhanKhau"] for x in r2] == ["NK007"] and "Dịch Vọng" in (r2[0]["diaDiem"] or ""), [(x["hoTen"], x["diaDiem"]) for x in r2] if r[0] == 200 else r2)
s, b = goi("/api/nhan-khau/xuat?maHo=H001", "canbo", tho=True)
d = dong_excel(b)
buoc(3, "Xuất Excel H001", s == 200 and len(d) == 4 and len(d[0]) == 11 and d[1][0] == "NK001", f"{len(d[0])} cột, {len(d) - 1} dòng")
s, r = goi(NK + "hoTen=" + q("Không có ai"), "canbo")
buoc(4, "Tìm tên không có", s == 200 and r == [], "danh sách rỗng (câu báo do giao diện hiện)")
m = [goi("/api/nhan-khau/xuat", v)[0] for v in ("xem", "thuquy")]
buoc(5, "Xem, Thủ quỹ gọi địa chỉ xuất", m == [403, 403], m)

dot = goi("/api/dong-gop/dot-dang-mo", "thuquy")[1][0]
h5 = goi("/api/ho?q=H005", "thuquy")[1][0]["id"]
tong = lambda: goi("/api/thong-ke?tu=2026-12-01", "thuquy")[1]["tongTuNguyen"]
gop = lambda tien: goi("/api/dong-gop", "thuquy", {"dotId": dot["id"], "hoId": h5, "maPhien": str(uuid.uuid4()), "soTien": tien, "nguoiDong": "Lý Thu Trang", "hinhThuc": "TIEN_MAT"})
truoc = tong(); r = gop("150000"); sau = tong()
buoc(6, "H005 đóng góp 150.000", r[0] in (200, 201) and sau - truoc == 150000, f"HTTP {r[0]}, đợt tăng {sau - truoc}")
r = [gop("0"), gop("-50000")]
buoc(7, "Đóng góp 0 và -50.000", all(x[0] == 400 and loi(x, "soTien") for x in r) and tong() == sau, [loi(x, "soTien") for x in r])
h6 = goi("/api/ho?q=H006", "thuquy")[1][0]["id"]
cn = lambda: goi("/api/cong-no?thang=12&nam=2026", "canbothu")[1]["ds"]
no6 = [x["maKhoanThu"] for x in cn() if x["maHo"] == "H006"]
kh6 = json.dumps(goi(f"/api/nop-tien/ho/{h6}", "thuquy")[1])
buoc(9, "H006 không đóng góp", "QKH" not in no6 and '"QKH"' not in kh6, f"khoản còn thiếu của H006: {no6}")
ls = lambda: goi("/api/nop-tien", "thuquy")[1]
n = len(ls()); s, x = goi("/api/xac-nhan/nop-tien/2", "thuquy"); t = json.dumps(x, ensure_ascii=False)
buoc(10, "Giấy xác nhận NT-000002", s == 200 and all(k in t for k in ("NT-000002", "H002", "A202", "Phí dịch vụ", "Ba trăm nghìn", "Hoàng Thị Em")) and "300000" in t, "đủ mã, hộ, khoản, số tiền bằng chữ, người thu")
y = [goi("/api/xac-nhan/nop-tien/2", "thuquy")[1] for _ in range(2)]
buoc(11, "Mở lại giấy xác nhận 2 lần", y == [x, x] and len(ls()) == n, f"nội dung không đổi, lịch sử vẫn {n} dòng")
m = [goi("/api/xac-nhan/nop-tien/2/in", v, {})[0] for v in ("canbothu", "xem")]
buoc(12, "Cán bộ thu phí, Xem in giấy xác nhận", m == [403, 403], m)
z = [(x["soPhaiThu"], x["soDaThu"], x["soConThieu"]) for x in cn() if x["maHo"] == "H002" and x["maKhoanThu"] == "PDV"]
buoc(13, "Còn thiếu của H002", z == [(476000, 300000, 176000)], z)
z = [x["maKhoanThu"] for x in cn() if x["maHo"] == "H001"]
buoc(14, "H001 đã nộp đủ phí dịch vụ", z == ["PVS"], z)
r = goi("/api/cong-no?thang=11&nam=2026", "canbothu"); t = json.dumps(r[1], ensure_ascii=False)
buoc(15, "Tháng 11 chưa lập kỳ", r[0] == 200 and not r[1].get("ds"), t[:120])
r = goi("/api/thong-ke?tu=2026-12-01", "xem")[1]
buoc(17, "Thống kê từ 01/12", (r["tongBatBuoc"], r["tongTuNguyen"]) == (977500, 450000) and [x["tong"] for x in r["batBuoc"]] == [947500, 30000], f"bắt buộc {r['tongBatBuoc']}, tự nguyện {r['tongTuNguyen']}")
a = goi("/api/thong-ke?tu=2026-11-01&den=2026-11-30", "xem")[1]["tongCong"]; b2 = goi("/api/thong-ke?tu=2026-12-10&den=2026-12-01", "xem")
buoc(18, "Tháng 11; khoảng ngày ngược", a == 0 and b2[0] == 400, f"tổng {a}; {b2[1].get('loi') or b2[1].get('thongBao')}")
s18 = goi("/api/thong-ke/xuat?tu=2026-12-01", "xem", tho=True); s, b = goi("/api/thong-ke/xuat?tu=2026-12-01", "thuquy", tho=True)
d = dong_excel(b) if s == 200 else []
buoc(19, "Xuất Excel thống kê (Thủ quỹ; Xem bị chặn theo NFR-003)", s == 200 and d[-1][-1] in ("1427500", "1427500.0") and s18[0] == 403, f"dòng tổng {d[-1] if d else s}; vai Xem HTTP {s18[0]}")
a = goi("/api/ca-nhan/thong-tin", "thuquy", {"hoTen": "Hoàng Thị Em", "soDienThoai": "0912 345 678"}, "PUT"); b = goi("/api/ca-nhan/thong-tin", "thuquy", {"hoTen": " ", "soDienThoai": ""}, "PUT"); c = goi("/api/ca-nhan", "thuquy")[1]
buoc(20, "Sửa thông tin cá nhân", a[0] == 200 and b[0] == 400 and c["hoTen"] == "Hoàng Thị Em" and "345" in c["soDienThoai"], f"lần 2: {loi(b, 'hoTen')}; vẫn giữ {c['hoTen']}")
moi = secrets.token_urlsafe(12) + "a1"
doi = lambda cu, m, l: goi("/api/ca-nhan/mat-khau", "thuquy", {"matKhauCu": cu, "matKhauMoi": m, "nhapLai": l}, "PUT")
r = [doi("sai-mat-khau", moi, moi), doi(MK, "abc1234", "abc1234"), doi(MK, moi, moi + "x")]
buoc(21, "Đổi mật khẩu sai ba kiểu", all(x[0] == 400 for x in r) and [list(x[1]["loi"]) for x in r] == [["matKhauCu"], ["matKhauMoi"], ["nhapLai"]] and vao("thuquy", MK)[0] == 200, [x[1].get("loi") for x in r])
r = doi(MK, moi, moi); m = [vao("thuquy", MK)[0], vao("thuquy", moi)[0]]
buoc(22, "Đổi mật khẩu đúng", r[0] == 200 and m == [401, 200], f"mật khẩu cũ HTTP {m[0]}, mới HTTP {m[1]}")
print(f"\n{sum(kq)}/{len(kq)} bước đạt ngày {date.today():%d/%m/%Y}")
sys.exit(0 if all(kq) else 1)
