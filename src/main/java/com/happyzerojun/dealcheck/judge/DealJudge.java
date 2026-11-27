package com.happyzerojun.dealcheck.judge;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * "이 세일가가 진짜 싼가"를 판정한다. 외부 의존이 없는 순수 로직이라 단위 테스트로 기준을 고정한다.
 *
 * 기준
 * - 과거 = 오늘 이전, lookbackDays 안의 기록
 * - 진짜 할인: 오늘가 <= 과거 최저가 × 0.97
 * - 가짜 할인 의심: 오늘가 >= 과거 최저가 × 1.03 (예전에 더 싸게 판 적 있음)
 * - 그 사이: 평소 수준
 * - 정가 부풀림: 오늘 정가 > 과거 정가 중 최저 (할인율이 커 보이게 만든 경우)
 */
public final class DealJudge {

    static final double TOLERANCE = 0.03;

    private DealJudge() {
    }

    /**
     * @param today        오늘 날짜
     * @param todayNormal  오늘 정가
     * @param compareTo    판정할 가격 (오늘 판매가 또는 내가 산 가격)
     * @param history      저장된 기록 전체 (오늘 것 포함해도 된다. 내부에서 걸러 낸다)
     * @param lookbackDays 과거로 볼 기간
     */
    public static Judgement judge(LocalDate today, int todayNormal, int compareTo,
                                  List<PricePoint> history, int lookbackDays) {
        LocalDate from = today.minusDays(lookbackDays);
        List<PricePoint> past = history.stream()
                .filter(p -> p.date().isBefore(today) && !p.date().isBefore(from))
                .toList();

        int displayed = todayNormal > 0 ? pct(todayNormal - compareTo, todayNormal) : 0;

        if (past.isEmpty()) {
            Verdict v = compareTo >= todayNormal ? Verdict.NO_DISCOUNT : Verdict.NOT_ENOUGH_DATA;
            return new Judgement(v, compareTo, displayed, null, null, null, null, false, null, 0);
        }

        PricePoint lowest = past.stream()
                .min(Comparator.comparingInt(PricePoint::salePrice).thenComparing(PricePoint::date, Comparator.reverseOrder()))
                .orElseThrow();
        int typical = median(past.stream().mapToInt(PricePoint::salePrice).sorted().toArray());
        int pastNormalMin = past.stream().mapToInt(PricePoint::normalPrice).min().orElseThrow();
        boolean inflated = todayNormal > pastNormalMin;

        Verdict v;
        if (compareTo >= todayNormal && compareTo >= lowest.salePrice()) {
            v = Verdict.NO_DISCOUNT;
        } else if (compareTo <= lowest.salePrice() * (1 - TOLERANCE)) {
            v = Verdict.REAL_DEAL;
        } else if (compareTo >= lowest.salePrice() * (1 + TOLERANCE)) {
            v = Verdict.PAST_WAS_CHEAPER;
        } else {
            v = Verdict.USUAL;
        }

        return new Judgement(v, compareTo, displayed, lowest.salePrice(), lowest.date(), typical,
                pct(typical - compareTo, typical), inflated, pastNormalMin, past.size());
    }

    static int pct(int part, int whole) {
        return (int) Math.round(part * 100.0 / whole);
    }

    static int median(int[] sorted) {
        int n = sorted.length;
        return n % 2 == 1 ? sorted[n / 2] : (sorted[n / 2 - 1] + sorted[n / 2]) / 2;
    }
}
