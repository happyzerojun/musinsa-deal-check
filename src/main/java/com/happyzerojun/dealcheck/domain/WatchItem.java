package com.happyzerojun.dealcheck.domain;

import jakarta.persistence.*;
import java.time.Instant;

/** 내가 지켜보는 무신사 상품 하나. 상품 번호(goodsNo)로 유일하다. */
@Entity
@Table(name = "watch_item",
        uniqueConstraints = @UniqueConstraint(name = "uk_watch_item_goods_no", columnNames = "goods_no"))
public class WatchItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "goods_no", nullable = false)
    private Long goodsNo;

    @Column(length = 300)
    private String name;

    @Column(length = 100)
    private String brand;

    /** 내가 실제로 산 가격(쿠폰 포함). 없으면 null. */
    private Integer paidPrice;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected WatchItem() {
    }

    public WatchItem(Long goodsNo) {
        this.goodsNo = goodsNo;
    }

    public void updateInfo(String name, String brand) {
        if (name != null && !name.isBlank()) this.name = name;
        if (brand != null && !brand.isBlank()) this.brand = brand;
    }

    public void setPaidPrice(Integer paidPrice) {
        this.paidPrice = paidPrice;
    }

    public Long getId() { return id; }
    public Long getGoodsNo() { return goodsNo; }
    public String getName() { return name; }
    public String getBrand() { return brand; }
    public Integer getPaidPrice() { return paidPrice; }
    public Instant getCreatedAt() { return createdAt; }

    public String productUrl() {
        return "https://www.musinsa.com/products/" + goodsNo;
    }
}
