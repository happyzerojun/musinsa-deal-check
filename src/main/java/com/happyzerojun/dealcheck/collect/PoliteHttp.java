package com.happyzerojun.dealcheck.collect;

import com.happyzerojun.dealcheck.config.DealCheckProperties;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * 모든 외부 요청을 한 줄로 세워 최소 간격을 지키는 HTTP 도우미.
 * 개인 도구라도 사이트에 부담을 주지 않는 것이 약관·차단 위험을 줄이는 첫 번째 장치다.
 */
@Component
public class PoliteHttp {

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private final long minIntervalMillis;
    private long lastRequestAt = 0L;

    public PoliteHttp(DealCheckProperties props) {
        this.minIntervalMillis = props.requestIntervalMillis();
    }

    /** synchronized: 스케줄러와 화면 버튼이 동시에 눌려도 요청 간격이 지켜진다. */
    public synchronized String get(String url) throws IOException, InterruptedException {
        long wait = lastRequestAt + minIntervalMillis - System.currentTimeMillis();
        if (wait > 0) Thread.sleep(wait);
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(20))
                    .header("User-Agent", "Mozilla/5.0 (personal price-history tool)")
                    .header("Accept-Language", "ko-KR,ko;q=0.9")
                    .GET().build();
            HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) {
                throw new IOException("HTTP " + res.statusCode() + " " + url);
            }
            return res.body();
        } finally {
            lastRequestAt = System.currentTimeMillis();
        }
    }
}
