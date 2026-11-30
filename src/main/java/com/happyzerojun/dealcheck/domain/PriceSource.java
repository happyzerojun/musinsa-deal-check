package com.happyzerojun.dealcheck.domain;

/** 가격을 어디서 얻었는지. 판정 화면에서 근거로 보여 준다. */
public enum PriceSource {
    /** 내가 앱에서 본 가격을 직접 적은 값 (기본 출처) */
    MANUAL,
    /** 무신사 상품 페이지를 직접 읽은 값 (매일 1회) */
    MUSINSA,
    /** 인터넷 아카이브(Wayback Machine)에 남은 과거 상품 페이지 */
    WAYBACK
}
