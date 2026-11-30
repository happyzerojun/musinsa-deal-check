package com.happyzerojun.dealcheck.web;

import com.happyzerojun.dealcheck.compare.CompareLinks;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GoodsNoParserTest {

    @Test
    void parsesUrlsAndNumbers() {
        assertThat(GoodsNoParser.parse("https://www.musinsa.com/products/2757451?utm=app")).contains(2757451L);
        assertThat(GoodsNoParser.parse("무신사에서 공유 https://musinsa.com/app/goods/3585225")).contains(3585225L);
        assertThat(GoodsNoParser.parse(" 6948481 ")).contains(6948481L);
        assertThat(GoodsNoParser.parse("https://www.coupang.com/vp/products/123")).isEmpty();
    }

    @Test
    void nameHintTakesTextBeforeUrl() {
        assertThat(GoodsNoParser.nameHint("[무신사] 니티드 코튼 미니멀 라운드 니트 https://www.musinsa.com/products/2757451"))
                .contains("니티드 코튼 미니멀 라운드 니트");
        assertThat(GoodsNoParser.nameHint("https://www.musinsa.com/products/2757451")).isEmpty();
        assertThat(GoodsNoParser.nameHint("2757451")).isEmpty();
    }

    @Test
    void searchQueryDropsPromoBrackets() {
        assertThat(CompareLinks.searchQuery("트릴리온", "[기획] 에센셜 CP 이중지 크롭 긴팔티_7color"))
                .isEqualTo("트릴리온 에센셜 CP 이중지 크롭 긴팔티");
    }
}
