package vn.edu.hust.bluemoon.cudan.dto;

import vn.edu.hust.bluemoon.chung.CoId;
import java.math.BigDecimal;

/** Phần của một hộ mà việc lập kỳ cần. Không phải entity nên lập kỳ cho cả tòa nhà cũng chỉ giữ ba giá trị mỗi hộ. */
public record HoLapKy(Long id, String maCanHo, BigDecimal dienTich) implements CoId {}
