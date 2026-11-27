package com.happyzerojun.dealcheck.judge;

import java.time.LocalDate;

/** 판정 로직이 쓰는 최소 정보. JPA 엔티티와 분리해 순수 함수로 테스트한다. */
public record PricePoint(LocalDate date, int normalPrice, int salePrice) {
}
