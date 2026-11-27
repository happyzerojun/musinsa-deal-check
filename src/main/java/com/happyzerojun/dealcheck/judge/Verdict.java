package com.happyzerojun.dealcheck.judge;

public enum Verdict {
    REAL_DEAL("진짜 할인", "기록된 과거 판매가 중 가장 낮은 값보다 3% 이상 싸다"),
    USUAL("평소 수준", "과거 최저가와 거의 같다. 급하게 살 이유는 없다"),
    PAST_WAS_CHEAPER("가짜 할인 의심", "과거에 지금보다 3% 이상 싸게 판 적이 있다"),
    NO_DISCOUNT("할인 없음", "판매가가 정가와 같다"),
    NOT_ENOUGH_DATA("판정 불가", "비교할 과거 기록이 없다");

    private final String label;
    private final String meaning;

    Verdict(String label, String meaning) {
        this.label = label;
        this.meaning = meaning;
    }

    public String label() { return label; }
    public String meaning() { return meaning; }
}
