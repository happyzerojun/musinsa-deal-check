package com.happyzerojun.dealcheck.collect;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

class MusinsaPageParserTest {

    @Test
    void parsesPricesAndUnicodeEscapedBrand() throws Exception {
        String html = new String(Objects.requireNonNull(getClass().getResourceAsStream("/fixtures/musinsa-product.html"))
                .readAllBytes(), StandardCharsets.UTF_8);
        ProductPrice p = MusinsaPageParser.parse(html).orElseThrow();
        assertThat(p.name()).isEqualTo("코튼 미니멀 라운드 니트 BLACK");
        assertThat(p.brand()).isEqualTo("니티드");
        assertThat(p.normalPrice()).isEqualTo(99000);
        assertThat(p.salePrice()).isEqualTo(29800);
    }

    @Test
    void parsesCurrentPageFormatWithBrandName() throws Exception {
        String html = new String(Objects.requireNonNull(getClass().getResourceAsStream("/fixtures/musinsa-product-2026.html"))
                .readAllBytes(), StandardCharsets.UTF_8);
        ProductPrice p = MusinsaPageParser.parse(html).orElseThrow();
        assertThat(p.brand()).isEqualTo("니티드");
        assertThat(p.salePrice()).isEqualTo(34800);
    }

    @Test
    void emptyWhenNoPriceData() {
        assertThat(MusinsaPageParser.parse("<html>점검 중</html>")).isEmpty();
    }
}
