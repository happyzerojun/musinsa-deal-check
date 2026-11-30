package com.happyzerojun.dealcheck.collect;

import com.happyzerojun.dealcheck.config.DealCheckProperties;
import com.happyzerojun.dealcheck.domain.PriceSource;
import com.happyzerojun.dealcheck.domain.WatchItem;
import com.happyzerojun.dealcheck.domain.WatchItemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class PriceCollector {

    private static final Logger log = LoggerFactory.getLogger(PriceCollector.class);

    private final WatchItemRepository items;
    private final MusinsaClient musinsa;
    private final WaybackClient wayback;
    private final SnapshotWriter writer;
    private final DealCheckProperties props;
    private final Clock clock;
    /** 전체 수집이 겹쳐 돌지 않게 막는 깃발 */
    private final AtomicBoolean running = new AtomicBoolean(false);

    public PriceCollector(WatchItemRepository items, MusinsaClient musinsa, WaybackClient wayback,
                          SnapshotWriter writer, DealCheckProperties props, Clock clock) {
        this.items = items;
        this.musinsa = musinsa;
        this.wayback = wayback;
        this.writer = writer;
        this.props = props;
        this.clock = clock;
    }

    /** 매일 오전 9시 10분(한국 시간)에 전체 수집. 컴퓨터가 꺼져 있었으면 화면의 "지금 수집" 버튼으로 채운다. */
    @Scheduled(cron = "${dealcheck.collect-cron:0 10 9 * * *}", zone = "Asia/Seoul")
    public void scheduledCollect() {
        if (!props.autoCollectEnabled()) return; // 기본 꺼짐: 외부 요청 0건
        CollectResult r = collectAllToday();
        log.info("정기 수집 완료: {}", r.summary());
    }

    public boolean enabled() {
        return props.autoCollectEnabled();
    }

    public CollectResult collectAllToday() {
        if (!props.autoCollectEnabled()) {
            return new CollectResult(0, 0, 0, "자동 수집이 꺼져 있음");
        }
        if (!running.compareAndSet(false, true)) {
            return new CollectResult(0, 0, 0, "이미 수집 중");
        }
        try {
            int saved = 0, skipped = 0, failed = 0;
            String lastError = null;
            List<WatchItem> all = items.findAll();
            for (WatchItem item : all) {
                try {
                    if (collectToday(item)) saved++; else skipped++;
                } catch (Exception e) {
                    failed++;
                    lastError = item.getGoodsNo() + ": " + e.getMessage();
                    log.warn("수집 실패 goodsNo={} : {}", item.getGoodsNo(), e.toString());
                    if (e instanceof InterruptedException) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
            return new CollectResult(saved, skipped, failed, lastError);
        } finally {
            running.set(false);
        }
    }

    public boolean collectToday(WatchItem item) throws Exception {
        Optional<ProductPrice> price = musinsa.fetch(item.getGoodsNo());
        if (price.isEmpty()) {
            throw new IllegalStateException("상품 페이지에서 가격을 찾지 못함 (페이지 구조 변경 또는 판매 종료 가능성)");
        }
        return writer.save(item.getId(), LocalDate.now(clock), price.get(), PriceSource.MUSINSA);
    }

    public CollectResult importWayback(WatchItem item) {
        LocalDate today = LocalDate.now(clock);
        try {
            int saved = 0, skipped = 0;
            for (WaybackClient.DatedPrice dp : wayback.history(item.getGoodsNo(),
                    today.minusDays(props.lookbackDays()), props.waybackMaxSnapshots())) {
                if (writer.save(item.getId(), dp.date(), dp.price(), PriceSource.WAYBACK)) saved++; else skipped++;
            }
            return new CollectResult(saved, skipped, 0, null);
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            return new CollectResult(0, 0, 1, e.getMessage());
        }
    }
}
