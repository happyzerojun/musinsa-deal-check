package com.happyzerojun.dealcheck.judge;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** 2026-11-24 수동 판정 때 실제로 본 가격으로 기준을 고정한다. */
class DealJudgeTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 24);

    private static PricePoint p(String date, int normal, int sale) {
        return new PricePoint(LocalDate.parse(date), normal, sale);
    }

    @Test
    @DisplayName("과거 최저가보다 확실히 싸면 진짜 할인 (수아레 시어쉘 패딩)")
    void realDeal() {
        Judgement j = DealJudge.judge(TODAY, 165000, 65150,
                List.of(p("2025-12-11", 165000, 109900), p("2026-06-08", 165000, 109900)), 365);
        assertThat(j.verdict()).isEqualTo(Verdict.REAL_DEAL);
        assertThat(j.realDiscountPct()).isEqualTo(41);
        assertThat(j.listPriceInflated()).isFalse();
    }

    @Test
    @DisplayName("예전에 더 싸게 판 적이 있으면 가짜 할인 의심 (워크온바디오프 데님)")
    void pastWasCheaper() {
        Judgement j = DealJudge.judge(TODAY, 57000, 31350,
                List.of(p("2025-12-08", 66000, 36300), p("2026-02-15", 66000, 25920)), 365);
        assertThat(j.verdict()).isEqualTo(Verdict.PAST_WAS_CHEAPER);
        assertThat(j.pastLowest()).isEqualTo(25920);
        assertThat(j.pastLowestOn()).isEqualTo(LocalDate.of(2026, 2, 15));
    }

    @Test
    @DisplayName("정가를 올려 할인율을 키운 경우를 잡는다 (무신사 스탠다드 슬랙스)")
    void inflatedListPrice() {
        Judgement j = DealJudge.judge(TODAY, 59900, 39990, List.of(p("2026-04-15", 49900, 49900)), 365);
        assertThat(j.verdict()).isEqualTo(Verdict.REAL_DEAL);
        assertThat(j.displayedDiscountPct()).isEqualTo(33);
        assertThat(j.realDiscountPct()).isEqualTo(20);
        assertThat(j.listPriceInflated()).isTrue();
        assertThat(j.pastNormalPrice()).isEqualTo(49900);
    }

    @Test
    @DisplayName("과거 최저가와 3% 안쪽이면 평소 수준 (수아레 라운드 니트)")
    void usual() {
        Judgement j = DealJudge.judge(TODAY, 49000, 25650,
                List.of(p("2025-10-11", 45000, 25400), p("2025-12-08", 45000, 26670), p("2026-02-01", 45000, 29900)), 450);
        assertThat(j.verdict()).isEqualTo(Verdict.USUAL);
        assertThat(j.listPriceInflated()).isTrue();
    }

    @Test
    @DisplayName("판매가가 정가 그대로면 할인 없음 (어그 타즈먼)")
    void noDiscount() {
        Judgement j = DealJudge.judge(TODAY, 198000, 198000, List.of(p("2025-10-27", 198000, 198000)), 365);
        assertThat(j.verdict()).isEqualTo(Verdict.NO_DISCOUNT);
    }

    @Test
    @DisplayName("과거 기록이 없으면 판정 불가, 오늘 기록과 기간 밖 기록은 과거로 치지 않는다")
    void notEnoughData() {
        Judgement j = DealJudge.judge(TODAY, 124900, 79900,
                List.of(p("2026-11-24", 124900, 79900), p("2024-01-01", 124900, 60000)), 365);
        assertThat(j.verdict()).isEqualTo(Verdict.NOT_ENOUGH_DATA);
        assertThat(j.historyCount()).isZero();
    }
}
