package com.happyzerojun.dealcheck.web;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** "https://www.musinsa.com/products/2757451?..." 또는 "2757451" 에서 상품 번호를 꺼낸다. 앱 공유 링크도 같은 형식. */
public final class GoodsNoParser {

    private static final Pattern URL = Pattern.compile("musinsa\\.com/(?:products|app/goods)/(\\d{3,12})");
    private static final Pattern NUMBER = Pattern.compile("^\\s*(\\d{3,12})\\s*$");

    private GoodsNoParser() {
    }

    public static Optional<Long> parse(String input) {
        if (input == null) return Optional.empty();
        Matcher m = URL.matcher(input);
        if (m.find()) return Optional.of(Long.parseLong(m.group(1)));
        m = NUMBER.matcher(input);
        if (m.find()) return Optional.of(Long.parseLong(m.group(1)));
        return Optional.empty();
    }
}
