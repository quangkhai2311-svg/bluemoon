import { Blob } from 'node:buffer';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import { apiDownload } from '../api.js';

const click = vi.fn();

beforeEach(() => {
  click.mockClear();
  vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(click);
  vi.stubGlobal('URL', { createObjectURL: () => 'blob:test', revokeObjectURL: vi.fn() });
});

afterEach(() => {
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
});

function traTep(bytes) {
  vi.stubGlobal('fetch', async () => ({
    ok: true,
    headers: { get: () => 'attachment; filename="cong-no.xlsx"' },
    blob: async () => new Blob([bytes]),
  }));
}

it('từ chối lưu tệp Excel bị cắt giữa chừng dù HTTP trả 200', async () => {
  traTep(new Uint8Array(65536));
  await expect(apiDownload('/api/cong-no/xuat')).rejects.toThrow('chưa tải đủ dữ liệu');
  expect(click).not.toHaveBeenCalled();
});

it('cho tải tệp có bản ghi kết thúc ZIP do máy chủ gửi', async () => {
  const bytes = new Uint8Array(120);
  bytes.set([0x50, 0x4b, 5, 6], bytes.length - 22);
  traTep(bytes);
  await apiDownload('/api/cong-no/xuat');
  expect(click).toHaveBeenCalledTimes(1);
});
