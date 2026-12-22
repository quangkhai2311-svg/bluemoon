-- V8: Lớp chặn cuối ở CSDL: số đã thu không âm và không vượt số phải thu. Khoản chưa lập được (so_phai_thu NULL) thì chưa thu đồng nào.
ALTER TABLE khoan_phai_thu ADD CONSTRAINT ck_phai_thu_so_da_thu
    CHECK (so_da_thu >= 0 AND so_da_thu <= COALESCE(so_phai_thu, 0));
