import React, { useCallback, useEffect, useState } from 'react';
import { NavLink, Navigate, Route, Routes, useNavigate } from 'react-router-dom';
import { apiFetch, connectLive, getToken, setToken } from './api.js';
import LoginPage from './pages/LoginPage.jsx';
import DashboardPage from './pages/DashboardPage.jsx';
import CanHoPage from './pages/CanHoPage.jsx';
import HoListPage from './pages/HoListPage.jsx';
import HoDetailPage from './pages/HoDetailPage.jsx';
import TraCuuPage from './pages/TraCuuPage.jsx';
import KhoanThuPage from './pages/KhoanThuPage.jsx';
import NopTienPage from './pages/NopTienPage.jsx';
import CongNoPage from './pages/CongNoPage.jsx';
import ThongKePage from './pages/ThongKePage.jsx';
import TaiKhoanPage from './pages/TaiKhoanPage.jsx';
import NhatKyPage from './pages/NhatKyPage.jsx';
import CaNhanPage from './pages/CaNhanPage.jsx';

export default function App() {
  const [user, setUser] = useState(null);
  const [tongQuan, setTongQuan] = useState(null);
  const [loading, setLoading] = useState(!!getToken());
  const [liveOn, setLiveOn] = useState(false);
  const [ticks, setTicks] = useState({});
  const navigate = useNavigate();

  const loadMe = useCallback(async () => {
    if (!getToken()) {
      setUser(null);
      setLoading(false);
      return;
    }
    try {
      const data = await apiFetch('/api/auth/me');
      setUser(data.nguoiDung);
      setTongQuan(data.tongQuan);
    } catch {
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadMe();
    const onUnauth = () => {
      setUser(null);
      navigate('/dang-nhap', { replace: true });
    };
    window.addEventListener('bluemoon:unauthorized', onUnauth);
    return () => window.removeEventListener('bluemoon:unauthorized', onUnauth);
  }, [loadMe, navigate]);

  const session = user ? getToken() : null;
  useEffect(() => {
    if (!session) return;
    const pending = new Set();
    let timer;
    const disconnect = connectLive(({ nhom }) => {
      pending.add(nhom || 'ALL');
      if (timer) return;
      timer = setTimeout(() => {
        const groups = [...pending];
        pending.clear();
        timer = null;
        setTicks(old => {
          const next = { ...old };
          for (const key of groups) next[key] = (old[key] || 0) + 1;
          return next;
        });
        if (groups.some(g => ['ALL', 'TAI_KHOAN', 'VAI_TRO', 'HO', 'CAN_HO', 'NHAN_KHAU'].includes(g))) loadMe();
      }, 180);
    }, setLiveOn);
    return () => { clearTimeout(timer); disconnect(); };
  }, [session, loadMe]);

  const tick = (...keys) => ['ALL', ...keys].reduce((n, key) => n + (ticks[key] || 0), 0);

  const logout = () => {
    setToken(null);
    setUser(null);
    navigate('/dang-nhap', { replace: true });
  };

  if (loading) {
    return <div className="container">Đang tải...</div>;
  }

  if (!user) {
    return (
      <Routes>
        <Route path="/dang-nhap" element={<LoginPage onSuccess={loadMe} />} />
        <Route path="*" element={<Navigate to="/dang-nhap" replace />} />
      </Routes>
    );
  }

  const coQuyen = (yeuCau) => {
    const [bang, hanhDong] = yeuCau.split(':');
    return [...hanhDong].every(
      (c) => user.quyen.includes(`perm:*:${c}`) || user.quyen.includes(`perm:${bang}:${c}`)
    );
  };

  return (
    <>
      <header className="topbar">
        <div style={{ display: 'flex', alignItems: 'center', gap: 14, flexWrap: 'wrap' }}>
          <NavLink to="/" className="brand">BlueMoon</NavLink>
          <nav>
            <NavLink to="/" end>Tổng quan</NavLink>
            {coQuyen('can_ho:r') && <NavLink to="/can-ho">Căn hộ</NavLink>}
            {coQuyen('ho:r') && <NavLink to="/ho">Hộ &amp; NK</NavLink>}
            {coQuyen('nhan_khau:r') && <NavLink to="/tra-cuu">Tra cứu</NavLink>}
            {coQuyen('khoan_thu:r') && <NavLink to="/khoan-thu">Khoản thu</NavLink>}
            {coQuyen('lan_nop:r') && <NavLink to="/nop-tien">Nộp tiền</NavLink>}
            {coQuyen('khoan_phai_thu:r') && <NavLink to="/cong-no">Công nợ</NavLink>}
            {coQuyen('lan_nop:r') && coQuyen('dong_gop:r') && <NavLink to="/thong-ke">Thống kê</NavLink>}
            {coQuyen('tai_khoan:r') && <NavLink to="/tai-khoan">Tài khoản</NavLink>}
            {coQuyen('nhat_ky_kiem_toan:r') && <NavLink to="/nhat-ky">Nhật ký</NavLink>}
          </nav>
        </div>
        <div className="user-area">
          <span className="live-pill" title="Cập nhật trực tiếp qua SSE">
            <span className={`live-dot ${liveOn ? 'on' : ''}`} />
            {liveOn ? 'Live' : 'Offline'}
          </span>
          <NavLink to="/ca-nhan" style={{ color: 'inherit', textDecoration: 'none' }}>
            {user.hoTen} ({user.tenVaiTro})
          </NavLink>
          <button className="secondary sm" onClick={logout}>Đăng xuất</button>
        </div>
      </header>

      <main className="container">
        <Routes>
          <Route path="/" element={<DashboardPage user={user} tongQuan={tongQuan} />} />
          <Route path="/ca-nhan" element={<CaNhanPage onProfileUpdated={loadMe} />} />
          {coQuyen('can_ho:r') && (
            <Route path="/can-ho" element={<CanHoPage coQuyenSua={coQuyen('can_ho:w')} liveTick={tick('CAN_HO')} />} />
          )}
          {coQuyen('ho:r') && (
            <>
              <Route path="/ho" element={<HoListPage coQuyenSua={coQuyen('ho:w')} coQuyenXuat={coQuyen('nhan_khau:e')} liveTick={tick('CAN_HO', 'HO')} />} />
              <Route
                path="/ho/:id"
                element={(
                  <HoDetailPage
                    coQuyenSua={coQuyen('ho:w') && coQuyen('nhan_khau:w')}
                    coQuyenTamTruDoc={coQuyen('tam_tru_tam_vang:r')}
                    coQuyenTamTruGhi={coQuyen('tam_tru_tam_vang:w')}
                    liveTick={tick('HO', 'CAN_HO', 'NHAN_KHAU', 'TAM_TRU_TAM_VANG')}
                  />
                )}
              />
            </>
          )}
          {coQuyen('nhan_khau:r') && (
            <Route path="/tra-cuu" element={<TraCuuPage coQuyenXuat={coQuyen('nhan_khau:e')} liveTick={tick('HO', 'CAN_HO', 'NHAN_KHAU', 'TAM_TRU_TAM_VANG')} />} />
          )}
          {coQuyen('khoan_thu:r') && (
            <Route path="/khoan-thu" element={<KhoanThuPage coQuyenSua={coQuyen('khoan_thu:w')} coQuyenPhaiThu={coQuyen('ky_thu:w') && coQuyen('khoan_phai_thu:w')} coQuyenDongGop={coQuyen('dong_gop:w')} liveTick={tick('KHOAN_THU', 'DOT_DONG_GOP', 'DONG_GOP', 'KY_THU', 'LAN_NOP', 'HO')} />} />
          )}
          {coQuyen('lan_nop:r') && (
            <Route path="/nop-tien" element={<NopTienPage hoTick={tick('HO', 'CAN_HO')} dotTick={tick('DOT_DONG_GOP')} coQuyenIn={coQuyen('lan_nop:w')} coQuyenGhi={coQuyen('lan_nop:w') && coQuyen('khoan_phai_thu:w')} coQuyenDongGop={coQuyen('dong_gop:w')} liveTick={tick('LAN_NOP', 'DONG_GOP', 'KY_THU')} />} />
          )}
          {coQuyen('khoan_phai_thu:r') && (
            <Route path="/cong-no" element={<CongNoPage khoanThuTick={tick('KHOAN_THU')} liveTick={tick('KY_THU', 'LAN_NOP', 'HO', 'KHOAN_THU')} />} />
          )}
          {coQuyen('lan_nop:r') && coQuyen('dong_gop:r') && (
            <Route path="/thong-ke" element={<ThongKePage coQuyenTinhHinh={coQuyen('khoan_phai_thu:r') && coQuyen('ky_thu:r')} liveTick={tick('LAN_NOP', 'DONG_GOP', 'KY_THU')} />} />
          )}
          {coQuyen('tai_khoan:r') && (
            <Route
              path="/tai-khoan"
              element={<TaiKhoanPage currentUser={user.tenDangNhap} coQuyenVaiTro={coQuyen('vai_tro:r')} liveTick={tick('TAI_KHOAN', 'VAI_TRO')} />}
            />
          )}
          {coQuyen('nhat_ky_kiem_toan:r') && (
            <Route
              path="/nhat-ky"
              element={<NhatKyPage liveTick={tick('TAI_KHOAN', 'VAI_TRO', 'HO', 'LAN_NOP', 'DONG_GOP')} />}
            />
          )}
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </>
  );
}
