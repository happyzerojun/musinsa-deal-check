package com.happyzerojun.dealcheck.compare;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.happyzerojun.dealcheck.config.DealCheckProperties;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 네이버 검색 API(쇼핑) — 네이버가 공식으로 열어 둔 무료 API라 약관 위험 없이 다른 쇼핑몰 가격을 볼 수 있다.
 * 키는 developers.naver.com 에서 무료로 발급(하루 25,000회, 확인 필요). 키가 없으면 이 기능은 꺼진다.
 */
@Component
public class NaverShoppingClient {

    public record Offer(String title, String mall, int price, String link) {
    }

    private final DealCheckProperties props;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    public NaverShoppingClient(DealCheckProperties props) {
        this.props = props;
    }

    public boolean enabled() {
        return props.naverEnabled();
    }

    /** 무신사를 뺀 다른 판매처 중 가격이 낮은 순으로 최대 5개. 실패하면 빈 값. */
    public Optional<List<Offer>> cheapestElsewhere(String query) {
        if (!enabled() || query.isBlank()) return Optional.empty();
        try {
            String url = "https://openapi.naver.com/v1/search/shop.json?display=20&sort=sim&exclude=used:rental:cbshop&query="
                    + URLEncoder.encode(query, StandardCharsets.UTF_8);
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("X-Naver-Client-Id", props.naverClientId())
                    .header("X-Naver-Client-Secret", props.naverClientSecret())
                    .GET().build();
            HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) return Optional.empty();
            return Optional.of(parse(res.body()));
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    List<Offer> parse(String body) throws Exception {
        JsonNode items = mapper.readTree(body).path("items");
        List<Offer> offers = new ArrayList<>();
        for (JsonNode it : items) {
            String mall = it.path("mallName").asText();
            if (mall.contains("무신사")) continue;
            int price = it.path("lprice").asInt(0);
            if (price <= 0) continue;
            String title = it.path("title").asText().replaceAll("<[^>]+>", "");
            offers.add(new Offer(title, mall, price, it.path("link").asText()));
        }
        offers.sort((a, b) -> Integer.compare(a.price(), b.price()));
        return offers.size() > 5 ? offers.subList(0, 5) : offers;
    }
}
