import React, { useCallback, useEffect, useState } from 'react';
import { NavLink, Navigate, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import { apiFetch, connectLive, getToken, setToken } from './api.js';
import { useLanCuoi } from './PhanTrang.jsx';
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
import VaiTroPage from './pages/VaiTroPage.jsx';
import NhatKyPage from './pages/NhatKyPage.jsx';
import CaNhanPage from './pages/CaNhanPage.jsx';

/** Menu theo nhóm việc. Nhóm không có mục nào được phép xem thì không hiện. */
const MENU = [
  { nhom: null, muc: [['/', 'Tổng quan']] },
  { nhom: 'Cư dân', muc: [
    ['/can-ho', 'Căn hộ', 'can_ho:r'],
    ['/ho', 'Hộ gia đình', 'ho:r'],
    ['/tra-cuu', 'Tra cứu cư dân', 'nhan_khau:r', 'tam_tru_tam_vang:r'],
  ] },
  { nhom: 'Thu phí', muc: [
    ['/khoan-thu', 'Khoản thu', 'khoan_thu:r'],
    ['/nop-tien', 'Nộp tiền', 'lan_nop:r'],
    ['/cong-no', 'Công nợ', 'khoan_phai_thu:r', 'ky_thu:r', 'khoan_thu:r'],
    ['/thong-ke', 'Thống kê', 'lan_nop:r', 'dong_gop:r'],
  ] },
  { nhom: 'Quản trị', muc: [
    ['/tai-khoan', 'Tài khoản', 'tai_khoan:r'],
    ['/vai-tro', 'Vai trò', 'vai_tro:r'],
    ['/nhat-ky', 'Nhật ký', 'nhat_ky_kiem_toan:r'],
  ] },
];

export default function App() {
  const [moMenu, setMoMenu] = useState(false);
  const { pathname } = useLocation();
  useEffect(() => setMoMenu(false), [pathname]);
  const [user, setUser] = useState(null);
  const [tongQuan, setTongQuan] = useState(null);
  const [loading, setLoading] = useState(!!getToken());
  const [liveOn, setLiveOn] = useState(false);
  const [loiTai, setLoiTai] = useState('');
  const [ticks, setTicks] = useState({});
  const [tokenVersion, setTokenVersion] = useState(0);
  const navigate = useNavigate();
  const hoiTaiKhoan = useLanCuoi();

  /** Lối ra duy nhất khi không còn phiên. Bỏ cả lỗi mạng cũ, nếu không sẽ kẹt ở màn hình "Thử lại". */
  const hetPhien = useCallback(() => {
    hoiTaiKhoan();
    setUser(null);
    setLoiTai('');
    setLoading(false);
  }, [hoiTaiKhoan]);

  const loadMe = useCallback(async () => {
    if (!getToken()) {
      hetPhien();
      return;
    }
    const conMoi = hoiTaiKhoan();
    try {
      const data = await apiFetch('/api/auth/me');
      if (!conMoi()) return;
      setUser(data.nguoiDung);
      setTongQuan(data.tongQuan);
      setLoiTai('');
    } catch (e) {
      // Hết phiên (401) thì apiFetch đã xóa token. Rớt mạng thì phiên vẫn còn: đẩy ra trang đăng nhập là mất biểu mẫu đang nhập.
      if (!getToken()) hetPhien();
      else if (conMoi()) setLoiTai(e.message);
    }
    if (conMoi()) setLoading(false);
  }, [hetPhien, hoiTaiKhoan]);

  useEffect(() => {
    loadMe();
    const onUnauth = () => {
      hetPhien();
      navigate('/dang-nhap', { replace: true });
    };
    const onTokenChanged = () => setTokenVersion((v) => v + 1);
    window.addEventListener('bluemoon:unauthorized', onUnauth);
    window.addEventListener('bluemoon:token-changed', onTokenChanged);
    return () => {
      window.removeEventListener('bluemoon:unauthorized', onUnauth);
      window.removeEventListener('bluemoon:token-changed', onTokenChanged);
    };
  }, [loadMe, hetPhien, navigate]);

  const session = user ? `${getToken() || ''}:${tokenVersion}` : null;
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
    return () => { clearTimeout(timer); disconnect(); setLiveOn(false); };
  }, [session, loadMe]);

  // Máy chủ báo tên mọi bảng vừa bị ghi. Mỗi trang phải kể đủ các bảng mà nó hiển thị, thiếu thì trang không tự cập nhật.
  const tick = (...keys) => ['ALL', ...keys].reduce((n, key) => n + (ticks[key] || 0), 0);

  const logout = () => {
    setToken(null);
    hetPhien();
    navigate('/dang-nhap', { replace: true });
  };

  if (loading) {
    return <div className="container">Đang tải...</div>;
  }

  if (!user && loiTai) {
    return (
      <div className="container">
        <div className="alert error">{loiTai}</div>
        <button type="button" onClick={loadMe}>Thử lại</button>
      </div>
    );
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
    <div className="khung-app">
      <aside className={moMenu ? 'menu mo' : 'menu'}>
        <div className="dau-menu">
          <NavLink to="/" className="brand">BlueMoon</NavLink>
          <button type="button" className="nut-menu secondary sm" aria-expanded={moMenu} onClick={() => setMoMenu(!moMenu)}>Menu</button>
        </div>
        <nav aria-label="Menu chính">
          {MENU.map(({ nhom, muc }) => {
            const duocXem = muc.filter(([, , ...yeuCau]) => yeuCau.every(coQuyen));
            return duocXem.length > 0 && (
              <React.Fragment key={nhom || 'chung'}>
                {nhom && <h2>{nhom}</h2>}
                {duocXem.map(([den, ten]) => <NavLink key={den} to={den} end={den === '/'}>{ten}</NavLink>)}
              </React.Fragment>
            );
          })}
        </nav>
        <div className="nguoi-dung">
          {!liveOn && <span className="mat-noi" role="status">Mất kết nối, đang nối lại</span>}
          <NavLink to="/ca-nhan">{user.hoTen}</NavLink>
          {user.tenVaiTro !== user.hoTen && <span>{user.tenVaiTro}</span>}
          <button type="button" className="chu" onClick={logout}>Đăng xuất</button>
        </div>
      </aside>

      <main className="container">
        <Routes>
          <Route path="/" element={<DashboardPage coQuyen={coQuyen} tongQuan={tongQuan} liveTick={tick('TAM_TRU_TAM_VANG', 'NHAN_KHAU', 'HO', 'CAN_HO')} thuPhiTick={tick('KY_THU', 'KHOAN_PHAI_THU', 'LAN_NOP', 'HO', 'CAN_HO', 'KHOAN_THU')} />} />
          <Route path="/ca-nhan" element={<CaNhanPage onProfileUpdated={loadMe} />} />
          {coQuyen('can_ho:r') && (
            <Route path="/can-ho" element={<CanHoPage coQuyenSua={coQuyen('can_ho:w')} liveTick={tick('CAN_HO')} />} />
          )}
          {coQuyen('ho:r') && (
            <>
              <Route path="/ho" element={<HoListPage coQuyenSua={coQuyen('ho:w')} coQuyenXemCanHo={coQuyen('can_ho:r')} coQuyenXuat={coQuyen('nhan_khau:e')} coQuyenChiTiet={coQuyen('nhan_khau:r') && coQuyen('bien_dong:r')} liveTick={tick('CAN_HO', 'HO')} />} />
              {coQuyen('nhan_khau:r') && coQuyen('bien_dong:r') && <Route
                path="/ho/:id"
                element={(
                  <HoDetailPage
                    coQuyenSuaHo={coQuyen('ho:w')}
                    coQuyenSua={coQuyen('ho:w') && coQuyen('nhan_khau:w')}
                    coQuyenBienDong={coQuyen('ho:w') && coQuyen('nhan_khau:w') && coQuyen('bien_dong:w')}
                    coQuyenXemCanHo={coQuyen('can_ho:r')}
                    coQuyenXemCccd={coQuyen('nhan_khau:w') || coQuyen('nhan_khau:e')}
                    coQuyenTamTruDoc={coQuyen('tam_tru_tam_vang:r')}
                    coQuyenTamTruGhi={coQuyen('tam_tru_tam_vang:w') && coQuyen('nhan_khau:w')}
                    liveTick={tick('HO', 'CAN_HO', 'NHAN_KHAU', 'TAM_TRU_TAM_VANG')}
                  />
                )}
              />}
            </>
          )}
          {coQuyen('nhan_khau:r') && coQuyen('tam_tru_tam_vang:r') && (
            <Route path="/tra-cuu" element={<TraCuuPage coQuyenXuat={coQuyen('nhan_khau:e')} coQuyenXemCccd={coQuyen('nhan_khau:w') || coQuyen('nhan_khau:e')} liveTick={tick('HO', 'CAN_HO', 'NHAN_KHAU', 'TAM_TRU_TAM_VANG')} />} />
          )}
          {coQuyen('khoan_thu:r') && (
            <Route path="/khoan-thu" element={<KhoanThuPage coQuyenXuat={coQuyen('dong_gop:re')} coQuyenSua={coQuyen('khoan_thu:w')} coQuyenDoiGia={coQuyen('khoan_thu:w') && coQuyen('ky_thu:r')} coQuyenXemKy={coQuyen('ky_thu:r')} coQuyenXemPhaiThu={coQuyen('ky_thu:r') && coQuyen('khoan_phai_thu:r')} coQuyenXemDot={coQuyen('dot_dong_gop:r')} coQuyenXemDongGop={coQuyen('dot_dong_gop:r') && coQuyen('dong_gop:r')} coQuyenMoChot={coQuyen('ky_thu:w') && coQuyen('tai_khoan:w')} coQuyenPhaiThu={coQuyen('ky_thu:w') && coQuyen('khoan_phai_thu:w')} coQuyenLapKy={coQuyen('khoan_thu:r') && coQuyen('ho:r') && coQuyen('ky_thu:we') && coQuyen('khoan_phai_thu:w')} coQuyenLapLai={coQuyen('ho:r') && coQuyen('ky_thu:we') && coQuyen('khoan_phai_thu:w')} coQuyenChotKy={coQuyen('ky_thu:w') && coQuyen('khoan_phai_thu:w')} coQuyenHuyKy={coQuyen('ky_thu:w') && coQuyen('khoan_phai_thu:w') && coQuyen('lan_nop:r')} coQuyenMoDot={coQuyen('khoan_thu:r') && coQuyen('dot_dong_gop:w')} coQuyenDongGop={coQuyen('dong_gop:rw')} liveTick={tick('KHOAN_THU', 'DOT_DONG_GOP', 'DONG_GOP', 'KY_THU', 'KHOAN_PHAI_THU', 'LAN_NOP', 'HO', 'CAN_HO')} />} />
          )}
          {coQuyen('lan_nop:r') && (
            <Route path="/nop-tien" element={<NopTienPage nguoiDung={user.tenDangNhap} hoTick={tick('HO', 'CAN_HO')} dotTick={tick('DOT_DONG_GOP')} coQuyenIn={coQuyen('lan_nop:w')} coQuyenGhi={coQuyen('lan_nop:w') && coQuyen('khoan_phai_thu:w')} coQuyenXemHo={coQuyen('ho:r') && coQuyen('khoan_phai_thu:r')} coQuyenDongGop={coQuyen('dong_gop:rw') && coQuyen('dot_dong_gop:r') && coQuyen('ho:r')} liveTick={tick('LAN_NOP', 'DONG_GOP', 'KY_THU', 'KHOAN_PHAI_THU', 'KHOAN_THU')} />} />
          )}
          {coQuyen('khoan_phai_thu:r') && coQuyen('ky_thu:r') && coQuyen('khoan_thu:r') && (
            <Route path="/cong-no" element={<CongNoPage coQuyenXuat={coQuyen('khoan_phai_thu:e')} coQuyenThongBao={coQuyen('ho:r') && coQuyen('dot_dong_gop:r')} khoanThuTick={tick('KHOAN_THU')} liveTick={tick('KY_THU', 'KHOAN_PHAI_THU', 'LAN_NOP', 'HO', 'CAN_HO', 'KHOAN_THU')} />} />
          )}
          {coQuyen('lan_nop:r') && coQuyen('dong_gop:r') && (
            <Route path="/thong-ke" element={<ThongKePage coQuyenXuat={coQuyen('lan_nop:e') && coQuyen('dong_gop:e')} coQuyenTinhHinh={coQuyen('khoan_phai_thu:r') && coQuyen('ky_thu:r')} liveTick={tick('LAN_NOP', 'DONG_GOP', 'KY_THU', 'KHOAN_PHAI_THU', 'KHOAN_THU')} />} />
          )}
          {coQuyen('tai_khoan:r') && (
            <Route
              path="/tai-khoan"
              element={(
                <TaiKhoanPage
                  currentUser={user.tenDangNhap}
                  coQuyenVaiTro={coQuyen('vai_tro:r')}
                  coQuyenTao={coQuyen('tai_khoan:w') && coQuyen('vai_tro:r')}
                  coQuyenSua={coQuyen('tai_khoan:we')}
                  liveTick={tick('TAI_KHOAN', 'VAI_TRO')}
                />
              )}
            />
          )}
          {coQuyen('vai_tro:r') && (
            <Route path="/vai-tro" element={<VaiTroPage coQuyenSua={coQuyen('vai_tro:w')} liveTick={tick('VAI_TRO')} />} />
          )}
          {coQuyen('nhat_ky_kiem_toan:r') && (
            <Route
              path="/nhat-ky"
              element={<NhatKyPage liveTick={tick('NHAT_KY_KIEM_TOAN')} />}
            />
          )}
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </div>
  );
}
