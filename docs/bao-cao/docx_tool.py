"""Hàm tiện ích để điền template báo cáo IT3180 (.docx) bằng python-docx.

Quy ước chuỗi nội dung:
  {{chữ}}  -> "[chữ]" màu xám: chỗ nhóm còn phải tự điền
  **chữ**  -> chữ đậm
  \n       -> xuống đoạn (trong ô bảng hoặc đoạn văn)
"""
import copy
import re

from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm
from docx.table import Table
from PIL import Image

GREY = "6B7280"
TOKEN = re.compile(r"(\{\{.*?\}\}|\*\*.*?\*\*)")
RPR_ORDER = ["rStyle", "rFonts", "b", "bCs", "i", "iCs", "caps", "smallCaps", "strike", "dstrike",
             "outline", "shadow", "emboss", "imprint", "noProof", "snapToGrid", "vanish", "webHidden",
             "color", "spacing", "w", "kern", "position", "sz", "szCs", "highlight", "u", "effect",
             "bdr", "shd", "fitText", "vertAlign", "rtl", "cs", "em", "lang", "eastAsianLayout"]
W14 = "http://schemas.microsoft.com/office/word/2010/wordml"


def _set(rpr, tag, **attrs):
    """Đặt phần tử con của rPr đúng thứ tự schema."""
    for e in rpr.findall(qn("w:" + tag)):
        rpr.remove(e)
    el = OxmlElement("w:" + tag)
    for k, v in attrs.items():
        el.set(qn("w:" + k), v)
    idx = RPR_ORDER.index(tag)
    for i, child in enumerate(rpr):
        name = child.tag.split("}")[1]
        if name in RPR_ORDER and RPR_ORDER.index(name) > idx:
            rpr.insert(i, el)
            return el
    rpr.append(el)
    return el


def clean_rpr(rpr):
    rpr = copy.deepcopy(rpr) if rpr is not None else OxmlElement("w:rPr")
    for e in rpr.findall(qn("w:color")):
        rpr.remove(e)
    for e in rpr.findall(qn("w:b")):
        if e.get(qn("w:val")) in ("0", "false"):
            rpr.remove(e)
    return rpr


def strip_ids(el):
    for e in el.iter():
        for a in list(e.attrib):
            if a.startswith("{%s}" % W14) and a.split("}")[1] in ("paraId", "textId"):
                del e.attrib[a]
    for tag in ("w:bookmarkStart", "w:bookmarkEnd"):
        for b in el.findall(".//" + qn(tag)):
            b.getparent().remove(b)
    return el


def make_runs(text, base, mono=False):
    runs = []
    for seg in TOKEN.split(text):
        if not seg:
            continue
        grey = bold = False
        if seg.startswith("{{"):
            seg, grey = "[" + seg[2:-2] + "]", True
        elif seg.startswith("**"):
            seg, bold = seg[2:-2], True
        r = OxmlElement("w:r")
        rpr = copy.deepcopy(base)
        if bold:
            _set(rpr, "b")
        if grey:
            _set(rpr, "color", val=GREY)
        if mono:
            _set(rpr, "rFonts", ascii="Consolas", hAnsi="Consolas", cs="Consolas")
            _set(rpr, "sz", val="18")
        if len(rpr):
            r.append(rpr)
        t = OxmlElement("w:t")
        t.text = seg
        t.set("{http://www.w3.org/XML/1998/namespace}space", "preserve")
        r.append(t)
        runs.append(r)
    return runs


def _first_rpr(p):
    r = p.find(qn("w:r"))
    if r is not None and r.find(qn("w:rPr")) is not None:
        return r.find(qn("w:rPr"))
    ppr = p.find(qn("w:pPr"))
    if ppr is not None and ppr.find(qn("w:rPr")) is not None:
        return ppr.find(qn("w:rPr"))
    return None


def set_para(p, text, base=None, mono=False):
    """Thay toàn bộ nội dung chữ của đoạn p (giữ pPr)."""
    base = clean_rpr(base if base is not None else _first_rpr(p))
    if "**" in text:  # có đánh dấu đậm riêng: phần còn lại để chữ thường
        for e in base.findall(qn("w:b")) + base.findall(qn("w:bCs")):
            base.remove(e)
    for r in p.findall(qn("w:r")) + p.findall(qn("w:hyperlink")):
        p.remove(r)
    for r in make_runs(text, base, mono):
        p.append(r)


def grey_groups(p):
    groups, cur = [], []
    for child in p:
        if child.tag == qn("w:r"):
            rpr = child.find(qn("w:rPr"))
            c = rpr.find(qn("w:color")) if rpr is not None else None
            if c is not None and c.get(qn("w:val")) == GREY:
                cur.append(child)
                continue
        if cur:
            groups.append(cur)
            cur = []
    if cur:
        groups.append(cur)
    return groups


def fill_grey(p, texts):
    """Thay các cụm chữ xám theo thứ tự; nếu texts là chuỗi: cụm đầu nhận chuỗi, các cụm sau bị xóa."""
    if isinstance(texts, str):
        texts = [texts]
        drop_rest = True
    else:
        drop_rest = False
    groups = grey_groups(p)
    if not groups:
        raise ValueError("Không có chữ xám trong đoạn: " + "".join(p.itertext())[:80])
    for i, g in enumerate(groups):
        if i < len(texts):
            if texts[i] is None:
                continue
            base = clean_rpr(g[0].find(qn("w:rPr")))
            for r in make_runs(texts[i], base):
                g[0].addprevious(r)
        elif not drop_rest:
            continue
        for r in g:
            p.remove(r)


def multi(p, texts, op=None):
    """Đoạn p nhận texts[0]; mỗi phần tử sau tạo một đoạn mới giống p ngay sau đó."""
    if isinstance(texts, str):
        texts = [texts]
    pristine = copy.deepcopy(p)
    has_grey = bool(grey_groups(p))
    do = op or (fill_grey if has_grey else (lambda e, t: set_para(e, t)))
    do(p, texts[0])
    last = p
    for t in texts[1:]:
        np_ = strip_ids(copy.deepcopy(pristine))
        do(np_, t)
        last.addnext(np_)
        last = np_
    return last


def left_tight(p):
    """Căn trái, bỏ giãn dòng (dùng cho khối chữ đơn cách như cây thư mục)."""
    ppr = p.find(qn("w:pPr"))
    if ppr is None:
        ppr = OxmlElement("w:pPr")
        p.insert(0, ppr)
    for tag in ("w:spacing", "w:jc", "w:ind"):
        for e in ppr.findall(qn(tag)):
            ppr.remove(e)
    sp = OxmlElement("w:spacing")
    sp.set(qn("w:before"), "0"); sp.set(qn("w:after"), "0")
    sp.set(qn("w:line"), "240"); sp.set(qn("w:lineRule"), "auto")
    jc = OxmlElement("w:jc"); jc.set(qn("w:val"), "left")
    order = ["pStyle", "keepNext", "keepLines", "pageBreakBefore", "framePr", "widowControl", "numPr",
             "suppressLineNumbers", "pBdr", "shd", "tabs", "suppressAutoHyphens", "kinsoku", "wordWrap",
             "overflowPunct", "topLinePunct", "autoSpaceDE", "autoSpaceDN", "bidi", "adjustRightInd",
             "snapToGrid", "spacing", "ind", "contextualSpacing", "mirrorIndents", "suppressOverlap", "jc"]
    for el in (sp, jc):
        name = el.tag.split("}")[1]
        idx = order.index(name)
        for i, child in enumerate(ppr):
            cn = child.tag.split("}")[1]
            if cn not in order or order.index(cn) > idx:
                ppr.insert(i, el)
                break
        else:
            ppr.append(el)


def set_cell(tc, text, mono=False):
    ps = tc.findall(qn("w:p"))
    first = ps[0]
    for extra in ps[1:]:
        tc.remove(extra)
    base = _first_rpr(first)
    pristine = copy.deepcopy(first)
    lines = str(text).split("\n")
    set_para(first, lines[0], base, mono)
    last = first
    for ln in lines[1:]:
        np_ = strip_ids(copy.deepcopy(pristine))
        set_para(np_, ln, base, mono)
        last.addnext(np_)
        last = np_
    if mono:
        for p in tc.findall(qn("w:p")):
            left_tight(p)


def fill_table(t, rows, start=1, proto=None, mono=False):
    tbl = t._tbl
    trs = tbl.findall(qn("w:tr"))
    model = copy.deepcopy(trs[proto if proto is not None else start])
    for tr in trs[start:]:
        tbl.remove(tr)
    for row in rows:
        tr = strip_ids(copy.deepcopy(model))
        for i, tc in enumerate(tr.findall(qn("w:tc"))):
            set_cell(tc, row[i] if i < len(row) else "", mono)
        tbl.append(tr)


def set_header(t, cells):
    tr = t._tbl.findall(qn("w:tr"))[0]
    for tc, txt in zip(tr.findall(qn("w:tc")), cells):
        if txt is not None:
            set_cell(tc, txt)


def set_cols(t, widths):
    """Đặt số cột và độ rộng (dxa). Thêm cột bằng cách nhân bản cột cuối."""
    tbl = t._tbl
    n = len(widths)
    for tr in tbl.findall(qn("w:tr")):
        tcs = tr.findall(qn("w:tc"))
        while len(tcs) < n:
            new = strip_ids(copy.deepcopy(tcs[-1]))
            tcs[-1].addnext(new)
            tcs.append(new)
        while len(tcs) > n:
            tr.remove(tcs.pop())
        for tc, w in zip(tcs, widths):
            tcpr = tc.find(qn("w:tcPr"))
            tcw = tcpr.find(qn("w:tcW"))
            if tcw is None:
                tcw = OxmlElement("w:tcW")
                tcpr.insert(0, tcw)
            tcw.set(qn("w:w"), str(w))
            tcw.set(qn("w:type"), "dxa")
    grid = tbl.find(qn("w:tblGrid"))
    for g in list(grid):
        grid.remove(g)
    for w in widths:
        g = OxmlElement("w:gridCol")
        g.set(qn("w:w"), str(w))
        grid.append(g)


def put_image(t, path, max_w=16.0, max_h=21.0):
    w, h = Image.open(path).size
    wcm = min(max_w, max_h * w / h)
    tbl = t._tbl
    for tr in tbl.findall(qn("w:tr")):
        trpr = tr.find(qn("w:trPr"))
        if trpr is not None:
            for e in trpr.findall(qn("w:trHeight")):
                trpr.remove(e)
    borders = tbl.find(qn("w:tblPr")).find(qn("w:tblBorders"))
    if borders is not None:
        for b in borders:
            b.set(qn("w:val"), "nil")
    cell = t.cell(0, 0)
    ps = cell._tc.findall(qn("w:p"))
    for extra in ps[1:]:
        cell._tc.remove(extra)
    p = cell.paragraphs[0]
    for r in p._p.findall(qn("w:r")):
        p._p.remove(r)
    p.add_run().add_picture(path, width=Cm(wcm))


def set_seq(p, number):
    """Đặt số hiển thị sẵn của trường SEQ trong chú thích (Word cập nhật lại khi mở)."""
    after_seq = False
    for el in p.iter():
        if el.tag == qn("w:instrText") and "SEQ" in (el.text or ""):
            after_seq = True
        elif after_seq and el.tag == qn("w:t"):
            el.text = str(number)
            return


def clone_after(after_el, *els):
    """Chép các phần tử (đã chép sẵn) vào sau after_el, trả về phần tử cuối."""
    last = after_el
    for e in els:
        e = strip_ids(copy.deepcopy(e))
        last.addnext(e)
        last = e
    return last


def table_of(el, like):
    return Table(el, like._parent)


def remove(el):
    el.getparent().remove(el)


def renumber_seq(body, heading_ids):
    """Tính lại số hiển thị của mọi trường SEQ theo thứ tự tài liệu (như Word khi cập nhật trường).
    heading_ids: các styleId làm mốc đặt lại cho khóa \\s 1."""
    last, since = {}, {}
    for p in body.iter(qn("w:p")):
        ppr = p.find(qn("w:pPr"))
        ps = ppr.find(qn("w:pStyle")) if ppr is not None else None
        if ps is not None and ps.get(qn("w:val")) in heading_ids:
            for k in since:
                since[k] = True
            since["*"] = True
        els = list(p.iter())
        for i, el in enumerate(els):
            if el.tag != qn("w:instrText") or not (el.text or "").strip().startswith("SEQ"):
                continue
            parts = el.text.split()
            ident = parts[1]
            if "\\r" in parts:
                val = int(parts[parts.index("\\r") + 1])
            elif "\\s" in parts and since.get(ident, since.get("*", True)):
                val = 1
            else:
                val = last.get(ident, 0) + 1
            last[ident] = val
            since[ident] = False
            sep = False
            for e in els[i + 1:]:
                if e.tag == qn("w:fldChar") and e.get(qn("w:fldCharType")) == "separate":
                    sep = True
                elif sep and e.tag == qn("w:t"):
                    e.text = str(val)
                    break
