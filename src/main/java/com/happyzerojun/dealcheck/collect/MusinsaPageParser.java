package com.happyzerojun.dealcheck.collect;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 무신사 상품 페이지 HTML 안에 들어 있는 상품 JSON 조각에서 가격을 꺼낸다.
 * 화면 구조(CSS)가 아니라 페이지에 함께 내려오는 데이터 키를 읽어서, 디자인이 바뀌어도 덜 깨진다.
 * 아카이브에 남은 옛 페이지도 같은 키를 쓰므로 같은 파서를 쓴다.
 */
public final class MusinsaPageParser {

    private static final Pattern NAME = Pattern.compile("\"goodsNm\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    /** 2026-11 현재 페이지는 brandName, 옛 페이지는 brandNm 을 쓴다. */
    private static final Pattern BRAND = Pattern.compile("\"brand(?:Name|Nm)\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern NORMAL = Pattern.compile("\"normalPrice\"\\s*:\\s*(\\d+)");
    private static final Pattern SALE = Pattern.compile("\"salePrice\"\\s*:\\s*(\\d+)");

    private MusinsaPageParser() {
    }

    public static Optional<ProductPrice> parse(String html) {
        if (html == null || html.isEmpty()) return Optional.empty();
        Integer normal = firstInt(NORMAL, html);
        Integer sale = firstInt(SALE, html);
        if (normal == null || sale == null || sale <= 0) return Optional.empty();
        // 정가가 판매가보다 낮게 찍힌 페이지는 정가 정보가 없는 것으로 본다.
        int normalSafe = Math.max(normal, sale);
        return Optional.of(new ProductPrice(firstString(NAME, html), firstString(BRAND, html), normalSafe, sale));
    }

    private static Integer firstInt(Pattern p, String s) {
        Matcher m = p.matcher(s);
        return m.find() ? Integer.valueOf(m.group(1)) : null;
    }

    private static String firstString(Pattern p, String s) {
        Matcher m = p.matcher(s);
        if (!m.find()) return null;
        return unescape(m.group(1));
    }

    private static String unescape(String raw) {
        StringBuilder out = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '\\' && i + 1 < raw.length()) {
                char n = raw.charAt(++i);
                switch (n) {
                    case 'u' -> {
                        if (i + 4 < raw.length()) {
                            out.append((char) Integer.parseInt(raw.substring(i + 1, i + 5), 16));
                            i += 4;
                        }
                    }
                    case 'n' -> out.append(' ');
                    default -> out.append(n);
                }
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
