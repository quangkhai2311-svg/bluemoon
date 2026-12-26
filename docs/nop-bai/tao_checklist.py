"""Điền checklist nộp bài của Nhóm 31 (một thành viên) từ mẫu 20261_IT3180_Checklist_1_thanh_vien.xlsx.

Chạy:  python tao_checklist.py <mau.xlsx> <ket_qua.xlsx>
Mẫu có sẵn số liệu của người khác: mọi ô đó đều bị xóa trước khi điền. Email, video đọc từ docs/bao-cao/rieng.json (không commit).
Số liệu: mã nguồn và kết quả test ngày 26/12/2026.
"""
import copy
import json
import os
import sys

import openpyxl
from openpyxl.styles import PatternFill

MAU, RA = sys.argv[1:3]
REPO = "https://github.com/quangkhai2311-svg/bluemoon"
KHAI = "Trịnh Quang Khải"
CHO = PatternFill("solid", fgColor="FFF2CC")  # ô còn phải tự điền
BC = "BlueMoon_Bao_cao_v3.docx"  # nộp kèm, không để trên GitHub
_r = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "bao-cao", "rieng.json")
RIENG = json.load(open(_r, encoding="utf-8")) if os.path.exists(_r) else {}

wb = openpyxl.load_workbook(MAU)


def kieu(tu, toi):
    for a in ("font", "border", "fill", "number_format", "protection", "alignment"):
        setattr(toi, a, copy.copy(getattr(tu, a)))


def don(ws, so_dong):
    """Xóa dữ liệu của nhóm trong mẫu, giữ dòng tiêu đề."""
    for r in ws.iter_rows(min_row=2):
        for c in r:
            c.value = None
            c.comment = None
            c.hyperlink = None
    if ws.max_row > so_dong:
        ws.delete_rows(so_dong + 1, ws.max_row - so_dong)


# ---------------------------------------------------------------- Thành viên
ws = wb["Thành viên & Đóng góp"]
don(ws, 3)
ws.cell(1, 7, "Màn hình UI .jsx (tạo mới)")
ws.cell(1, 10, "Báo cáo kiểm thử")
MOT = [KHAI, "quangkhai2311-svg (tên commit: tqk)", RIENG.get("email") or "[Email]", "Thành viên duy nhất: PO, Scrum Master, BA, Dev backend, Dev giao diện, Tester",
       43, 77, 14, 16, 104, 1,
       "Làm toàn bộ dự án: 20 yêu cầu thô, 18 user story, 60 AC; 259 tệp Java, 14 trang React; 603 test máy chủ, 192 test giao diện; "
       "Docker, CI, tài liệu. Phần có AI hỗ trợ khai ở Phụ lục A của báo cáo (AI-001 … AI-016)"]
for c, x in enumerate(MOT, start=1):
    ws.cell(2, c, x)
if MOT[2] == "[Email]":
    ws.cell(2, 3).fill = CHO
ws.cell(3, 1, "Tổng cộng Nhóm 31")
ws.cell(3, 2, "1 thành viên")
for c in "EFGHIJ":
    ws[c + "3"] = f"=SUM({c}2:{c}2)"
ws.cell(3, 11, "Tệp test: 85 tệp Java, 19 tệp Vitest. Commit không tính commit gộp")

# ---------------------------------------------------------------- Commit, PR
ws = wb["Commits & PRs"]
PR = [
    ("Không qua PR", "2026-11-18 … 11-27", "0ea4cd0", "Sprint 1: tài khoản, căn hộ, hộ, nhân khẩu, biến động; gói cài đặt Windows", 3,
     "5ca75fe, 0ea4cd0, e0580fe", "US-001, 002, 004, 005, 016, 017"),
    ("PR #1", "2026-12-05", "32d9dbd", "Sprint 2: thu phí, tìm sửa hộ, tạm trú tạm vắng / sprint2/thu-phi", 5,
     "ef6baa4, 21db6cf, b87d0e8, 870c69a, 2639c5e", "US-003, 006, 008 … 011"),
    ("Không qua PR", "2026-12-20", "6cbc685", "Sprint 3; chuyển sang REST API + React", 1, "6cbc685", "US-007, 012 … 015, 018"),
    ("Không qua PR", "2026-12-21", "4756a4b", "Tách tầng entity, dto, repo, service; phân trang; sửa lỗi rà soát", 1, "4756a4b", "BUG-012 … BUG-019"),
    ("Không qua PR", "2026-12-21", "0cb4cc8", "Nhật ký kiểm toán, giới hạn đăng nhập, CI MySQL + Redis, cache", 4,
     "00dd930, 6411c97, 7e884b1, 0cb4cc8", "NFR-001, NFR-006"),
    ("Không qua PR", "2026-12-22", "7e4932b", "Hủy, điều chỉnh phiếu; chốt sổ kỳ thu; thông báo phí; test API và giao diện", 5,
     "9b961c8, 50dbd74, 1935eb1, a4e9ab4, 7e4932b", "US-010, 012, 013, 014"),
    ("Không qua PR", "2026-12-22", "afc51e6", "Thử thêm tầng gateway theo bảng (đã bỏ khi gộp ngày 25/12)", 1, "afc51e6", "KienTrucTest"),
    ("Không qua PR", "2026-12-22 … 12-24", "907b8d8", "DbGateway lo khóa, luật khai báo, tách, nhập, đóng hộ / kien-truc/chua-co-15-gateway", 5,
     "76e35ed, f27431e, 47688d2, 805ff81, 8807610", "NFR-004; BUG-020 … BUG-028"),
    ("Không qua PR", "2026-12-25", "907b8d8", "Kiểm tra lần đọc trước commit, chốt cache, hoàn thiện giao diện, quyền; tài liệu", 2,
     "65d976f, 94d72fd", "BUG-029, BUG-032 … BUG-035"),
    ("Không qua PR", "2026-12-25", "39c251c", "Sửa hai lỗi chỉ có trên CI Linux, một lỗi UAT, năm lỗi do Codex rà soát; hết deadlock khi lập kỳ; video demo, checklist", 5,
     "eb774d7, a96aec8, 2292610, 827f8f3, 39c251c", "BUG-030, BUG-036 … BUG-043"),
    ("Không qua PR", "2026-12-26", "efa8a27", "Tách các lớp dài, đặt lại tên cho rõ nghĩa, tách luật theo từng service, bỏ code lặp; giữ nguyên hành vi", 6,
     "8565cf7, 82f3f29, c63ad6c, f6e2023, a312a0b, efa8a27", "Quy tắc thiết kế; rà soát mã"),
    ("Không qua PR", "2026-12-26", "–", "Làm lại giao diện, trang Vai trò, phân trang 20 dòng; test hiệu năng chạy riêng trên CI; nối từng lỗi với test; gõ mã để chọn căn hộ; video demo mới; công thức tính phí theo mẫu Strategy", 5,
     "0a3b982, c7d6432, 10e7e8d, 0125ef0 và commit cuối trên main", "BUG-044 … BUG-046; US-017; NFR-002"),
]
don(ws, len(PR) + 1)
for i, d in enumerate(PR, start=2):
    for c, x in zip((1, 2, 3, 4, 6, 7, 8), d):
        ws.cell(i, c, x)
    ws.cell(i, 5, KHAI)

# ---------------------------------------------------------------- Checklist
ws = wb["Checklist"]
dau = {r: (ws.cell(r, 1).value, ws.cell(r, 2).value) for r in range(2, ws.max_row + 1)}
cao = {r: ws.row_dimensions[r].height for r in range(1, ws.max_row + 1)}
N = max(dau)
don(ws, N)
ws.cell(1, 6, KHAI)

# đầu mục: (yêu cầu, đã xong, ghi chú, vị trí)
D = {
    "Product Vision": (1, 1, "Tầm nhìn, mục tiêu MT-01 … MT-04, phạm vi v1.0 và ngoài phạm vi", BC + " (mục 1.1 – 1.3)"),
    "Product Backlog": (1, 1, "18 PBI ứng với 18 user story, 58 SP; Must 13, Should 5", BC + " (mục 2.5)"),
    "Sprint Backlogs": (3, 3, "Ba sprint, mỗi sprint có Sprint Backlog, Burndown, kiểm thử AC, kịch bản UAT",
                        "docs/sprint-1, docs/sprint-2, docs/sprint-3 (BlueMoon_SprintN_Backlog.xlsx)"),
    "User Stories": (18, 18, "18 user story, 60 tiêu chí chấp nhận Given/When/Then, từ 20 yêu cầu thô", BC + " (mục 2.4, Bảng 2.6)"),
    "Prototype / Wireframe": (14, 14, "14 trang React chạy được (đếm theo tệp *Page.jsx) và sơ đồ chuyển màn hình. Phác thảo tĩnh trước khi làm chỉ có 1 màn hình "
                              "(Ghi nộp tiền)", "frontend/src/pages/; docs/bao-cao/hinh/H6_5_chuyen_man_hinh.png, H6_6_phac_thao_ghi_nop.png"),
    "UML Diagrams": ("=COUNTIF(C8:C13,\">0\")", "=COUNTIF(D8:D13,\">0\")", "Đủ 6 loại bắt buộc; thêm biểu đồ gói, trạng thái, DFD. Vẽ từ mã, cập nhật 25/12/2026",
                     "docs/bao-cao/hinh/; docs/thiet-ke/so-do/"),
    "Use Case Diagram": (2, 2, "Tổng quan 15 use case; phân rã UC-011", "docs/bao-cao/hinh/H4_1_use_case_tong_quan.png, H4_2_phan_ra_uc011.png"),
    "Activity Diagram": (2, 2, "Quy trình thu phí; UC-011 Ghi nhận nộp phí", "docs/bao-cao/hinh/H2_1_quy_trinh_thu_phi.png; docs/thiet-ke/so-do/HD_ghi_nop_phi.png"),
    "Class Diagram": (2, 2, "Lớp phân tích toàn hệ thống; lớp thiết kế module thu phí", "docs/bao-cao/hinh/H5_2_lop_phan_tich.png, H6_3_lop_thiet_ke_thu_phi.png"),
    "Sequence Diagram": (1, 1, "UC-011 (nghiệp vụ chính). Các use case khác chưa có", "docs/bao-cao/hinh/H5_1_trinh_tu_uc011.png"),
    "Component Diagram": (1, 1, "Kèm biểu đồ gói Hình 6.2", "docs/bao-cao/hinh/H6_1_thanh_phan.png, H6_2_goi.png"),
    "Deployment Diagram": (1, 1, "Docker Compose: nginx, 2 máy chủ ứng dụng, MySQL, Redis", "docs/bao-cao/hinh/H6_7_trien_khai.png"),
    "Database ERD": (2, 2, "ERD khái niệm; lược đồ vật lý 16 bảng, đọc từ CSDL sau khi chạy Flyway V1 … V15", "docs/bao-cao/hinh/H5_3_erd_khai_niem.png, H6_4_luoc_do_csdl.png"),
    "Test": (None, None, "H2: 603 test máy chủ (592 đạt, 11 bỏ qua, 0 hỏng) và 192 test giao diện đạt. MySQL 8.4 + Redis 7: 604 test, 603 đạt, 1 bỏ qua, 0 hỏng. Nên xem trước: hiệu năng NFR-002, 100/100 lần dưới 2 giây",
             "docs/kiem-thu/Test_tieu_bieu.md; src/test/java; frontend/src/__tests__"),
    "Test plan": (1, 1, "Phạm vi, mức kiểm thử, môi trường, tiêu chí bắt đầu và kết thúc", BC + " (mục 8.1, Bảng 8.1)"),
    "Functional test case": (475, 473, "Đơn vị 165, chức năng 188, API 122. 2 test bỏ qua trên H2 vì cần MySQL hoặc chỉ chạy khi yêu cầu", "src/test/java; docs/kiem-thu/Ma_tran_AC_Test.xlsx"),
    "UI test case": (192, 192, "Vitest, Testing Library; 19 tệp", "frontend/src/__tests__"),
    "Integration test case": (128, 119, "Đồng thời, giao dịch, cache, nâng cấp CSDL, hiệu năng. 9 test bỏ qua trên H2 vì cần Redis thật, cần MySQL hoặc chỉ chạy khi yêu cầu", "src/test/java"),
    "Test scenario": (5, 5, "KB-01 … KB-05 đã viết, đã thử trên trình duyệt hoặc bằng test. UAT lần 2 chạy bằng script ngày 25/12: 20/20 bước đạt", BC + " (Bảng 8.4); docs/kiem-thu/UAT_lan_2_ket_qua.txt"),
    "Test data": (4, 4, "Dữ liệu tự tạo trong test; dữ liệu demo; 500 hộ, 12.000 lần nộp; trường hợp biên. Không có dữ liệu cá nhân thật",
                  "src/main/java/vn/edu/hust/bluemoon/khoitao/DuLieuMau.java; HieuNangTest.java; " + BC + " (Bảng 8.2)"),
    "Báo cáo kiểm thử": (1, 1, "Chương 8 của báo cáo", BC + " (Chương 8)"),
    "Test execution report": (1, 1, "Báo cáo ghi kết quả ngày 25/12/2026. Kết quả mới nhất ngày 26/12 ở GitHub Actions", BC + " (mục 8.5, Bảng C.1); " + REPO + "/actions"),
    "Bug report": (1, 1, "46 lỗi đáng kể: 45 đã sửa, 1 còn mở (BUG-031). Báo cáo ghi 43 lỗi, ba lỗi ngày 26/12 (BUG-044 … BUG-046) ở trang test", BC + " (Bảng 8.7); docs/kiem-thu/Test_tieu_bieu.md (mục 6)"),
    "Evidence": (1, 1, "Ma trận 60 tiêu chí chấp nhận → 93 test, sinh từ kết quả chạy thật", "docs/kiem-thu/Ma_tran_AC_Test.xlsx; Ma_tran_AC_Test.md"),
    "Regression checklist": (1, 1, "5 nhóm kiểm thử lại, có thời điểm và kết quả lần cuối", BC + " (mục 8.7, Bảng 8.8)"),
    "Design pattern": (None, None, "Các mẫu đang có trong mã, kèm lý do chọn", BC + " (mục 6.2, Bảng 6.2)"),
    "Singleton": (1, 1, "Bean mặc định của Spring (15 controller, 23 service…); lớp không giữ trạng thái theo người dùng", "src/main/java/vn/edu/hust/bluemoon"),
    "MVC Architecture": (1, 1, "REST controller → service → DbGateway → repository; giao diện React tách riêng. KienTrucTest canh không gọi vượt tầng",
                         "docs/bao-cao/hinh/H6_1_thanh_phan.png; src/test/java/vn/edu/hust/bluemoon/KienTrucTest.java"),
    "Repository": (15, 15, "14 interface Spring Data JPA và 1 lớp ghi theo lô; mỗi hàm trả lời một câu hỏi (@TraLoi)", "src/main/java/vn/edu/hust/bluemoon/*/repo"),
    "Strategy": (1, 1, "Mỗi cách tính (theo diện tích, theo hộ) mang một CongThuc riêng; KyThuService lập kỳ và xem trước không rẽ nhánh theo cách tính. Làm ngày 26/12, sau khi viết báo cáo",
                 "src/main/java/vn/edu/hust/bluemoon/thuphi/entity/CongThuc.java; CachTinh.java; TienIchThuanTest.java"),
    "Observer": (1, 1, "Sau khi commit, BaoDaLuu phát sự kiện DaLuu; LiveService (@EventListener) đẩy SSE để màn hình khác tải lại",
                 "cauhinh/db/BaoDaLuu.java; api/live/LiveService.java"),
    "Increment cuối": (1, 1, "Bản 0.3.0-sprint3 trên nhánh main, đủ 18 user story. Chưa gắn tag v0.3.0", REPO),
    "Traceability matrix": (1, 1, "RAW → US → use case → thiết kế → mã → test", BC + " (Bảng 11.3); docs/thiet-ke/CauTruc_UserStory.md"),
    "Deployment Guide": (1, 1, "Cài trên Windows bằng gói zip; Docker Compose cho máy chủ. Chưa có người khác cài thử", "HUONG_DAN_CAI_DAT.md; README.md"),
    "Source code + Build": (1, 1, "Maven, Vite; GitHub Actions có 5 việc: hiệu năng, test H2, MySQL + Redis, Docker, giao diện",
                            REPO + "; .github/workflows/kiem-thu.yml; phat-hanh/dong-goi.sh"),
    "Môi trường Deploy": (1, 1, "Docker Compose hoặc một máy Windows có Java 21. Chưa thử trên Windows thật", "docker-compose.yml; Dockerfile; nginx/; phat-hanh/"),
    "DB + account": (1, 1, "Flyway V1 … V15 tự tạo bảng. Bản demo có sẵn tài khoản 5 vai trò; bản thật tự sinh tài khoản quản trị ở lần chạy đầu",
                     "src/main/resources/db/migration; HUONG_DAN_CAI_DAT.md (mục 3)"),
    "Link demo + account": (1, 0, "Chưa có bản chạy công khai; hiện chạy cục bộ bằng chay-demo.bat", "[Link]"),
    "mức độ hoàn thành theo User Story / PBI": (None, None, "18/18 user story, 60/60 tiêu chí chấp nhận có test đạt", BC + " (Bảng 11.2)"),
    "Sprint 1": (6, 6, "US-001, 002, 004, 005, 016, 017 (17 SP)", "docs/sprint-1/BlueMoon_Sprint1_Backlog.xlsx"),
    "Sprint 2": (6, 6, "US-003, 006, 008 … 011 (22 SP)", "docs/sprint-2/BlueMoon_Sprint2_Backlog.xlsx"),
    "Sprint 3": (6, 6, "US-007, 012 … 015, 018 (19 SP). Đạt mọi tiêu chí chấp nhận", "docs/sprint-3/BlueMoon_Sprint3_Backlog.xlsx"),
    "Tổng hợp nhiệm vụ kỹ thuật": (None, None, "Đếm trên mã nguồn ngày 26/12/2026", BC + " (Bảng 7.3)"),
    "Xây dựng backend API": (77, 77, "77 đường dẫn trên 15 REST controller", "src/main/java/vn/edu/hust/bluemoon/api"),
    "Xây dựng giao diện UI": (14, 14, "14 trang React", "frontend/src/pages"),
    "Thiết kế cơ sở dữ liệu": (16, 16, "16 bảng, 15 migration", "src/main/resources/db/migration"),
    "Viết tài liệu": (14, 14, "Báo cáo, slide, README, hướng dẫn cài đặt, CLAUDE.md, quy tắc thiết kế, 3 tệp docs/ham, 3 Sprint Backlog, ma trận AC – test, test tiêu biểu", "docs/; README.md"),
    "Kiểm thử": (104, 104, "85 tệp test Java, 19 tệp Vitest", "src/test/java; frontend/src/__tests__"),
    "Slide trình bày": (1, 1, "21 slide (15 trình bày, 6 phụ lục) kèm lời nói gợi ý", "BlueMoon_Slide_Nhom31_v4.pptx"),
    "Video demo": (1, 1, "2 phút 27 giây, tự thao tác trên giao diện mới ngày 26/12; đã cắt đoạn chờ và tăng tốc khoảng 1,8 lần, cuối video là ảnh bảng đo hiệu năng; không phụ đề, không tiếng", "https://github.com/quangkhai2311-svg/bluemoon/blob/main/docs/demo/BlueMoon_demo.mp4"),
}
for r in sorted(dau):
    stt, ten = dau[r]
    if ten == "Sprint 2":
        them = r
    c, d, ghi, link = D.pop(ten)
    for k, x in enumerate((stt, ten, c, d, f"=IFERROR(D{r}/C{r},0)" if c is not None else None, f"=D{r}" if c is not None else None, ghi, link), start=1):
        ws.cell(r, k).value = x
    if link == "[Link]":
        ws.cell(r, 8).fill = CHO
# Mẫu chỉ có hai sprint, dự án có ba: chèn dòng Sprint 3 ngay sau Sprint 2.
moi = them + 1
gia_tri = [[ws.cell(r, k).value for k in range(1, 9)] for r in range(moi, N + 1)]
for r in range(N, moi - 1, -1):
    for k in range(1, 9):
        kieu(ws.cell(r, k), ws.cell(r + 1, k))
    ws.row_dimensions[r + 1].height = cao.get(r)
for r, h in enumerate(gia_tri, start=moi + 1):
    for k, x in enumerate(h, start=1):
        ws.cell(r, k).value = x if not x or k not in (5, 6) else f"=IFERROR(D{r}/C{r},0)" if k == 5 else f"=D{r}"
for k in range(1, 9):
    kieu(ws.cell(them, k), ws.cell(moi, k))
c, d, ghi, link = D.pop("Sprint 3")
for k, x in enumerate((None, "Sprint 3", c, d, f"=IFERROR(D{moi}/C{moi},0)", f"=D{moi}", ghi, link), start=1):
    ws.cell(moi, k).value = x
assert not D, D.keys()
# Màu cột tỷ lệ theo số của nhóm 31: xanh = đủ, vàng = một phần, đỏ = chưa có.
for r in range(2, N + 2):
    ws.row_dimensions[r].height = 32
    c, d = ws.cell(r, 3).value, ws.cell(r, 4).value
    if c is None:
        continue
    nen, chu = ("DCFCE7", "166534") if c == d or str(c).startswith("=") else ("FEF3C7", "92400E") if d else ("FEE2E2", "991B1B")
    o = ws.cell(r, 5)
    o.fill = PatternFill("solid", fgColor=nen)
    f = copy.copy(o.font)
    o.font = openpyxl.styles.Font(name=f.name, size=f.size, bold=True, color=chu)
wb.properties.creator = wb.properties.lastModifiedBy = "Nhóm 31"
wb.save(RA)
print("Đã ghi", RA)
