package com.happyzerojun.dealcheck.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.LocalDate;

/**
 * 하루 한 줄짜리 가격 기록.
 * (상품, 날짜, 출처)가 유일하므로 스케줄러가 두 번 돌거나 버튼을 연타해도 같은 날 기록이 중복되지 않는다.
 */
@Entity
@Table(name = "price_snapshot",
        uniqueConstraints = @UniqueConstraint(name = "uk_snapshot_item_date_source",
                columnNames = {"watch_item_id", "captured_on", "source"}))
// (watch_item_id, captured_on, source) 유니크 인덱스가 상품별 날짜순 조회도 덮으므로 별도 인덱스는 두지 않는다.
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

    /** H2 는 EnumType.STRING 을 ENUM 타입으로 만들어 값을 추가할 때 스키마가 안 맞는다. 문자열 컬럼으로 고정한다. */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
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

    /** 같은 날 직접 입력을 다시 하면 그날 값을 고친다. */
    public void changePrices(int normalPrice, int salePrice) {
        this.normalPrice = normalPrice;
        this.salePrice = salePrice;
    }

    public Long getId() { return id; }
    public WatchItem getWatchItem() { return watchItem; }
    public LocalDate getCapturedOn() { return capturedOn; }
    public int getNormalPrice() { return normalPrice; }
    public int getSalePrice() { return salePrice; }
    public PriceSource getSource() { return source; }
}
