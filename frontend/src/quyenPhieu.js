// Backend xét ngày lập, người thu, quyền ghi và trạng thái kỳ theo cùng quy tắc với lúc lưu.
export function thuocTinhNutSuaHuy(phieu) {
  return {
    disabled: !phieu.coTheSuaHuy,
    title: phieu.lyDoKhongSuaHuy || undefined,
  };
}
