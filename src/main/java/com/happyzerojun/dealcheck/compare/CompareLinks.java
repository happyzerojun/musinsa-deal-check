package com.happyzerojun.dealcheck.compare;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 쿠팡·중고 장터는 공식 공개 검색 API가 없거나 약관이 자동 수집을 막는다.
 * 그래서 이 도구는 그 사이트들을 긁지 않고, 내가 클릭해서 여는 검색 링크만 만든다.
 */
public final class CompareLinks {

    private CompareLinks() {
    }

    public static List<CompareLink> forQuery(String query) {
        String q = URLEncoder.encode(query, StandardCharsets.UTF_8);
        return List.of(
                new CompareLink("네이버 쇼핑", "https://search.shopping.naver.com/search/all?query=" + q, "새 상품 최저가"),
                new CompareLink("쿠팡", "https://www.coupang.com/np/search?q=" + q, "새 상품"),
                new CompareLink("무신사 유즈드", "https://www.musinsa.com/search/goods?keyword=" + q + "&isUsed=true", "무신사 중고 (주소 형식 확인 필요)"),
                new CompareLink("번개장터", "https://m.bunjang.co.kr/search/products?q=" + q, "중고"),
                new CompareLink("중고나라", "https://web.joongna.com/search/" + q, "중고"),
                new CompareLink("당근", "https://www.daangn.com/kr/buy-sell/?search=" + q, "중고, 동네 기준"));
    }

    /** 대괄호 기획명·색상 수 표기를 빼서 다른 사이트 검색이 잘 걸리게 한다. */
    public static String searchQuery(String brand, String name) {
        String cleaned = name == null ? "" : name
                .replaceAll("\\[[^]]*]", " ")
                .replaceAll("\\([^)]*\\)", " ")
                .replaceAll("_?\\d+\\s*(COLOR|color|colors|COLORS)", " ")
                .replaceAll("\\s+", " ")
                .trim();
        String b = brand == null ? "" : brand.trim();
        return (b + " " + cleaned).trim();
    }
}
