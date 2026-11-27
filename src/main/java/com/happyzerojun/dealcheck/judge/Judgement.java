package com.happyzerojun.dealcheck.judge;

import java.time.LocalDate;

/**
 * @param verdict              판정
 * @param current              비교 기준 가격(오늘 판매가, 또는 내가 산 가격)
 * @param displayedDiscountPct 화면에 보이는 할인율 = (정가 - 판매가) / 정가
 * @param pastLowest           과거 기록 중 최저 판매가 (없으면 null)
 * @param pastLowestOn         그 날짜
 * @param pastTypical          과거 판매가의 중앙값 (없으면 null)
 * @param realDiscountPct      과거 중앙값 대비 실제 할인율 (없으면 null)
 * @param listPriceInflated    정가가 과거보다 올라 할인율이 부풀려졌는지
 * @param pastNormalPrice      과거 정가 중 가장 낮은 값 (부풀림 비교용)
 * @param historyCount         비교에 쓴 과거 기록 수
 */
public record Judgement(
        Verdict verdict,
        int current,
        int displayedDiscountPct,
        Integer pastLowest,
        LocalDate pastLowestOn,
        Integer pastTypical,
        Integer realDiscountPct,
        boolean listPriceInflated,
        Integer pastNormalPrice,
        int historyCount) {
}
