package com.happyzerojun.dealcheck.web;

import com.happyzerojun.dealcheck.compare.CompareLink;
import com.happyzerojun.dealcheck.domain.PriceSnapshot;
import com.happyzerojun.dealcheck.domain.WatchItem;
import com.happyzerojun.dealcheck.judge.Judgement;

import java.util.List;

/**
 * @param latest      가장 최근 기록 (없으면 null)
 * @param todayJudge  최근 판매가 기준 판정 (기록이 없으면 null)
 * @param paidJudge   내가 산 가격 기준 판정 (산 가격이 없으면 null)
 */
public record ItemView(WatchItem item, PriceSnapshot latest, Judgement todayJudge, Judgement paidJudge,
                       List<PriceSnapshot> history, List<CompareLink> links, String searchQuery) {

    /** 화면에는 최신 기록부터 보여 준다. */
    public List<PriceSnapshot> recentFirst() {
        List<PriceSnapshot> copy = new java.util.ArrayList<>(history);
        java.util.Collections.reverse(copy);
        return copy;
    }
}
