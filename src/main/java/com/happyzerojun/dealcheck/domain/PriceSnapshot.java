package com.happyzerojun.dealcheck.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

/**
 * 하루 한 줄짜리 가격 기록.
 * (상품, 날짜, 출처)가 유일하므로 스케줄러가 두 번 돌거나 버튼을 연타해도 같은 날 기록이 중복되지 않는다.
 */
@Entity
@Table(name = "price_snapshot",
        uniqueConstraints = @UniqueConstraint(name = "uk_snapshot_item_date_source",
                columnNames = {"watch_item_id", "captured_on", "source"}),
        indexes = @Index(name = "idx_snapshot_item_date", columnList = "watch_item_id, captured_on"))
public class PriceSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "watch_item_id", nullable = false)
    private WatchItem watchItem;

    @Column(name = "captured_on", nullable = false)
    private LocalDate capturedOn;

    /** 화면에 표시되는 정가(취소선 가격) */
    @Column(nullable = false)
    private int normalPrice;

    /** 쿠폰·등급 할인 전 판매가 */
    @Column(nullable = false)
    private int salePrice;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PriceSource source;

    protected PriceSnapshot() {
    }

    public PriceSnapshot(WatchItem watchItem, LocalDate capturedOn, int normalPrice, int salePrice, PriceSource source) {
        this.watchItem = watchItem;
        this.capturedOn = capturedOn;
        this.normalPrice = normalPrice;
        this.salePrice = salePrice;
        this.source = source;
    }

    public Long getId() { return id; }
    public WatchItem getWatchItem() { return watchItem; }
    public LocalDate getCapturedOn() { return capturedOn; }
    public int getNormalPrice() { return normalPrice; }
    public int getSalePrice() { return salePrice; }
    public PriceSource getSource() { return source; }
}
