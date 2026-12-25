"""Điền mẫu slide IT3180 bằng dữ liệu dự án BlueMoon (Nhóm 31).

Chạy:  python dien_slide.py <mau.pptx> <output.pptx>
Số liệu khớp với báo cáo BlueMoon_Bao_cao_v3.docx (ngày 25/12/2026). Nhóm một thành viên; MSSV, lớp, link đọc từ rieng.json (không commit), thiếu thì in trong [ ].
"""
import copy
import json
import os
import re
import sys

from lxml import etree
from PIL import Image
from pptx import Presentation
from pptx.chart.data import CategoryChartData

SRC, OUT = sys.argv[1], sys.argv[2]
HINH = os.path.join(os.path.dirname(os.path.abspath(__file__)), "hinh")
A = "{http://schemas.openxmlformats.org/drawingml/2006/main}"
R_EMBED = "{http://schemas.openxmlformats.org/officeDocument/2006/relationships}embed"
TOKEN = re.compile(r"(\*\*.*?\*\*)")

prs = Presentation(SRC)
S = [None] + list(prs.slides)
KHAI = "Trịnh Quang Khải"
_r = os.path.join(os.path.dirname(os.path.abspath(__file__)), "rieng.json")
RIENG = json.load(open(_r, encoding="utf-8")) if os.path.exists(_r) else {}


def R(khoa, trong):
    return RIENG.get(khoa) or "[" + trong + "]"


REPO = "https://github.com/quangkhai2311-svg/bluemoon"


def sh(n, sid):
    for s in S[n].shapes:
        if s.shape_id == sid:
            return s
    raise KeyError((n, sid))


def _runs(p, text):
    rs = p.findall(A + "r")
    first = rs[0].find(A + "rPr") if rs else p.find(A + "endParaRPr")
    last = rs[-1].find(A + "rPr") if rs else first
    for e in p.findall(A + "r") + p.findall(A + "br") + p.findall(A + "fld"):
        p.remove(e)
    end = p.find(A + "endParaRPr")
    segs = [x for x in TOKEN.split(text) if x]
    marked = "**" in text
    for seg in segs:
        bold = seg.startswith("**")
        if bold:
            seg = seg[2:-2]
        base = first if (bold or not marked) else last
        rpr = copy.deepcopy(base) if base is not None else etree.SubElement(etree.Element(A + "r"), A + "rPr")
        rpr.tag = A + "rPr"
        if marked:
            rpr.set("b", "1" if bold else "0")
        r = etree.Element(A + "r")
        r.append(rpr)
        t = etree.SubElement(r, A + "t")
        t.text = seg
        if end is not None:
            end.addprevious(r)
        else:
            p.append(r)


def paras(shape, specs):
    """specs: danh sách (chỉ số đoạn mẫu, chữ). Thay toàn bộ đoạn của khung chữ."""
    tx = shape.text_frame._txBody
    ps = tx.findall(A + "p")
    protos = [copy.deepcopy(p) for p in ps]
    for p in ps:
        tx.remove(p)
    for k, text in specs:
        p = copy.deepcopy(protos[k])
        _runs(p, text)
        tx.append(p)


def text(shape, t):
    """Giữ định dạng đoạn đầu; mỗi dòng (\\n) một đoạn."""
    paras(shape, [(0, ln) for ln in t.split("\n")])


def cell(tc, t):
    txb = tc.find(A + "txBody")
    ps = txb.findall(A + "p")
    proto = copy.deepcopy(ps[0])
    for p in ps:
        txb.remove(p)
    for ln in str(t).split("\n"):
        p = copy.deepcopy(proto)
        _runs(p, ln)
        txb.append(p)


def table(shape, rows, header=None, proto=1, last_proto=None):
    """Thay các dòng dữ liệu; dòng cuối dùng mẫu last_proto (ví dụ dòng Tổng)."""
    tbl = shape.table._tbl
    trs = tbl.findall(A + "tr")
    if header:
        for tc, t in zip(trs[0].findall(A + "tc"), header):
            if t is not None:
                cell(tc, t)
    p_data = copy.deepcopy(trs[proto])
    p_last = copy.deepcopy(trs[last_proto]) if last_proto is not None else None
    for tr in trs[1:]:
        tbl.remove(tr)
    for i, row in enumerate(rows):
        use = p_last if (p_last is not None and i == len(rows) - 1) else p_data
        tr = copy.deepcopy(use)
        for tc, t in zip(tr.findall(A + "tc"), row):
            cell(tc, t)
        tbl.append(tr)


def picture(n, sid, path, box=None):
    """Thay ảnh, giữ tỉ lệ, đặt giữa khung (box = left, top, width, height theo EMU)."""
    pic = sh(n, sid)
    part = S[n].part
    blip = pic._element.find(".//" + A + "blip")
    old = blip.get(R_EMBED)
    _, rid = part.get_or_add_image_part(path)
    blip.set(R_EMBED, rid)
    part.drop_rel(old)
    l, t, w, h = box or (pic.left, pic.top, pic.width, pic.height)
    iw, ih = Image.open(path).size
    sc = min(w / iw, h / ih)
    pic.width, pic.height = int(iw * sc), int(ih * sc)
    pic.left, pic.top = int(l + (w - pic.width) / 2), int(t + (h - pic.height) / 2)
    pic.crop_left = pic.crop_right = pic.crop_top = pic.crop_bottom = 0
    pic._element.nvPicPr.cNvPr.set("descr", os.path.basename(path))


def delete(n, sid):
    e = sh(n, sid)._element
    e.getparent().remove(e)


def notes(n, header, script):
    tf = S[n].notes_slide.notes_text_frame
    tf.text = header + "\n\nLỜI NÓI GỢI Ý (tham khảo nhịp độ, không đọc thuộc lòng)\n" + script


EMU = 914400

# ------------------------------------------------------------------ 1. Bìa
paras(sh(1, 5), [(0, "Nhóm 31 – Lớp " + R("lop_hoc_phan", "mã lớp")), (1, "Giảng viên hướng dẫn: Nguyễn Mạnh Tuấn"),
                 (2, "Hà Nội, tháng 12/2026")])
notes(1, "[Slide 1. Bìa]\nThời lượng: 0:15, kết thúc ở mốc 0:15."
      "",
      "Kính chào thầy cô và các bạn. Nhóm 31 xin trình bày kết quả project Phần mềm quản lý thu phí chung cư BlueMoon.")

# ------------------------------------------------------------------ 2. Thành viên
table(sh(2, 16), [
    [KHAI, R("mssv", "MSSV"), "Thành viên duy nhất: yêu cầu, thiết kế, mã nguồn, kiểm thử, tài liệu", "Toàn bộ"],
])
notes(2, "[Slide 2. Thành viên và nội dung trình bày]\nThời lượng: 0:30, kết thúc ở mốc 0:45."
      "\n",
      "Nhóm 31 chỉ có một thành viên nên em làm và trình bày toàn bộ. Phần nào có AI hỗ trợ em nói rõ ở slide 12.")

# ------------------------------------------------------------------ 3. Bài toán
_t2 = next(x for x in prs.slides[1].shapes if x.has_table).table  # MSSV phải nằm trên một dòng
_rong = [c.width for c in _t2.columns]
_them = _rong[3] // 3
_t2.columns[1].width, _t2.columns[3].width = _rong[1] + _them, _rong[3] - _them

text(sh(3, 7), "Ban quản trị cần biết chắc từng hộ phải nộp, đã nộp và còn thiếu bao nhiêu, thay cho Excel và tin nhắn.")
paras(sh(3, 9), [(0, "Hiện trạng và vấn đề"),
                 (1, "Quản lý cư dân, thu phí bằng Excel; hồ sơ hộ lệch khi đổi người ở"),
                 (1, "Tính tay số phải thu; hộ nộp nhiều lần dễ ghi sót, ghi trùng"),
                 (1, "Đối chiếu cuối kỳ bằng tay; khoản tự nguyện dễ bị hiểu là nợ")])
paras(sh(3, 10), [(0, "Tầm nhìn"), (1, "Biết chắc số phải nộp, đã nộp, còn thiếu của từng hộ; hồ sơ cư dân luôn nhất quán")])
table(sh(3, 11), [
    ["MT-01", "Đủ hồ sơ cư dân", "23/23 AC của E1"],
    ["MT-02", "Tính đúng số phải thu", "Sai lệch 0 đ"],
    ["MT-03", "Không ghi trùng lần nộp", "0 lần trùng"],
    ["MT-04", "Tìm, lọc hộ nhanh", "95/100 lần ≤ 2 s"],
])
for tr in sh(3, 11).table._tbl.findall(A + "tr"):
    tr.set("h", "295000")
sh(3, 11).top = int(3.2 * EMU)
paras(sh(3, 13), [(0, "**Phạm vi:** v1.0 – cư dân, khoản thu và kỳ thu, thu phí, công nợ và thống kê, tài khoản (5 epic)"),
                  (1, "**Ngoài phạm vi:** phí gửi xe; thu hộ điện, nước, internet (v2.0); thanh toán điện tử")])
text(sh(3, 8), "Báo cáo: mục 1.1–1.3, Bảng 1.2")
notes(3, "[Slide 3. Bài toán, tầm nhìn và phạm vi]\nThời lượng: 1:00, kết thúc ở mốc 1:45."
      "",
      "Ban quản trị BlueMoon đang quản lý cư dân và thu phí bằng Excel và tin nhắn. Hồ sơ hộ dễ lệch khi có người chuyển đi, "
      "chuyển đến; số phải thu tính tay dễ nhầm; một hộ nộp hai, ba lần thì dễ ghi sót hoặc ghi trùng. Vì vậy sản phẩm hướng "
      "tới việc biết chắc mỗi hộ phải nộp, đã nộp và còn thiếu bao nhiêu. Em cụ thể hóa thành bốn mục tiêu đo được trong "
      "bảng. Phạm vi cam kết là phiên bản 1.0 với năm epic; phí gửi xe và các khoản thu hộ thuộc v2.0. Phần kết luận sẽ đối "
      "chiếu đúng bốn mục tiêu này.")

# ------------------------------------------------------------------ 4. Yêu cầu
text(sh(4, 7), "20 yêu cầu thô từ đề bài và đóng vai, không yêu cầu nào bị loại; phân rã thành 5 epic, 10 feature, "
     "18 user story với 60 tiêu chí chấp nhận.")
for sid, v in ((10, "20"), (14, "5"), (18, "10"), (22, "18"), (26, "58")):
    text(sh(4, sid), v)
text(sh(4, 27), "SP trong 3 sprint")
text(sh(4, 28), "Must 13, Should 5 user story  ·  2 nhu cầu ẩn từ đóng vai: RAW-013, RAW-014  ·  Phí gửi xe, thu hộ: v2.0")
paras(sh(4, 30), [
    (0, "US-010 · US-011"),
    (1, "Là thủ quỹ, tôi muốn ghi từng lần hộ nộp tiền, để biết đã thu và còn thiếu; bấm lưu lại thì không ghi thêm"),
    (2, "**AC1** Còn thiếu 476.000, nộp 300.000 → còn thiếu 176.000"),
    (2, "**AC5** Nộp vượt số còn thiếu → từ chối"),
    (2, "**US-011 AC1** Bấm Lưu lại cùng lần nộp → không ghi thêm"),
])
text(sh(4, 8), "Báo cáo: mục 2.1–2.6, Bảng 2.6, Bảng 2.7")
notes(4, "[Slide 4. Từ yêu cầu đến Product Backlog]\nThời lượng: 1:00, kết thúc ở mốc 2:45.",
      "Em thu được 20 yêu cầu thô từ việc đọc đề bài và đóng vai thủ quỹ, cư dân, Ban quản trị. Đóng vai mang lại hai "
      "nhu cầu ẩn: khoản từ thiện không được tính thành nợ, và bấm lưu hai lần không được ghi thành hai lần nộp. Các yêu cầu "
      "được phân rã thành 5 epic, 10 feature và 18 user story, tổng 58 story point chia vào ba sprint; 13 story mức Must, 5 "
      "mức Should. User story quan trọng nhất là ghi nộp tiền: ngoài trường hợp nộp một phần, em viết tiêu chí cho trường "
      "hợp nộp vượt và trường hợp bấm lưu lại. Lát nữa thầy cô sẽ thấy chính các tiêu chí này được demo và kiểm thử.")

# ------------------------------------------------------------------ 5. Use case
text(sh(5, 2), "Use case trọng tâm: UC-011")
text(sh(5, 7), "Ghi nhận nộp phí là use case cốt lõi: 11 bước, 6 nhánh thay thế; khó nhất là không bao giờ ghi trùng "
     "hay ghi thiếu tiền.")
paras(sh(5, 9), [(0, "Cán bộ"), (1, "thu phí")])
text(sh(5, 10), "Thủ quỹ")
paras(sh(5, 11), [(0, "UC-010"), (1, "Lập kỳ thu")])
paras(sh(5, 12), [(0, "UC-013"), (1, "Xuất xác nhận")])
paras(sh(5, 13), [(0, "UC-011"), (1, "Ghi nhận nộp phí")])
text(sh(5, 19), "«extend»")
c = sh(5, 17)._element.find(".//" + A + "xfrm")
c.attrib.pop("flipV", None)  # mũi tên «extend» chỉ từ UC-013 xuống UC-011
delete(5, 18)
delete(5, 20)
text(sh(5, 21), "Trích từ biểu đồ use case tổng quan (Hình 4.1); kỳ thu đã lập là tiền điều kiện")
sp = sh(5, 22)
paras(sp, [
    (0, "Luồng chính"),
    (1, "Chọn khoản còn thiếu → form có mã phiên"),
    (1, "Nhập số tiền, người nộp; bấm Lưu"),
    (1, "Giữ dòng, kiểm tra, ghi → phiếu NT-…"),
    (4, "Nhánh tiêu biểu"),
    (5, "**7a** Lưu lại cùng mã phiên → không ghi thêm"),
    (5, "**8b** Vượt số còn thiếu → từ chối"),
    (5, "**10a** Lỗi CSDL → không ghi gì"),
    (7, "Quy tắc"),
    (8, "**QT-05** Không nhận số tiền vượt số còn thiếu"),
    (8, "**QT-06** Mỗi form một mã phiên"),
])
text(sh(5, 8), "Báo cáo: mục 4.2–4.4, Hình 4.1, Bảng 4.3")
notes(5, "[Slide 5. Use case trọng tâm]\nThời lượng: 1:00, kết thúc ở mốc 3:45.",
      "Use case cốt lõi là UC-011 Ghi nhận nộp phí, do thủ quỹ thực hiện sau khi cán bộ thu phí đã lập kỳ. Luồng chính ngắn, "
      "nhưng phần khó nằm ở các nhánh thay thế. Nhánh 7a: thủ quỹ bấm lưu lần nữa, hoặc mạng rớt rồi gửi lại, thì hệ thống nhận "
      "ra mã phiên đã dùng và không ghi thêm. Nhánh 8b: số tiền vượt số còn thiếu thì từ chối nhưng giữ nguyên dữ liệu đã "
      "nhập. Nhánh 10a: lỗi giữa chừng thì không ghi gì. Nếu sai ở use case này, Ban quản trị sẽ có số tiền thu sai mà không "
      "biết.")

# ------------------------------------------------------------------ 6. Sprint
text(sh(6, 7), "Đủ 58/58 SP trong ba sprint, nhưng việc dồn vào cuối mỗi sprint; còn cài thử Windows.")
table(sh(6, 9), [
    ["1", "17 SP, 50,5 giờ", "17 SP, 54,5 giờ", "+4 giờ: thêm gói cài Windows, CI; mã dồn vào một commit"],
    ["2", "22 SP, 50 giờ", "22 SP, 51 giờ", "Tuần đầu không có commit, dồn vào 05/12"],
    ["3", "19 SP, 51 giờ", "19 SP có mã, test (18/12)", "Mã do AI viết trong một ngày; 22 – 25/12 bổ sung nghiệp vụ, sửa lỗi"],
    ["Tổng", "58 SP", "58 SP", ""],
], last_proto=4)
text(sh(6, 11), "**Cách làm việc:** Sprint Backlog, Burndown trong Excel; CI chạy bốn việc sau mỗi lần đẩy mã; DoD 8 điều. "
     "Thay đổi rút ra: chia task ≤ 3 giờ, nhận việc từ ngày đầu sprint – Sprint 3 vẫn chưa làm được.")
text(sh(6, 8), "Báo cáo: mục 3.2–3.4, Bảng 11.1")
notes(6, "[Slide 6. Kế hoạch và thực hiện theo sprint]\nThời lượng: 1:15, kết thúc ở mốc 5:00."
      "",
      "Em làm theo Scrum rút gọn, ba sprint, mỗi sprint hai tuần, tổng 58 story point. Sprint 1 xong đủ nhưng tốn thêm bốn giờ cho gói "
      "cài đặt và CI, và mã bị dồn vào một commit. Sprint 2 xong đủ "
      "nhưng tuần đầu không có tiến độ. Sprint 3 có đủ mã và test, nhưng mã do công cụ AI viết trong một ngày; từ 22 đến 25/12 em bổ sung "
      "nghiệp vụ và sửa lỗi. Còn lại là cài thử trên Windows. Bài học về quy trình: chia việc nhỏ và làm đều từ ngày đầu sprint.")

# ------------------------------------------------------------------ 7. Kiến trúc
text(sh(7, 7), "Chọn ứng dụng web Spring Boot để phân quyền và giao dịch tiền được kiểm soát tập trung ở máy chủ.")
for sid, v in ((9, "Trình duyệt (React)"), (11, "HTTP, JSON + JWT"), (13, "bluemoon.jar"), (14, "REST API + Spring Security"),
               (16, "Tài khoản"), (17, "Cư dân"), (18, "Khoản thu"), (19, "Thu phí"), (20, "Thống kê"),
               (22, "DbGateway → Repository"), (24, "JDBC"), (25, "H2 / MySQL")):
    text(sh(7, sid), v)
table(sh(7, 27), [
    ["Nhiều người dùng chung dữ liệu", "NFR-004", "Một máy chủ, nhiều trình duyệt"],
    ["Phân quyền", "NFR-001, NFR-003", "Quyền theo bảng, đổi được lúc chạy"],
    ["Giao dịch tiền", "NFR-004, RR-03", "Giao dịch, khóa dòng gom ở DbGateway"],
    ["Đánh đổi", "Năng lực nhóm", "Spring là công nghệ mới; máy BQT cần Java 21"],
], header=[None, None, "Web Spring Boot"])
text(sh(7, 28), "**Công nghệ:** Java 21, Spring Boot 4.1.1 (REST, Security, Data JPA), React 19; H2 khi chạy thử, MySQL khi dùng thật")
text(sh(7, 8), "Báo cáo: mục 6.1, Bảng 6.1; sơ đồ bên trái rút gọn từ Hình 6.1")
notes(7, "[Slide 7. Kiến trúc và lựa chọn công nghệ]\nThời lượng: 1:00, kết thúc ở mốc 6:00.",
      "Em so sánh hai phương án: ứng dụng desktop JavaFX dùng chung cơ sở dữ liệu và ứng dụng web Spring Boot. Em "
      "chọn web vì ba lý do gắn với yêu cầu: nhiều thành viên Ban quản trị dùng chung một máy chủ; quyền được khai báo theo "
      "bảng dữ liệu ở một chỗ, đáp ứng NFR-001 và NFR-003; và giao dịch tiền, khóa dòng được gom ở một cổng là DbGateway. Cái giá phải "
      "trả là phải học Spring và máy của Ban quản trị phải cài Java 21. Sơ đồ bên trái là các tầng: giao diện React gọi REST API, "
      "service xử lý nghiệp vụ, mọi truy cập dữ liệu đi qua DbGateway.")

# ------------------------------------------------------------------ 8. Thiết kế
text(sh(8, 7), "Hai quyết định thiết kế giữ cho tiền không bị ghi trùng hay ghi thiếu, kể cả khi bấm lưu nhiều lần "
     "hoặc hai người ghi cùng lúc.")
text(sh(8, 9), "NopTienDongGopApiController")
paras(sh(8, 11), [(0, "NopTienService"), (1, "ghi(form, nguoiThu)")])
paras(sh(8, 12), [(0, "KhoanPhaiThu"), (1, "khóa dòng khi ghi")])
paras(sh(8, 13), [(0, "LanNop"), (1, "maPhien UNIQUE")])
delete(8, 15)
delete(8, 17)
text(sh(8, 18), "Rút gọn từ biểu đồ lớp thiết kế module thu phí (Hình 6.3)")
paras(sh(8, 21), [(0, "Khóa lũy đẳng: mã phiên"),
                  (1, "Mở form sinh UUID; cột ma_phien UNIQUE; service tìm mã phiên trước khi ghi. Lưu hai lần, rớt "
                      "mạng gửi lại, 4 yêu cầu đồng thời: đều 1 lần nộp (TC-011-07, 09).")])
paras(sh(8, 24), [(0, "Một giao dịch, khóa dòng"),
                  (1, "DbGateway khóa khoản phải thu rồi mới kiểm tra; số đã thu và lần nộp ghi cùng giao dịch. Lỗi giữa chừng không "
                      "ghi gì; hai lần nộp cùng lúc không vượt số còn thiếu (TC-011-04, 06).")])
text(sh(8, 8), "Báo cáo: mục 6.2–6.4, Bảng 6.2, Hình 6.3, Bảng 8.3")
notes(8, "[Slide 8. Quyết định thiết kế tiêu biểu]\nThời lượng: 1:00, kết thúc ở mốc 7:00.\n"
      "Singleton, MVC, Repository là mẫu của framework; hai quyết định trên slide là tự thiết kế.",
      "Em xin trình bày hai quyết định thiết kế. Thứ nhất là khóa lũy đẳng: mỗi lần mở form ghi tiền, hệ thống sinh một mã "
      "phiên; cột mã phiên trong bảng lần nộp là duy nhất, và service tìm mã phiên trước khi ghi. Nhờ vậy bấm lưu hai lần, "
      "rớt mạng rồi gửi lại, hay bốn yêu cầu đến cùng lúc đều chỉ ghi một lần nộp; các test case trên slide chứng minh điều này. "
      "Thứ hai, toàn bộ việc ghi nằm trong một giao dịch và khóa dòng khoản phải thu trước khi kiểm tra, nên lỗi giữa chừng "
      "không để lại gì, và hai lần nộp cùng lúc không thể vượt số còn thiếu.")

# ------------------------------------------------------------------ 9. Kết quả xây dựng
text(sh(9, 7), "18/18 user story có mã và đạt mọi tiêu chí chấp nhận (60/60).")
table(sh(9, 9), [
    ["Tài khoản, phân quyền", "US-016, US-017", "Hoàn thành"],
    ["Cư dân", "US-001 … US-006", "Hoàn thành"],
    ["Khoản thu, ghi nộp", "US-008 … US-011", "Hoàn thành"],
    ["Đóng góp, xác nhận, công nợ, thống kê", "US-012 … US-015", "Hoàn thành"],
    ["Tra cứu cư dân; cá nhân", "US-007, US-018", "Hoàn thành"],
])
picture(9, 10, os.path.join(HINH, "A_cong_no.png"))
text(sh(9, 11), "Hộ còn thiếu tháng 12/2026: 6 hộ, tổng 2.222.600 đ (Hình 7.3)")
text(sh(9, 13), "**Khối lượng:** 13 trang React · 77 API · 16 bảng CSDL · 592 test máy chủ, 114 test giao diện (cách đếm: Bảng 7.3)")
text(sh(9, 8), "Báo cáo: mục 7.3, 7.4, Bảng 7.3, Bảng 11.2")
notes(9, "[Slide 9. Kết quả xây dựng]\nThời lượng: 0:45, kết thúc ở mốc 7:45.",
      "Đến phiên bản nộp, cả 18 user story đều có mã và đạt mọi tiêu chí chấp nhận. "
      "Sản phẩm có 13 trang giao diện, 77 API, 16 bảng dữ liệu và gần 700 test tự động. Sau đây em xin demo "
      "luồng thu phí.")

# ------------------------------------------------------------------ 10. Demo
text(sh(10, 4), "Ghi nhận nộp phí cho hộ H004")
text(sh(10, 5), "Dữ liệu demo (chay-demo.bat), đăng nhập sẵn ở hai cửa sổ: Thủ quỹ (bước 1–4), Cán bộ thu phí (bước 5)")
for sid, v in ((7, "Tìm H004 → phí dịch vụ còn thiếu 647.500"),
               (9, "Nhập 1.000.000 → bị từ chối, vượt số còn thiếu"),
               (11, "Nhập 300.000, bấm đúp Lưu → một phiếu, còn 347.500"),
               (13, "Xem giấy xác nhận; hủy phiếu có lý do → còn lại 647.500"),
               (15, "Cán bộ thu phí xem Hộ còn thiếu và Thống kê")):
    text(sh(10, sid), v)
text(sh(10, 16), "Bước 2 và bước 3: hai trường hợp ngoại lệ QT-05, QT-06 (US-010 AC5, US-011 AC1)")
notes(10, "[Slide 10. Demo luồng nghiệp vụ chính]\nThời lượng: 2:30, kết thúc ở mốc 10:15."
      "\nChuẩn bị: chạy chay-demo.bat trên dữ liệu demo mới (xóa thư mục data/demo trước), đăng nhập sẵn tài "
      "khoản thủ quỹ và cán bộ thu phí ở hai cửa sổ; số tiền 647.500 là phí dịch vụ của H004 (92,5 m² × 7.000 đ). "
      "Chuẩn bị video quay sẵn đúng kịch bản để thay nếu demo trực tiếp gặp sự cố.",
      "Kịch bản là ghi nhận nộp phí cho hộ H004. Em đang đăng nhập bằng tài khoản thủ quỹ; hộ này còn thiếu 647.500 đồng phí "
      "dịch vụ. Em thử nhập một triệu: hệ thống từ chối vì vượt số còn thiếu, và dữ liệu em đã nhập vẫn giữ nguyên. Em nhập "
      "300.000 và bấm đúp nút Lưu: chỉ có một phiếu, số còn thiếu còn 347.500. Em mở giấy xác nhận của phiếu này. Giả sử em "
      "ghi nhầm: em hủy phiếu và ghi lý do, số còn thiếu trở lại 647.500 nhưng phiếu cũ vẫn được giữ. Cuối cùng em chuyển "
      "sang cửa sổ cán bộ thu phí để xem danh sách hộ còn thiếu và thống kê thực thu.")

# ------------------------------------------------------------------ 11. Kiểm thử
text(sh(11, 7), "60/60 tiêu chí chấp nhận có test đạt; chưa đạt tiêu chí kết thúc vì MySQL còn 1/592 test hỏng.")
table(sh(11, 9), [
    ["Đơn vị, chức năng, API", "Tự động", "466", "464", "0 / 2"],
    ["Đồng thời, hiệu năng", "Tự động", "126", "117", "0 / 9"],
    ["Giao diện (Vitest)", "Tự động", "114", "114", "0"],
    ["Kịch bản UAT", "Script HTTP", "20", "20", "0"],
    ["Tổng (trên H2)", "", "726", "715", "0 / 11"],
], header=[None, None, None, None, "Không đạt / chưa chạy"], last_proto=5)
paras(sh(11, 10), [
    (0, "Phi chức năng"),
    (1, "**NFR-002** 100/100 lần ≤ 2 giây; thống kê cả năm trung vị 9 ms (500 hộ, 12.000 giao dịch)"),
    (1, "**NFR-001, 003** Mọi yêu cầu trái quyền của 5 vai trò bị từ chối"),
    (1, "**NFR-004** 4 yêu cầu cùng mã phiên → 1 lần nộp"),
    (4, "Lỗi"),
    (5, "**43 lỗi** đáng kể đã ghi, 41 đã sửa; **BUG-030** thỉnh thoảng báo bận khi tải dồn dập trên MySQL: còn mở"),
    (5, "**Chưa đo:** cài trên Windows (NFR-006)"),
])
text(sh(11, 8), "Báo cáo: mục 8.4–8.7, Bảng 8.5–8.8")
notes(11, "[Slide 11. Kiểm thử và chất lượng]\nThời lượng: 1:15, kết thúc ở mốc 11:30.",
      "Mỗi tiêu chí chấp nhận trong 60 tiêu chí đều có test tự động đạt. Trên H2 không test nào hỏng; mười một test bỏ qua vì "
      "cần MySQL, Redis hoặc chỉ dùng để đo. Trên MySQL còn 1 trên 592 test hỏng: khi cố ý dồn mọi thao tác vào rất ít dòng, tỉ lệ deadlock vượt ngưỡng 1 phần trăm. Vì vậy "
      "em chưa đạt tiêu chí kết thúc. Về hiệu năng, 100 trên 100 lần dưới 2 giây với 500 hộ và 12.000 giao dịch. Lỗi tiêu "
      "biểu là BUG-025: lập kỳ trộn diện tích cũ với mới khi có người sửa căn hộ cùng lúc, chỉ tìm được nhờ chạy song song rồi so "
      "với chạy lần lượt.")

# ------------------------------------------------------------------ 12. AI
text(sh(12, 7), "Nhật ký ghi 16 lần dùng AI, 14 lần ở mức 3. Không có người thứ hai review nên bù bằng test, CI và rà soát chéo giữa các công cụ AI.")
cd = CategoryChartData()
cd.categories = ["Mức 1", "Mức 2", "Mức 3"]
cd.add_series("Số lần", (0, 2, 14))  # AI-008, AI-010 mức 2
ch = sh(12, 9).chart
ch.replace_data(cd)
if ch.has_title:
    paras_t = ch.chart_title.text_frame
    paras_t.paragraphs[0].runs[0].text = "Số lần dùng AI đã ghi, theo mức"
    for r in paras_t.paragraphs[0].runs[1:]:
        r.text = ""
text(sh(12, 10), "AI-001 … AI-016, Phụ lục A của báo cáo")
text(sh(12, 12), "**Tự quyết định, không dùng AI:** công nghệ, kiến trúc, phạm vi, bỏ hay giữ phương án AI đề xuất. **Hạn chế:** chưa có người ngoài đọc mã")
text(sh(12, 13), "Tình huống AI-002: test do AI viết")
text(sh(12, 15), "**AI tạo ra:** CaNhanTest kiểm tra trang có chuỗi \"Hoàng Thị Em\"")
text(sh(12, 17), "**Sai ở đâu:** Thymeleaf mã hóa chữ có dấu (Ho&agrave;ng) nên test luôn hỏng")
text(sh(12, 19), "**Phát hiện:** chạy toàn bộ mvn test: 1 test hỏng (BUG-007)")
text(sh(12, 21), "**Thay đổi:** test do AI viết phải chạy và đọc lại theo AC; không sửa test cho \"xanh\" bằng cách làm yếu điều kiện")
text(sh(12, 8), "Báo cáo: mục 10.2, Bảng 10.3, Phụ lục A")
notes(12, "[Slide 12. Sử dụng AI trong dự án]\nThời lượng: 1:30, kết thúc ở mốc 13:00."
      "",
      "Nhật ký AI ghi 16 lần, trong đó 14 lần ở mức 3: Claude Code viết mã và test Sprint 3, nghiệp vụ mở rộng và "
      "phần lõi truy cập dữ liệu, vẽ biểu đồ và soạn bản nháp báo cáo, slide; Astra, Neon sinh mã trong hai đợt tái cấu trúc. Tình huống em muốn kể là AI-002: AI viết "
      "test kiểm tra trang có chuỗi tên người dùng, nhưng Thymeleaf mã hóa chữ có dấu nên test luôn hỏng. Lỗi được phát hiện "
      "ngay khi chạy toàn bộ test. Bài học là test do AI viết phải được chạy và đọc lại theo tiêu chí chấp nhận. Vì "
      "làm một mình nên không có người thứ hai đọc mã; em bù bằng test, CI và cho công cụ AI này rà soát mã của công cụ kia.")

# ------------------------------------------------------------------ 13. Đóng góp
text(sh(13, 7), "Nhóm một thành viên: " + KHAI + " phụ trách toàn bộ; phần AI làm được khai riêng.")
table(sh(13, 9), [
    ["A", "Yêu cầu: 20 RAW, 18 US, 60 AC, 15 use case", "Toàn bộ", "AI-012", "100%"],
    ["A", "Thiết kế: kiến trúc, 16 bảng, 13 biểu đồ", "Toàn bộ", "AI-004", "100%"],
    ["A", "Mã nguồn: 77 API, 13 trang giao diện", "Toàn bộ", "AI-001, 008, 010, 013 … 016", "100%"],
    ["A", "Kiểm thử: 592 test máy chủ, 114 test giao diện", "Toàn bộ", "AI-002, 009, 011, 013, 014", "100%"],
    ["A", "Tài liệu, triển khai: Docker, CI, hướng dẫn cài đặt", "Toàn bộ", "AI-003, 006, 007, 016", "100%"],
], header=[None, None, "Phụ trách", "Nhật ký AI", None])
text(sh(13, 8), "Báo cáo: mục 11.3–11.4, Bảng 11.4, Bảng 11.5, Phụ lục A")
notes(13, "[Slide 13. Đóng góp của thành viên]\nThời lượng: 0:45, kết thúc ở mốc 13:45.\n"
      "A = " + KHAI + ".",
      "Em phụ trách toàn bộ dự án. Cột nhật ký AI cho biết phần nào có AI hỗ trợ; chi tiết từng lần ở Phụ lục A của báo cáo.")

# ------------------------------------------------------------------ 14. Kết luận
text(sh(14, 7), "Đạt cả bốn mục tiêu trên test; Ban quản trị là vai giả lập nên đơn giá do nhóm quy định.")
paras(sh(14, 11), [(0, "**MT-01 Đạt:** 23/23 AC cư dân"),
                   (1, "**MT-02 Đạt:** khớp sổ độc lập, lệch 0 đ"),
                   (2, "**MT-03 Đạt:** 0 lần nộp trùng"),
                   (2, "**MT-04 Đạt:** 100/100 lần ≤ 2 giây")])
paras(sh(14, 14), [(0, "Không có khách hàng thật, đơn giá do nhóm quy định"),
                   (1, "Mã từ Sprint 3 phần lớn do AI viết, không có người thứ hai đọc; chưa cài Windows"),
                   (2, "Chưa xử lý nộp thừa; chưa đo độ phủ mã")])
paras(sh(14, 17), [(0, "Trước bàn giao: cài Windows, nhờ người ngoài đọc mã"),
                   (1, "v2.0: phí gửi xe, thu hộ điện, nước, internet"),
                   (2, "Số dư chuyển kỳ khi nộp thừa")])
text(sh(14, 19), "**Bài học lớn nhất:** " + R("bai_hoc", "bài học lớn nhất") + "")
notes(14, "[Slide 14. Kết luận và hướng phát triển]\nThời lượng: 0:45, kết thúc ở mốc 14:30.",
      "Đối chiếu với bốn mục tiêu ban đầu: hồ sơ cư dân, tính đúng số phải thu, chống ghi trùng và tốc độ tra cứu đều đạt "
      "trên test. Ban quản trị là vai giả lập nên đơn giá do nhóm quy định. Hạn chế lớn nhất là mã từ Sprint 3 phần lớn do AI viết và không có "
      "người thứ hai đọc, và chưa cài thử trên Windows; ngoài ra chưa xử lý trường hợp hộ nộp thừa. Phiên bản 2.0 bổ sung phí gửi xe "
      "và các khoản thu hộ. Em xin cảm ơn thầy cô và các bạn đã lắng nghe.")

# ------------------------------------------------------------------ 15. Cảm ơn
paras(sh(15, 9), [(0, "**Repository:** " + REPO + " (nhánh main)"),
                  (1, "**Bản demo:** chạy cục bộ: chay-demo.bat hoặc Docker Compose"),
                  (2, "**Video demo:** " + R("video", "link hoặc không có"))])
notes(15, "[Slide 15. Cảm ơn và thông tin sản phẩm]\nHiển thị trong suốt phần vấn đáp. Tài khoản demo không ghi trên slide; "
      "gửi kèm khi nộp bài.", "")

# ------------------------------------------------------------------ 17–21. Phụ lục
table(sh(17, 8), [
    ["RAW-006", "US-009", "UC-010", "KyThuService, KhoanPhaiThu; bảng khoan_phai_thu", "thuphi/KyThuService", "ThuPhiTest.US009_LapKy", "Đạt"],
    ["RAW-007, RAW-008", "US-010", "UC-011", "NopTienService, LanNop; bảng lan_nop", "thuphi/NopTienService", "ThuPhiTest.US010_GhiNop; GiaoDichNopTienTest", "Đạt"],
    ["RAW-014", "US-011", "UC-011", "Mã phiên; lan_nop.ma_phien UNIQUE", "thuphi/NopTienService", "ThuPhiTest.US011_ChongGhiTrung; GiaoDichNopTienTest", "Đạt"],
    ["RAW-010", "US-014", "UC-014", "CongNoService", "thuphi/CongNoService", "CongNoThongKeTest; HieuNangTest", "Đạt"],
])
text(sh(17, 7), "Báo cáo: Bảng 11.3")
text(sh(18, 2), "P2. Biểu đồ trình tự UC-011")
picture(18, 8, os.path.join(HINH, "H5_1_trinh_tu_uc011.png"), box=(int(0.4 * EMU), int(1.0 * EMU), int(9.2 * EMU), int(5.35 * EMU)))
picture(19, 8, os.path.join(HINH, "H6_4_luoc_do_csdl.png"), box=(int(0.4 * EMU), int(1.0 * EMU), int(9.2 * EMU), int(5.35 * EMU)))
text(sh(20, 2), "P4. Test case UC-011 và danh sách lỗi")
table(sh(20, 8), [
    ["TC-011-01", "H002 phải thu 476.000; ghi nộp 300.000", "Còn thiếu 176.000; có lần nộp mới", "Đạt"],
    ["TC-011-05", "Còn thiếu 647.500; ghi nộp 1.000.000", "Từ chối, báo vượt số còn thiếu", "Đạt"],
    ["TC-011-07", "Gửi lại cùng mã phiên", "Không ghi thêm; số đã thu không đổi", "Đạt"],
    ["TC-011-09", "4 yêu cầu cùng mã phiên đến cùng lúc", "Một lần nộp", "Đạt"],
])
paras(sh(20, 9), [(0, "**BUG-004** (trung bình, đã sửa): ký tự thoát \\ trong LIKE đúng trên H2, hỏng trên MySQL"),
                  (1, "**BUG-005** (trung bình, đã sửa): nút Lưu bị khóa khi bấm Back về trang ghi nộp"),
                  (2, "**BUG-007** (nhẹ, đã sửa): test do AI viết so sánh sai chuỗi HTML")])
text(sh(20, 7), "Báo cáo: Bảng 8.3, Bảng 8.7")
table(sh(21, 8), [
    ["AI-001 " + KHAI, "Mã nguồn 6 user story Sprint 3", "Khoảng 30 tệp Java, 6 trang giao diện", "Giữ", "123 test; thử trên trình duyệt; đo NFR-002"],
    ["AI-002 " + KHAI, "Test Sprint 3", "44 test mới theo AC", "Sửa 1 test so sánh sai chuỗi HTML", "Chạy toàn bộ: 123/123 đạt"],
    ["AI-013 " + KHAI, "Nghiệp vụ mở rộng, DbGateway, tìm lỗi", "Flyway V5 … V15; hơn 40 lỗi được ghi lại", "Bỏ 15 lớp gateway chỉ chuyển tiếp", "Test trên H2, MySQL; làm hỏng luật xem test có đỏ"],
])
sh(21, 9).top = int(5.4 * EMU)
text(sh(21, 9), "Đủ 16 lần AI-001 … AI-016 ở Phụ lục A.")
text(sh(21, 7), "Báo cáo: Phụ lục A, mục 10.2")
for n, h in ((16, "[Phụ lục]\nĐặt sau slide 15; chỉ mở khi hội đồng hỏi. Trong chế độ trình chiếu, gõ số slide rồi nhấn Enter."),
             (17, "[P1. Ma trận truy vết các nghiệp vụ thu phí] Nguồn: Bảng 11.3."),
             (18, "[P2. Biểu đồ trình tự UC-011] Nguồn: mục 5.2, Hình 5.1."),
             (19, "[P3. Lược đồ cơ sở dữ liệu: 16 bảng] Nguồn: mục 6.4, Hình 6.4."),
             (20, "[P4. Test case UC-011 và lỗi tiêu biểu] Nguồn: Bảng 8.3, 8.7."),
             (21, "[P5. Nhật ký AI mức 3] Nguồn: Phụ lục A.")):
    S[n].notes_slide.notes_text_frame.text = h

prs.save(OUT)
print("Đã ghi", OUT)
