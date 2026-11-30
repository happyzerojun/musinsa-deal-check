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

    /**
     * 공유 문구에서 주소 앞 글자를 상품명 후보로 꺼낸다. 예: "니티드 코튼 미니멀 라운드 니트 https://..." → "니티드 코튼 미니멀 라운드 니트".
     * 무신사 앱 공유 문구의 정확한 형식은 확인 필요라, 주소 앞에 글자가 있을 때만 쓰고 없으면 빈 값이다.
     */
    public static Optional<String> nameHint(String input) {
        if (input == null) return Optional.empty();
        int at = input.indexOf("http");
        if (at <= 0) return Optional.empty();
        String hint = input.substring(0, at)
                .replaceAll("\\[(무신사|MUSINSA)]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (hint.isEmpty() || hint.length() > 300) return Optional.empty();
        return Optional.of(hint);
    }
}
