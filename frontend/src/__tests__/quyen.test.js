import { readFileSync, readdirSync } from 'node:fs';
import { join } from 'node:path';
import { describe, expect, it } from 'vitest';
import { NHOM_QUYEN, coTrongChuoi, datQuyen, doiThanhChu } from '../quyen.js';

const MUC = NHOM_QUYEN.flatMap(n => n.muc);
const GOC_JAVA = join(process.cwd(), '..', 'src', 'main', 'java');
const tepJava = readdirSync(GOC_JAVA, { recursive: true }).filter(f => f.endsWith('.java')).map(f => readFileSync(join(GOC_JAVA, f), 'utf8'));
const ngauNhien = (hat) => () => { hat = (hat * 1103515245 + 12345) % 2147483648; return hat / 2147483648; };

describe('Bảng quyền khớp máy chủ', () => {
  // Đọc thẳng mã Java: thêm bảng hay việc riêng mới ở máy chủ mà quên bảng quyền thì đỏ.
  const bangCua = {};
  for (const t of tepJava) {
    const lop = t.match(/class (\w+)/)?.[1];
    const bang = t.match(/@Table\(\s*name\s*=\s*"(\w+)"/)?.[1];
    if (lop && bang) bangCua[lop] = bang;
  }
  const can = { doc: new Set(), ghi: new Set(), xuat: new Set() };
  for (const t of tepJava) {
    for (const [, than] of t.matchAll(/^\s*@YeuCauQuyen\(([^)]*)\)/gm)) {
      for (const [, khoa, gt] of than.matchAll(/(doc|ghi|xuat|ghiXuat)\s*=\s*(\{[^}]*\}|\w+\.class)/g)) {
        const bang = [...gt.matchAll(/(\w+)\.class/g)].map(m => bangCua[m[1]]);
        for (const loai of khoa === 'ghiXuat' ? ['ghi', 'xuat'] : [khoa]) bang.forEach(b => can[loai].add(b));
      }
    }
  }

  it('mọi quyền máy chủ đòi đều có ô để tick, và không có ô "quyền riêng" thừa', () => {
    expect(can.doc.size).toBeGreaterThan(8);
    expect(MUC.map(m => m.bang)).toEqual(expect.arrayContaining([...can.doc, ...can.ghi, ...can.xuat]));
    expect(MUC.filter(m => m.rieng).map(m => m.bang).sort()).toEqual([...can.xuat].sort());
    expect(MUC.filter(m => m.chiXem && can.ghi.has(m.bang))).toEqual([]);
  });
});

describe('Bật tắt quyền', () => {
  it('bấm ngẫu nhiên: chỉ quyền của đúng bảng đó đổi, giống mô hình tập hợp', () => {
    for (let hat = 1; hat <= 200; hat++) {
      const r = ngauNhien(hat);
      let chuoi = 'bang_la:we,ho:*';
      const mau = new Map([['bang_la', new Set('we')], ['ho', new Set('rwe')]]);
      for (let b = 0; b < 25; b++) {
        const { bang } = MUC[Math.floor(r() * MUC.length)];
        const k = 'rwe'[Math.floor(r() * 3)];
        const bat = r() < 0.5;
        chuoi = datQuyen(chuoi, bang, k, bat);
        const m = mau.get(bang) || new Set();
        if (bat) { m.add('r'); m.add(k); } else if (k === 'r') m.clear(); else m.delete(k);
        mau.set(bang, m);
        for (const [ten, q] of mau) for (const c of 'rwe') expect(coTrongChuoi(chuoi, ten, c), `hạt ${hat} bước ${b} ${ten}:${c}`).toBe(q.has(c));
        // Dạng máy chủ nhận: không bảng rỗng, không trùng bảng.
        const phan = chuoi ? chuoi.split(',') : [];
        expect(phan.every(p => /^[a-z_]+:r?w?e?$/.test(p) && !p.endsWith(':'))).toBe(true);
        expect(new Set(phan.map(p => p.split(':')[0])).size).toBe(phan.length);
      }
    }
  });

  it('quyền trên mọi bảng và đầu vào rỗng', () => {
    expect(coTrongChuoi('*:r', 'ho', 'r')).toBe(true);
    expect(coTrongChuoi('*:r', 'ho', 'w')).toBe(false);
    for (const x of [null, undefined, '', ' , ', 'ho', 'ho:']) expect(coTrongChuoi(x, 'ho', 'r')).toBe(false);
    expect(datQuyen('', 'ho', 'w', true)).toBe('ho:rw');
    expect(datQuyen('ho:rw', 'ho', 'r', false)).toBe('');
  });

  it('nhật ký đọc được bằng lời', () => {
    expect(doiThanhChu('ho:rw,lan_nop:re')).toBe('Hộ gia đình: xem, sửa; Phiếu thu: xem, xuất Excel');
    for (const m of MUC) expect(doiThanhChu(`${m.bang}:rwe`)).not.toMatch(/_|:r/);
  });
});
