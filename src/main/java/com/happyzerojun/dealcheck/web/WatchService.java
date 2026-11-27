package com.happyzerojun.dealcheck.web;

import com.happyzerojun.dealcheck.collect.CollectResult;
import com.happyzerojun.dealcheck.collect.PriceCollector;
import com.happyzerojun.dealcheck.compare.CompareLinks;
import com.happyzerojun.dealcheck.config.DealCheckProperties;
import com.happyzerojun.dealcheck.domain.*;
import com.happyzerojun.dealcheck.judge.DealJudge;
import com.happyzerojun.dealcheck.judge.Judgement;
import com.happyzerojun.dealcheck.judge.PricePoint;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.*;

@Service
public class WatchService {

    private final WatchItemRepository items;
    private final PriceSnapshotRepository snapshots;
    private final PriceCollector collector;
    private final DealCheckProperties props;
    private final Clock clock;

    public WatchService(WatchItemRepository items, PriceSnapshotRepository snapshots, PriceCollector collector,
                        DealCheckProperties props, Clock clock) {
        this.items = items;
        this.snapshots = snapshots;
        this.collector = collector;
        this.props = props;
        this.clock = clock;
    }

    /** 상품 등록 → 아카이브에서 과거 가격 → 오늘 가격까지 한 번에. 네트워크 실패는 메시지로 돌려준다. */
    public String register(String input, Integer paidPrice) {
        Long goodsNo = GoodsNoParser.parse(input)
                .orElseThrow(() -> new IllegalArgumentException("무신사 상품 주소나 상품 번호를 넣어 주세요."));
        WatchItem item = items.findByGoodsNo(goodsNo).orElseGet(() -> {
            if (items.count() >= props.maxWatchItems()) {
                throw new IllegalStateException("개인용 상한(" + props.maxWatchItems() + "개)을 넘었습니다. 안 보는 상품을 지워 주세요.");
            }
            return items.save(new WatchItem(goodsNo));
        });
        if (paidPrice != null && paidPrice > 0) {
            item.setPaidPrice(paidPrice);
            items.save(item);
        }
        CollectResult past = collector.importWayback(item);
        String today;
        try {
            today = collector.collectToday(item) ? "오늘 가격 저장" : "오늘 가격은 이미 있음";
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            today = "오늘 가격 실패: " + e.getMessage();
        }
        return goodsNo + " 등록. 과거 기록 " + past.summary() + ". " + today;
    }

    @Transactional
    public void setPaidPrice(Long itemId, Integer paidPrice) {
        items.findById(itemId).ifPresent(i -> i.setPaidPrice(paidPrice == null || paidPrice <= 0 ? null : paidPrice));
    }

    @Transactional
    public void delete(Long itemId) {
        snapshots.deleteByWatchItemId(itemId);
        items.deleteById(itemId);
    }

    @Transactional(readOnly = true)
    public List<ItemView> listViews() {
        List<ItemView> views = new ArrayList<>();
        for (WatchItem item : items.findAll()) views.add(view(item));
        return views;
    }

    @Transactional(readOnly = true)
    public Optional<ItemView> viewOf(Long itemId) {
        return items.findById(itemId).map(this::view);
    }

    private ItemView view(WatchItem item) {
        List<PriceSnapshot> history = snapshots.findByWatchItemIdOrderByCapturedOnAsc(item.getId());
        PriceSnapshot latest = history.isEmpty() ? null : history.get(history.size() - 1);
        List<PricePoint> points = history.stream()
                .map(s -> new PricePoint(s.getCapturedOn(), s.getNormalPrice(), s.getSalePrice()))
                .toList();

        Judgement todayJudge = null;
        Judgement paidJudge = null;
        if (latest != null) {
            // 가장 최근 기록 날짜를 "오늘"로 놓고 그 이전과 비교한다.
            todayJudge = DealJudge.judge(latest.getCapturedOn(), latest.getNormalPrice(), latest.getSalePrice(),
                    points, props.lookbackDays());
            if (item.getPaidPrice() != null) {
                paidJudge = DealJudge.judge(LocalDate.now(clock).plusDays(1), latest.getNormalPrice(),
                        item.getPaidPrice(), points, props.lookbackDays());
            }
        }
        String q = CompareLinks.searchQuery(item.getBrand(), item.getName());
        return new ItemView(item, latest, todayJudge, paidJudge, history, CompareLinks.forQuery(q), q);
    }
}
