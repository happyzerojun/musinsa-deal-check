package com.happyzerojun.dealcheck.collect;

/** 상품 페이지 한 장에서 읽어 낸 값 */
public record ProductPrice(String name, String brand, int normalPrice, int salePrice) {
}
