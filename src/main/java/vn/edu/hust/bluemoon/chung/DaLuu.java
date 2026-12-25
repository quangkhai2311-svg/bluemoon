package vn.edu.hust.bluemoon.chung;

import java.util.Set;

/** Một giao dịch đã commit xong và có ghi vào những bảng này. */
public record DaLuu(Set<String> cacBang) {}
