package com.happyzerojun.dealcheck.collect;

import com.happyzerojun.dealcheck.domain.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;

/**
 * 가격 한 줄을 저장하는 짧은 트랜잭션.
 * - 네트워크 요청은 트랜잭션 밖에서 끝내고, DB 연결은 저장하는 순간에만 잡는다.
 * - 상품마다 따로 커밋하므로 50개 중 1개가 실패해도 나머지 49개는 남는다.
 * - 같은 날 기록을 두 요청이 동시에 넣으면 유니크 제약이 하나만 남긴다.
 *   이때 생기는 예외는 트랜잭션 "밖"에서 잡는다. 안에서 잡으면 트랜잭션이 rollback-only 로 표시돼
 *   커밋 시점에 UnexpectedRollbackException 이 터진다 (테스트로 확인한 실패).
 */
@Component
public class SnapshotWriter {

    private final WatchItemRepository items;
    private final PriceSnapshotRepository snapshots;
    private final TransactionTemplate tx;

    public SnapshotWriter(WatchItemRepository items, PriceSnapshotRepository snapshots,
                          PlatformTransactionManager txManager) {
        this.items = items;
        this.snapshots = snapshots;
        this.tx = new TransactionTemplate(txManager);
        this.tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** @return 새로 저장했으면 true, 이미 그날 기록이 있으면 false */
    public boolean save(Long itemId, LocalDate date, ProductPrice price, PriceSource source) {
        try {
            Boolean saved = tx.execute(status -> {
                WatchItem item = items.findById(itemId).orElseThrow();
                item.updateInfo(price.name(), price.brand());
                if (snapshots.existsByWatchItemIdAndCapturedOnAndSource(itemId, date, source)) {
                    return false;
                }
                snapshots.saveAndFlush(new PriceSnapshot(item, date, price.normalPrice(), price.salePrice(), source));
                return true;
            });
            return Boolean.TRUE.equals(saved);
        } catch (DataIntegrityViolationException race) {
            return false;
        }
    }

    /**
     * 직접 입력: 그날 MANUAL 기록이 없으면 만들고, 있으면 고친다.
     * 저장 버튼을 두 번 눌러 두 요청이 동시에 "없음"을 보고 둘 다 넣으려 하면 유니크 키가 하나를 막는다.
     * 막힌 쪽은 트랜잭션 밖에서 예외를 잡고 새 트랜잭션에서 한 번 더 시도한다. 이번엔 기록이 보이므로 수정으로 끝난다.
     *
     * @return 새로 만들었으면 true, 기존 값을 고쳤으면 false
     */
    public boolean upsertManual(Long itemId, LocalDate date, int normalPrice, int salePrice) {
        try {
            return upsertOnce(itemId, date, normalPrice, salePrice);
        } catch (DataIntegrityViolationException race) {
            return upsertOnce(itemId, date, normalPrice, salePrice);
        }
    }

    private boolean upsertOnce(Long itemId, LocalDate date, int normalPrice, int salePrice) {
        return Boolean.TRUE.equals(tx.execute(status -> {
            var existing = snapshots.findByWatchItemIdAndCapturedOnAndSource(itemId, date, PriceSource.MANUAL);
            if (existing.isPresent()) {
                existing.get().changePrices(normalPrice, salePrice);
                return false;
            }
            WatchItem item = items.findById(itemId).orElseThrow();
            snapshots.saveAndFlush(new PriceSnapshot(item, date, normalPrice, salePrice, PriceSource.MANUAL));
            return true;
        }));
    }
}
