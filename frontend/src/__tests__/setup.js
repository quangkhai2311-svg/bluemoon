import '@testing-library/jest-dom/vitest';
import { cleanup } from '@testing-library/react';
import { afterEach, beforeEach, expect } from 'vitest';

// Hai khung cạnh nhau trùng key thì React để sót khung cũ trên màn hình, mà chỉ ghi ra console. Ở đây coi là hỏng test.
let trungKey = [];
const ghiLoi = console.error;
console.error = (...a) => {
  if (String(a[0]).includes('two children with the same key')) trungKey.push(a.join(' ').slice(0, 300));
  ghiLoi(...a);
};
beforeEach(() => { trungKey = []; });

afterEach(() => {
  cleanup();
  expect(trungKey).toEqual([]);
});
