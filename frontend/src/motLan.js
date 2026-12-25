import { useCallback, useRef, useState } from 'react';

/** Bấm đúp thì chỉ chạy một lần: lần bấm sau bị bỏ qua cho tới khi máy chủ trả lời lần trước. */
export function useMotLan() {
  const ban = useRef(false);
  const [dangGui, setDangGui] = useState(false);
  const motLan = useCallback(async (viec) => {
    if (ban.current) return;
    ban.current = true;
    setDangGui(true);
    try {
      await viec();
    } finally {
      ban.current = false;
      setDangGui(false);
    }
  }, []);
  return [dangGui, motLan];
}
