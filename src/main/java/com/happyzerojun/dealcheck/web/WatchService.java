package com.happyzerojun.dealcheck.web;

import com.happyzerojun.dealcheck.collect.CollectResult;
import com.happyzerojun.dealcheck.collect.PriceCollector;
import com.happyzerojun.dealcheck.collect.SnapshotWriter;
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
    private final SnapshotWriter writer;
    private final DealCheckProperties props;
    private final Clock clock;

    public WatchService(WatchItemRepository items, PriceSnapshotRepository snapshots, PriceCollector collector,
                        SnapshotWriter writer, DealCheckProperties props, Clock clock) {
        this.items = items;
        this.snapshots = snapshots;
        this.collector = collector;
        this.writer = writer;
        this.props = props;
        this.clock = clock;
    }

    public record Registered(Long itemId, String message) {
    }

    /**
     * 상품 등록. 기본(자동 수집 꺼짐)은 외부 요청 없이 번호·이름만 저장하고, 가격은 상세 화면에서 직접 입력한다.
     * 자동 수집을 켜 두었으면 아카이브의 과거 가격과 오늘 가격까지 불러온다. 네트워크 실패는 메시지로 돌려준다.
     */
    public Registered register(String input, String name, String brand, Integer paidPrice) {
        Long goodsNo = GoodsNoParser.parse(input)
                .orElseThrow(() -> new IllegalArgumentException("무신사 상품 주소나 상품 번호를 넣어 주세요."));
        WatchItem item = items.findByGoodsNo(goodsNo).orElseGet(() -> {
            if (items.count() >= props.maxWatchItems()) {
                throw new IllegalStateException("개인용 상한(" + props.maxWatchItems() + "개)을 넘었습니다. 안 보는 상품을 지워 주세요.");
            }
            return items.save(new WatchItem(goodsNo));
        });
        item.updateInfo(blankToNull(name) != null ? name.trim() : GoodsNoParser.nameHint(input).orElse(null),
                blankToNull(brand) != null ? brand.trim() : null);
        if (paidPrice != null && paidPrice > 0) item.setPaidPrice(paidPrice);
        items.save(item);
        if (!collector.enabled()) {
            return new Registered(item.getId(), goodsNo + " 등록. 앱에서 본 정가와 판매가를 아래에 입력하세요.");
        }
        CollectResult past = collector.importWayback(item);
        String today;
        try {
            today = collector.collectToday(item) ? "오늘 가격 저장" : "오늘 가격은 이미 있음";
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            today = "오늘 가격 실패: " + e.getMessage();
        }
        return new Registered(item.getId(), goodsNo + " 등록. 과거 기록 " + past.summary() + ". " + today);
    }

    /** 직접 입력. 규칙을 어기면 IllegalArgumentException 으로 화면에 메시지를 돌려준다. */
    public String recordPrice(Long itemId, LocalDate capturedOn, Integer normalPrice, Integer salePrice) {
        if (!items.existsById(itemId)) throw new ItemNotFoundException();
        LocalDate today = LocalDate.now(clock);
        LocalDate date = capturedOn == null ? today : capturedOn;
        if (date.isAfter(today)) throw new IllegalArgumentException("미래 날짜는 넣을 수 없습니다.");
        if (salePrice == null || salePrice <= 0) throw new IllegalArgumentException("판매가를 넣어 주세요.");
        int normal = normalPrice == null || normalPrice <= 0 ? salePrice : normalPrice; // 정가를 비우면 할인 없음으로 본다
        if (salePrice > normal) throw new IllegalArgumentException("판매가가 정가보다 클 수 없습니다.");
        boolean created = writer.upsertManual(itemId, date, normal, salePrice);
        return date + " 가격 " + (created ? "저장" : "수정");
    }

    @Transactional
    public void updateInfo(Long itemId, String name, String brand) {
        WatchItem item = items.findById(itemId).orElseThrow(ItemNotFoundException::new);
        item.updateInfo(blankToNull(name) == null ? null : name.trim(), blankToNull(brand) == null ? null : brand.trim());
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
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
