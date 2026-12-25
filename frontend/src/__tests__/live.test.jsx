import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { connectLive, setToken } from '../api';

let nguon, an, ngat, nhan, trangThai, soVe, fetchMock;
const xong = () => vi.advanceTimersByTimeAsync(0);
beforeEach(async () => {
  vi.useFakeTimers();
  setToken('secret-jwt');
  nguon = []; nhan = []; trangThai = []; an = false; soVe = 0;
  fetchMock = vi.fn(async (url, opts) => {
    if (opts?.signal?.aborted) throw new DOMException('aborted', 'AbortError');
    return { ok: true, status: 200, json: async () => ({ ticket: `ve-${++soVe}` }) };
  });
  vi.stubGlobal('fetch', fetchMock);
  vi.stubGlobal('EventSource', class {
    constructor(url) { this.url = url; this.nghe = {}; this.readyState = 0; nguon.push(this); }
    addEventListener(ten, f) { this.nghe[ten] = f; }
    noi() { this.readyState = 1; this.nghe['ket-noi']({}); }
    rot(han) { this.readyState = han ? 2 : 0; this.onerror(); }
    close() { this.readyState = 2; }
  });
  vi.spyOn(document, 'hidden', 'get').mockImplementation(() => an);
  ngat = connectLive(({ nhom }) => nhan.push(nhom), s => trangThai.push(s));
  await xong();
});
afterEach(() => { ngat(); setToken(null); vi.useRealTimers(); vi.unstubAllGlobals(); vi.restoreAllMocks(); });
const doiTab = async (khuat) => { an = khuat; document.dispatchEvent(new Event('visibilitychange')); await xong(); };
const dangMo = () => nguon.filter(n => n.readyState !== 2);

describe('Kênh cập nhật trực tiếp', () => {
  it('lấy vé ngắn hạn qua POST /api/live/ticket và không đưa JWT vào URL EventSource', () => {
    expect(fetchMock).toHaveBeenCalledWith('/api/live/ticket', expect.objectContaining({
      method: 'POST',
      headers: { Authorization: 'Bearer secret-jwt' },
    }));
    expect(nguon[0].url).toBe('/api/live?ticket=ve-1');
    expect(nguon[0].url).not.toContain('secret-jwt');
  });

  it('nối lần đầu không tải lại thừa; nối lại sau khi rớt thì tải lại vì có thể đã lỡ thay đổi', async () => {
    nguon[0].noi();
    expect(nhan).toEqual([]);
    nguon[0].rot(false);
    await vi.advanceTimersByTimeAsync(5_000);
    nguon.at(-1).noi();
    expect(nhan.at(-1)).toBe('ALL');
    expect(trangThai).toEqual([true, false, true]);
  });

  it('vé chỉ dùng một lần: rớt kiểu nào cũng không để trình duyệt nối lại bằng vé cũ', async () => {
    for (const han of [false, true, false]) {
      nguon.at(-1).noi();
      nguon.at(-1).rot(han);
      expect(dangMo()).toHaveLength(0);
      await vi.advanceTimersByTimeAsync(5_000);
    }
    expect(new Set(nguon.map(n => n.url)).size).toBe(nguon.length);
    expect(nguon).toHaveLength(4);
  });

  it('proxy trả 502 thì trình duyệt bỏ hẳn, phải tự nối lại bằng vé mới và kiểm tra phiên', async () => {
    nguon[0].noi();
    nguon[0].rot(true);
    await vi.advanceTimersByTimeAsync(60_000);
    expect(nguon.length).toBeGreaterThan(1);
    expect(nguon.at(-1).url).not.toBe(nguon[0].url);
    expect(nhan).toContain('TAI_KHOAN');
    expect(dangMo()).toHaveLength(1);
    dangMo()[0].noi();
    expect(nhan.at(-1)).toBe('ALL');
  });

  it('tab khuất thì nhả kết nối (trình duyệt chỉ cho 6 cái một máy chủ), hiện lại thì nối và tải lại', async () => {
    nguon[0].noi();
    await doiTab(true);
    expect(dangMo()).toHaveLength(0);
    await vi.advanceTimersByTimeAsync(60_000);
    expect(dangMo()).toHaveLength(0);
    await doiTab(false);
    expect(dangMo()).toHaveLength(1);
    dangMo()[0].noi();
    expect(nhan).toEqual(['ALL']);
  });

  it('chuỗi rớt, khuất, hiện, đóng ngẫu nhiên: không bao giờ giữ quá một kết nối, khuất hoặc đóng thì không giữ', async () => {
    for (let lan = 0; lan < 300; lan++) {
      const viec = Math.floor(Math.random() * 5), n = dangMo()[0];
      if (viec === 0) await doiTab(!an);
      else if (viec === 1) n?.noi();
      else if (viec === 2) n?.rot(true);
      else if (viec === 3) n?.rot(false);
      else await vi.advanceTimersByTimeAsync(Math.random() * 9000);
      expect(dangMo().length).toBeLessThanOrEqual(an ? 0 : 1);
    }
    if (an) await doiTab(false);
    await vi.advanceTimersByTimeAsync(60_000);
    expect(dangMo()).toHaveLength(1);
    ngat();
    await vi.advanceTimersByTimeAsync(60_000);
    await doiTab(true); await doiTab(false);
    expect(dangMo()).toHaveLength(0);
  });
});
