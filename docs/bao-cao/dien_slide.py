"""Điền mẫu slide IT3180 bằng dữ liệu dự án BlueMoon (Nhóm 31).

Chạy:  python dien_slide.py <mau.pptx> <output.pptx>
Số liệu khớp với báo cáo BlueMoon_Bao_cao_v2.docx (ngày 25/12/2026). Chữ trong [ ] là phần nhóm tự điền.
"""
import copy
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
paras(sh(1, 5), [(0, "Nhóm 31 – Lớp [mã lớp]"), (1, "Giảng viên hướng dẫn: Nguyễn Mạnh Tuấn"),
                 (2, "Hà Nội, [ngày trình bày]")])
notes(1, "[Slide 1. Bìa]\nThời lượng: 0:15, kết thúc ở mốc 0:15. Người trình bày (đề xuất): " + KHAI + ".",
      "Kính chào thầy cô và các bạn. Nhóm 31 xin trình bày kết quả project Phần mềm quản lý thu phí chung cư BlueMoon.")

# ------------------------------------------------------------------ 2. Thành viên
table(sh(2, 16), [
    [KHAI, "[MSSV]", "Trưởng nhóm, Scrum Master; kế hoạch, kiến trúc, phát hành", "Bài toán, quy trình, sử dụng AI (3, 6, 12)"],
    ["[Họ tên]", "[MSSV]", "BA: yêu cầu thô, user story, đặc tả UC-011", "Yêu cầu, use case (4–5)"],
    ["[Họ tên]", "[MSSV]", "Dev backend: service, CSDL, giao dịch nộp tiền", "Kiến trúc, thiết kế (7–8)"],
    ["[Họ tên]", "[MSSV]", "Dev giao diện: màn hình, phân quyền giao diện", "Sản phẩm, demo (9–10)"],
    ["[Họ tên]", "[MSSV]", "Tester: test theo AC, hiệu năng, UAT", "Kiểm thử, đóng góp, kết luận (11, 13–14)"],
])
notes(2, "[Slide 2. Thành viên và nội dung trình bày]\nThời lượng: 0:30, kết thúc ở mốc 0:45. Người trình bày (đề xuất): "
      + KHAI + ".\nPhân công trình bày là đề xuất theo vai trò ở mục 3.1 của báo cáo; nhóm sửa lại nếu khác.",
      "Nhóm chúng em có năm thành viên theo năm vai trò: quản lý dự án, phân tích nghiệp vụ, lập trình backend, lập trình "
      "giao diện và kiểm thử. Mỗi bạn trình bày phần mình trực tiếp phụ trách, theo thứ tự trong bảng.")

# ------------------------------------------------------------------ 3. Bài toán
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
notes(3, "[Slide 3. Bài toán, tầm nhìn và phạm vi]\nThời lượng: 1:00, kết thúc ở mốc 1:45. Người trình bày (đề xuất): " + KHAI + ".",
      "Ban quản trị BlueMoon đang quản lý cư dân và thu phí bằng Excel và tin nhắn. Hồ sơ hộ dễ lệch khi có người chuyển đi, "
      "chuyển đến; số phải thu tính tay dễ nhầm; một hộ nộp hai, ba lần thì dễ ghi sót hoặc ghi trùng. Vì vậy sản phẩm hướng "
      "tới việc biết chắc mỗi hộ phải nộp, đã nộp và còn thiếu bao nhiêu. Chúng em cụ thể hóa thành bốn mục tiêu đo được trong "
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
notes(4, "[Slide 4. Từ yêu cầu đến Product Backlog]\nThời lượng: 1:00, kết thúc ở mốc 2:45. Người trình bày (đề xuất): BA.",
      "Chúng em thu được 20 yêu cầu thô từ việc đọc đề bài và đóng vai thủ quỹ, cư dân, Ban quản trị. Đóng vai mang lại hai "
      "nhu cầu ẩn: khoản từ thiện không được tính thành nợ, và bấm lưu hai lần không được ghi thành hai lần nộp. Các yêu cầu "
      "được phân rã thành 5 epic, 10 feature và 18 user story, tổng 58 story point chia vào ba sprint; 13 story mức Must, 5 "
      "mức Should. User story quan trọng nhất là ghi nộp tiền: ngoài trường hợp nộp một phần, chúng em viết tiêu chí cho trường "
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
notes(5, "[Slide 5. Use case trọng tâm]\nThời lượng: 1:00, kết thúc ở mốc 3:45. Người trình bày (đề xuất): BA.",
      "Use case cốt lõi là UC-011 Ghi nhận nộp phí, do thủ quỹ thực hiện sau khi cán bộ thu phí đã lập kỳ. Luồng chính ngắn, "
      "nhưng phần khó nằm ở các nhánh thay thế. Nhánh 7a: thủ quỹ bấm lưu lần nữa, hoặc mạng rớt rồi gửi lại, thì hệ thống nhận "
      "ra mã phiên đã dùng và không ghi thêm. Nhánh 8b: số tiền vượt số còn thiếu thì từ chối nhưng giữ nguyên dữ liệu đã "
      "nhập. Nhánh 10a: lỗi giữa chừng thì không ghi gì. Nếu sai ở use case này, Ban quản trị sẽ có số tiền thu sai mà không "
      "biết.")

# ------------------------------------------------------------------ 6. Sprint
text(sh(6, 7), "Đủ 58/58 SP trong ba sprint, nhưng việc dồn vào cuối mỗi sprint; Sprint 3 còn review, cài Windows và UAT.")
table(sh(6, 9), [
    ["1", "17 SP, 50,5 giờ", "17 SP, 54,5 giờ", "+4 giờ: thêm gói cài Windows, CI; mã dồn vào một commit → từ Sprint 2 dùng nhánh, PR"],
    ["2", "22 SP, 50 giờ", "22 SP, 51 giờ", "Tuần đầu không có commit, dồn vào 05/12; PR gộp khi chỉ có CI, chưa review"],
    ["3", "19 SP, 51 giờ", "19 SP có mã, test (18/12)", "Mã do AI viết trong một ngày; review, cài Windows, UAT dời sang sau 25/12"],
    ["Tổng", "58 SP", "58 SP", ""],
], last_proto=4)
text(sh(6, 11), "**Cách làm việc:** Sprint Backlog, Burndown trong Excel; nhánh sprintN/…, PR có CI chạy mvn test; DoD 9 điều. "
     "Thay đổi rút ra: chia task ≤ 3 giờ, nhận việc từ ngày đầu sprint – Sprint 3 vẫn chưa làm được.")
text(sh(6, 8), "Báo cáo: mục 3.2–3.4, Bảng 11.1")
notes(6, "[Slide 6. Kế hoạch và thực hiện theo sprint]\nThời lượng: 1:15, kết thúc ở mốc 5:00. Người trình bày (đề xuất): "
      + KHAI + ".",
      "Nhóm làm Scrum ba sprint, mỗi sprint hai tuần, tổng 58 story point. Sprint 1 xong đủ nhưng tốn thêm bốn giờ cho gói "
      "cài đặt và CI, và mã bị dồn vào một commit; từ Sprint 2 chúng em chuyển sang nhánh và pull request. Sprint 2 xong đủ "
      "nhưng tuần đầu không có tiến độ, và pull request được gộp khi mới có CI, chưa ai review. Sprint 3 có đủ mã và test, "
      "nhưng mã do công cụ AI viết trong một ngày, nên theo định nghĩa hoàn thành vẫn còn review, cài trên Windows và "
      "UAT lần hai. Bài học về quy trình: chia việc nhỏ và nhận việc ngay từ ngày đầu sprint.")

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
    ["Đánh đổi", "Năng lực nhóm", "Spring mới với nhóm; máy BQT cần Java 21"],
], header=[None, None, "Web Spring Boot"])
text(sh(7, 28), "**Công nghệ:** Java 21, Spring Boot 4.1.1 (REST, Security, Data JPA), React 19; H2 khi chạy thử, MySQL khi dùng thật")
text(sh(7, 8), "Báo cáo: mục 6.1, Bảng 6.1; sơ đồ bên trái rút gọn từ Hình 6.1")
notes(7, "[Slide 7. Kiến trúc và lựa chọn công nghệ]\nThời lượng: 1:00, kết thúc ở mốc 6:00. Người trình bày (đề xuất): Dev backend.",
      "Chúng em so sánh hai phương án: ứng dụng desktop JavaFX dùng chung cơ sở dữ liệu và ứng dụng web Spring Boot. Nhóm "
      "chọn web vì ba lý do gắn với yêu cầu: nhiều thành viên Ban quản trị dùng chung một máy chủ; quyền được khai báo theo "
      "bảng dữ liệu ở một chỗ, đáp ứng NFR-001 và NFR-003; và giao dịch tiền, khóa dòng được gom ở một cổng là DbGateway. Cái giá phải "
      "trả là Spring mới với cả nhóm và máy của Ban quản trị phải cài Java 21. Sơ đồ bên trái là các tầng: giao diện React gọi REST API, "
      "service xử lý nghiệp vụ, mọi truy cập dữ liệu đi qua DbGateway.")

# ------------------------------------------------------------------ 8. Thiết kế
text(sh(8, 7), "Hai quyết định thiết kế giữ cho tiền không bị ghi trùng hay ghi thiếu, kể cả khi bấm lưu nhiều lần "
     "hoặc hai người ghi cùng lúc.")
text(sh(8, 9), "NopTienApiController")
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
notes(8, "[Slide 8. Quyết định thiết kế tiêu biểu]\nThời lượng: 1:00, kết thúc ở mốc 7:00. Người trình bày (đề xuất): Dev backend.\n"
      "Singleton, MVC, Repository là mẫu của framework; hai quyết định trên slide là nhóm tự thiết kế.",
      "Em xin trình bày hai quyết định thiết kế. Thứ nhất là khóa lũy đẳng: mỗi lần mở form ghi tiền, hệ thống sinh một mã "
      "phiên; cột mã phiên trong bảng lần nộp là duy nhất, và service tìm mã phiên trước khi ghi. Nhờ vậy bấm lưu hai lần, "
      "rớt mạng rồi gửi lại, hay bốn yêu cầu đến cùng lúc đều chỉ ghi một lần nộp; các test case trên slide chứng minh điều này. "
      "Thứ hai, toàn bộ việc ghi nằm trong một giao dịch và khóa dòng khoản phải thu trước khi kiểm tra, nên lỗi giữa chừng "
      "không để lại gì, và hai lần nộp cùng lúc không thể vượt số còn thiếu.")

# ------------------------------------------------------------------ 9. Kết quả xây dựng
text(sh(9, 7), "18/18 user story có mã và đạt mọi tiêu chí chấp nhận; 6 story Sprint 3 chưa đủ DoD (chưa có người review).")
table(sh(9, 9), [
    ["Tài khoản, phân quyền", "US-016, US-017", "Hoàn thành"],
    ["Cư dân", "US-001 … US-006", "Hoàn thành"],
    ["Khoản thu, ghi nộp", "US-008 … US-011", "Hoàn thành"],
    ["Đóng góp, xác nhận, công nợ, thống kê", "US-012 … US-015", "Một phần: đạt AC, chờ DoD"],
    ["Tra cứu cư dân; cá nhân", "US-007, US-018", "Một phần: đạt AC, chờ DoD"],
])
picture(9, 10, os.path.join(HINH, "A_cong_no.png"))
text(sh(9, 11), "Hộ còn thiếu tháng 12/2026: 6 hộ, tổng 2.222.600 đ (Hình 7.3)")
text(sh(9, 13), "**Khối lượng:** 13 trang React · 77 API · 16 bảng CSDL · 571 test máy chủ, 87 test giao diện (cách đếm: Bảng 7.3)")
text(sh(9, 8), "Báo cáo: mục 7.3, 7.4, Bảng 7.3, Bảng 11.2")
notes(9, "[Slide 9. Kết quả xây dựng]\nThời lượng: 0:45, kết thúc ở mốc 7:45. Người trình bày (đề xuất): Dev giao diện.",
      "Đến phiên bản nộp, cả 18 user story đều có mã và đạt mọi tiêu chí chấp nhận. Mười hai story của Sprint 1 và 2 đã "
      "hoàn thành theo định nghĩa hoàn thành. Sáu story của Sprint 3 chúng em ghi là một phần, vì chưa được thành viên khác "
      "review. Sản phẩm có 13 trang giao diện, 77 API, 16 bảng dữ liệu và hơn 650 test tự động. Sau đây em xin demo "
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
notes(10, "[Slide 10. Demo luồng nghiệp vụ chính]\nThời lượng: 2:30, kết thúc ở mốc 10:15. Người trình bày (đề xuất): "
      "Dev giao diện.\nChuẩn bị: chạy chay-demo.bat trên dữ liệu demo mới (xóa thư mục data/demo trước), đăng nhập sẵn tài "
      "khoản thủ quỹ và cán bộ thu phí ở hai cửa sổ; số tiền 647.500 là phí dịch vụ của H004 (92,5 m² × 7.000 đ). "
      "Chuẩn bị video quay sẵn đúng kịch bản để thay nếu demo trực tiếp gặp sự cố.",
      "Kịch bản là ghi nhận nộp phí cho hộ H004. Em đang đăng nhập bằng tài khoản thủ quỹ; hộ này còn thiếu 647.500 đồng phí "
      "dịch vụ. Em thử nhập một triệu: hệ thống từ chối vì vượt số còn thiếu, và dữ liệu em đã nhập vẫn giữ nguyên. Em nhập "
      "300.000 và bấm đúp nút Lưu: chỉ có một phiếu, số còn thiếu còn 347.500. Em mở giấy xác nhận của phiếu này. Giả sử em "
      "ghi nhầm: em hủy phiếu và ghi lý do, số còn thiếu trở lại 647.500 nhưng phiếu cũ vẫn được giữ. Cuối cùng em chuyển "
      "sang cửa sổ cán bộ thu phí để xem danh sách hộ còn thiếu và thống kê thực thu.")

# ------------------------------------------------------------------ 11. Kiểm thử
text(sh(11, 7), "60/60 tiêu chí chấp nhận có test đạt; chưa đạt tiêu chí kết thúc vì MySQL còn 1/565 test hỏng và chưa "
     "chạy UAT lần 2.")
table(sh(11, 9), [
    ["Đơn vị, chức năng, API", "Tự động", "451", "447", "0 / 4"],
    ["Đồng thời, hiệu năng", "Tự động", "120", "113", "0 / 7"],
    ["Giao diện (Vitest)", "Tự động", "87", "87", "0"],
    ["Kịch bản UAT", "Thủ công", "23", "0", "0 / 23"],
    ["Tổng (trên H2)", "", "681", "647", "0 / 34"],
], header=[None, None, None, None, "Không đạt / chưa chạy"], last_proto=5)
paras(sh(11, 10), [
    (0, "Phi chức năng"),
    (1, "**NFR-002** 100/100 lần ≤ 2 giây; thống kê cả năm trung vị 9 ms (500 hộ, 12.000 giao dịch)"),
    (1, "**NFR-001, 003** Mọi yêu cầu trái quyền của 5 vai trò bị từ chối"),
    (1, "**NFR-004** 4 yêu cầu cùng mã phiên → 1 lần nộp"),
    (4, "Lỗi"),
    (5, "**BUG-025** lập kỳ trên MySQL trộn diện tích cũ và mới: đã sửa; **BUG-030** deadlock 3 lần liền khi tải dồn dập: còn mở"),
    (5, "**Chưa đo:** cài trên Windows (NFR-006)"),
])
text(sh(11, 8), "Báo cáo: mục 8.4–8.7, Bảng 8.5–8.8")
notes(11, "[Slide 11. Kiểm thử và chất lượng]\nThời lượng: 1:15, kết thúc ở mốc 11:30. Người trình bày (đề xuất): Tester.",
      "Mỗi tiêu chí chấp nhận trong 60 tiêu chí đều có test tự động đạt. Trên H2 không test nào hỏng; mười một test bỏ qua vì "
      "cần MySQL, Redis hoặc chỉ dùng để đo. Trên MySQL còn một trên 565 test hỏng: khi dồn mọi thao tác vào rất ít dòng, có "
      "thao tác gặp deadlock cả ba lần; dữ liệu không sai nhưng người dùng phải bấm lại. Cộng với 23 bước UAT lần hai chưa chạy, "
      "chúng em chưa đạt tiêu chí kết thúc. Về hiệu năng, 100 trên 100 lần dưới 2 giây với 500 hộ và 12.000 giao dịch. Lỗi tiêu "
      "biểu là BUG-025: lập kỳ trộn diện tích cũ với mới khi có người sửa căn hộ cùng lúc, chỉ tìm được nhờ chạy song song rồi so "
      "với chạy lần lượt.")

# ------------------------------------------------------------------ 12. AI
text(sh(12, 7), "Nhật ký ghi 15 lần dùng AI, phần lớn ở mức 3; AI tự phát hiện lỗi của mình nhờ chạy test, nhưng mã chưa được "
     "nhóm review.")
cd = CategoryChartData()
cd.categories = ["Mức 1", "Mức 2", "Mức 3"]
cd.add_series("Số lần", (0, 2, 12))  # AI-008, AI-010 mức 2; AI-015 nhóm chưa khai mức
ch = sh(12, 9).chart
ch.replace_data(cd)
if ch.has_title:
    paras_t = ch.chart_title.text_frame
    paras_t.paragraphs[0].runs[0].text = "Số lần dùng AI đã ghi, theo mức"
    for r in paras_t.paragraphs[0].runs[1:]:
        r.text = ""
text(sh(12, 10), "AI-015 (Codex) chưa khai mức; Sprint 1–2: [nhóm bổ sung]")
text(sh(12, 12), "**Không dùng AI cho:** [nhóm khai, mục 10.2]. **Chưa làm được:** mọi phần AI viết phải qua PR có review (quy ước 3.6)")
text(sh(12, 13), "Tình huống AI-002: test do AI viết")
text(sh(12, 15), "**AI tạo ra:** CaNhanTest kiểm tra trang có chuỗi \"Hoàng Thị Em\"")
text(sh(12, 17), "**Sai ở đâu:** Thymeleaf mã hóa chữ có dấu (Ho&agrave;ng) nên test luôn hỏng")
text(sh(12, 19), "**Phát hiện:** chạy toàn bộ mvn test: 1 test hỏng (BUG-007)")
text(sh(12, 21), "**Thay đổi:** test do AI viết phải chạy và đọc lại theo AC; không sửa test cho \"xanh\" bằng cách làm yếu điều kiện")
text(sh(12, 8), "Báo cáo: mục 10.2, Bảng 10.3, Phụ lục A")
notes(12, "[Slide 12. Sử dụng AI trong dự án]\nThời lượng: 1:30, kết thúc ở mốc 13:00. Người trình bày (đề xuất): " + KHAI
      + " (người trực tiếp dùng Claude Code).\nSố liệu Sprint 1–2 nhóm bổ sung vào Phụ lục A rồi sửa biểu đồ.",
      "Nhật ký AI của nhóm hiện ghi 15 lần, trong đó 12 lần ở mức 3: Claude Code viết mã và test Sprint 3, nghiệp vụ mở rộng và "
      "phần lõi truy cập dữ liệu, vẽ biểu đồ và soạn bản nháp báo cáo, slide; Astra, Neon sinh mã trong hai đợt tái cấu trúc. Tình huống em muốn kể là AI-002: AI viết "
      "test kiểm tra trang có chuỗi tên người dùng, nhưng Thymeleaf mã hóa chữ có dấu nên test luôn hỏng. Lỗi được phát hiện "
      "ngay khi chạy toàn bộ test. Bài học là test do AI viết phải được chạy và đọc lại theo tiêu chí chấp nhận. Điều nhóm "
      "chưa làm được là review mã AI viết trước khi gộp; việc này nằm trong kế hoạch trước UAT lần hai.")

# ------------------------------------------------------------------ 13. Đóng góp
text(sh(13, 7), "Chia việc theo vai trò; mức đóng góp [chờ nhóm thống nhất]. Mọi commit đều từ tài khoản của "
     + KHAI + " nên không dùng làm căn cứ.")
table(sh(13, 9), [
    ["A", "Kế hoạch, Sprint Backlog, kiến trúc, phát hành; điều khiển Claude Code (AI-001 … 007, 009, 011, 013, 014)", "[…] / […]", "[…] / […] / 11", "[%]"],
    ["B", "BA: 20 RAW, 18 US, 60 AC, đặc tả UC-011", "[…] / […]", "[…]", "[%]"],
    ["C", "Dev backend: [user story, module phụ trách]", "[…] / […]", "[…]", "[%]"],
    ["D", "Dev giao diện: [user story, màn hình phụ trách]", "[…] / […]", "[…]", "[%]"],
    ["E", "Tester: [test, NFR, UAT phụ trách]", "[…] / […]", "[…]", "[%]"],
    ["Tổng", "", "", "", "100%"],
], last_proto=5)
text(sh(13, 8), "Báo cáo: mục 11.3–11.5, Bảng 11.9, Bảng 11.10, Phụ lục D")
notes(13, "[Slide 13. Đóng góp của thành viên]\nThời lượng: 0:45, kết thúc ở mốc 13:45. Người trình bày (đề xuất): Tester.\n"
      "A = " + KHAI + "; B … E theo thứ tự ở slide 2. Các ô […] và % điền theo Bảng 11.9, 11.10 sau khi nhóm thống nhất.",
      "Mỗi thành viên phụ trách một vai trò như trong bảng. Số sản phẩm thực hiện và rà soát được đếm từ các bảng cuối chương "
      "của báo cáo. Repository hiện chỉ có commit từ tài khoản trưởng nhóm, nên nhóm không dùng số commit làm căn cứ mà dựa "
      "vào phiếu đóng góp cá nhân và biên bản họp ở mục 11.3.")

# ------------------------------------------------------------------ 14. Kết luận
text(sh(14, 7), "Đạt MT-01, MT-03, MT-04; MT-02 mới đạt trên test vì đơn giá chưa được Ban quản trị chốt.")
paras(sh(14, 11), [(0, "**MT-01 Đạt:** 23/23 AC cư dân"),
                   (1, "**MT-02 Một phần:** đúng công thức, chưa đối chiếu sổ BQT"),
                   (2, "**MT-03 Đạt:** 0 lần nộp trùng"),
                   (2, "**MT-04 Đạt:** 100/100 lần ≤ 2 giây")])
paras(sh(14, 14), [(0, "Đơn giá còn là số giả lập"),
                   (1, "Mã từ Sprint 3 do AI viết, chưa review; chưa cài Windows; MySQL còn 1 test hỏng"),
                   (2, "Chưa xử lý nộp thừa; chưa đo độ phủ mã")])
paras(sh(14, 17), [(0, "Trước bàn giao: review, cài Windows, UAT 28/12"),
                   (1, "v2.0: phí gửi xe, thu hộ điện, nước, internet"),
                   (2, "Số dư chuyển kỳ khi nộp thừa")])
text(sh(14, 19), "**Bài học lớn nhất:** chia nhỏ việc và review trong ngày; kể cả khi AI viết mã, người gộp phải hiểu được phần mình gộp")
notes(14, "[Slide 14. Kết luận và hướng phát triển]\nThời lượng: 0:45, kết thúc ở mốc 14:30. Người trình bày (đề xuất): Tester.",
      "Đối chiếu với bốn mục tiêu ban đầu: hồ sơ cư dân, chống ghi trùng và tốc độ tra cứu đều đạt; tính đúng số phải thu mới "
      "đạt trên test, vì Ban quản trị chưa chốt đơn giá thật. Hạn chế lớn nhất là mã từ Sprint 3 chưa được thành viên "
      "nào review và chưa cài thử trên Windows; ngoài ra chưa xử lý trường hợp hộ nộp thừa. Trước khi bàn giao, nhóm "
      "sẽ làm xong các việc này và UAT lần hai ngày 28/12; phiên bản 2.0 bổ sung phí gửi xe và các khoản thu hộ. Bài học lớn "
      "nhất của nhóm là chia nhỏ việc và review ngay trong ngày. Chúng em xin cảm ơn thầy cô và các bạn đã lắng nghe.")

# ------------------------------------------------------------------ 15. Cảm ơn
paras(sh(15, 9), [(0, "**Repository:** " + REPO + ", tag [v0.3.0-sprint3]"),
                  (1, "**Bản demo:** gói zip ở mục Releases, chạy chay-demo.bat"),
                  (2, "**Video demo:** [link]")])
notes(15, "[Slide 15. Cảm ơn và thông tin sản phẩm]\nHiển thị trong suốt phần vấn đáp. Tài khoản demo không ghi trên slide; "
      "gửi kèm khi nộp bài.", "")

# ------------------------------------------------------------------ 17–21. Phụ lục
table(sh(17, 8), [
    ["RAW-006", "US-009", "UC-010", "KyThuService, KhoanPhaiThu; bảng khoan_phai_thu", "thuphi/KyThuService", "ThuPhiTest.US009_LapKy", "Đạt"],
    ["RAW-007, RAW-008", "US-010", "UC-011", "NopTienService, LanNop; bảng lan_nop", "thuphi/NopTienService", "ThuPhiTest.US010_GhiNop; GiaoDichNopTienTest", "Đạt"],
    ["RAW-014", "US-011", "UC-011", "Mã phiên; lan_nop.ma_phien UNIQUE", "thuphi/NopTienService", "ThuPhiTest.US011_ChongGhiTrung; GiaoDichNopTienTest", "Đạt"],
    ["RAW-010", "US-014", "UC-014", "CongNoService", "thuphi/CongNoService", "CongNoThongKeTest; HieuNangTest", "Đạt AC, chờ DoD"],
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
    ["AI-001 " + KHAI, "Mã nguồn 6 user story Sprint 3", "Khoảng 30 tệp Java, 6 trang giao diện", "Giữ; chờ review PR (T25)", "123 test; thử trên trình duyệt; đo NFR-002"],
    ["AI-002 " + KHAI, "Test Sprint 3", "44 test mới theo AC", "Sửa 1 test so sánh sai chuỗi HTML", "Chạy toàn bộ: 123/123 đạt"],
    ["AI-013 " + KHAI, "Nghiệp vụ mở rộng, DbGateway, tìm lỗi", "Flyway V5 … V15; hơn 40 lỗi được ghi lại", "Bỏ 15 lớp gateway chỉ chuyển tiếp", "Test trên H2, MySQL; làm hỏng luật xem test có đỏ"],
])
sh(21, 9).top = int(5.4 * EMU)
text(sh(21, 9), "Đủ 15 lần AI-001 … AI-015 ở Phụ lục A; mức AI của Sprint 1–2 nhóm bổ sung.")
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
