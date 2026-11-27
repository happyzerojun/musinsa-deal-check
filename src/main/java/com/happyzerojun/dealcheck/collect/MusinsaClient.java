package com.happyzerojun.dealcheck.collect;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Optional;

@Component
public class MusinsaClient {

    private final PoliteHttp http;

    public MusinsaClient(PoliteHttp http) {
        this.http = http;
    }

    public Optional<ProductPrice> fetch(long goodsNo) throws IOException, InterruptedException {
        return MusinsaPageParser.parse(http.get("https://www.musinsa.com/products/" + goodsNo));
    }
}
