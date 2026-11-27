package com.happyzerojun.dealcheck.collect;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 인터넷 아카이브(공개 API)에 남은 무신사 상품 페이지에서 과거 가격을 불러온다.
 * 처음 등록한 상품도 바로 판정할 수 있게 하는 "초기 데이터" 역할. 신상품은 기록이 없을 수 있다.
 */
@Component
public class WaybackClient {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyyMMdd");
    private final PoliteHttp http;
    private final ObjectMapper mapper = new ObjectMapper();

    public WaybackClient(PoliteHttp http) {
        this.http = http;
    }

    public record DatedPrice(LocalDate date, ProductPrice price) {
    }

    public List<DatedPrice> history(long goodsNo, LocalDate from, int maxSnapshots) throws IOException, InterruptedException {
        String cdx = "https://web.archive.org/cdx/search/cdx?url=musinsa.com/products/" + goodsNo
                + "&from=" + from.format(TS) + "&output=json&filter=statuscode:200&limit=500";
        JsonNode rows = mapper.readTree(http.get(cdx));

        // 하루에 여러 장이 있으면 그날 마지막 한 장만 쓴다.
        Map<LocalDate, String> perDay = new LinkedHashMap<>();
        for (int i = 1; i < rows.size(); i++) { // 0번 줄은 헤더
            String ts = rows.get(i).get(1).asText();
            perDay.put(LocalDate.parse(ts.substring(0, 8), TS), ts);
        }
        List<String> picks = new ArrayList<>(perDay.values());
        if (picks.size() > maxSnapshots) picks = picks.subList(picks.size() - maxSnapshots, picks.size());

        List<DatedPrice> out = new ArrayList<>();
        for (String ts : picks) {
            String url = "https://web.archive.org/web/" + ts + "id_/https://www.musinsa.com/products/" + goodsNo;
            try {
                Optional<ProductPrice> p = MusinsaPageParser.parse(http.get(url));
                p.ifPresent(price -> out.add(new DatedPrice(LocalDate.parse(ts.substring(0, 8), TS), price)));
            } catch (IOException e) {
                // 한 장 실패는 건너뛴다. 나머지 기록은 살린다.
            }
        }
        return out;
    }
}
