package com.happyzerojun.dealcheck.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface PriceSnapshotRepository extends JpaRepository<PriceSnapshot, Long> {

    /** idx_snapshot_item_date 인덱스를 그대로 타는 조회 */
    List<PriceSnapshot> findByWatchItemIdOrderByCapturedOnAsc(Long watchItemId);

    boolean existsByWatchItemIdAndCapturedOnAndSource(Long watchItemId, LocalDate capturedOn, PriceSource source);

    void deleteByWatchItemId(Long watchItemId);
}
