package com.estimateai.common.money;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Money {
    public static final int SCALE = 4;
    public static final RoundingMode ROUND = RoundingMode.HALF_UP;

    private Money() {}

    public static BigDecimal of(BigDecimal value) {
        return value == null ? null : value.setScale(SCALE, ROUND);
    }

    public static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(SCALE, ROUND);
    }

    public static BigDecimal add(BigDecimal a, BigDecimal b) {
        return (a == null ? zero() : a).add(b == null ? zero() : b).setScale(SCALE, ROUND);
    }
}
