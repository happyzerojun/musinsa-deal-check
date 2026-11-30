package com.happyzerojun.dealcheck.web;

import com.happyzerojun.dealcheck.collect.MusinsaClient;
import com.happyzerojun.dealcheck.collect.ProductPrice;
import com.happyzerojun.dealcheck.collect.WaybackClient;
import com.happyzerojun.dealcheck.domain.WatchItemRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 자동 수집을 켠 경우. 외부 사이트는 가짜로 바꾸고, 등록 → 판정 → 화면 표시까지 한 번에 확인한다. */
@SpringBootTest(properties = "dealcheck.auto-collect-enabled=true")
@AutoConfigureMockMvc
class WatchFlowTest {

    @Autowired MockMvc mvc;
    @Autowired WatchItemRepository items;
    @MockBean MusinsaClient musinsa;
    @MockBean WaybackClient wayback;

    @Test
    void registerThenSeeVerdicts() throws Exception {
        long goodsNo = 2116450L;
        given(wayback.history(eq(goodsNo), any(LocalDate.class), anyInt())).willReturn(List.of(
                new WaybackClient.DatedPrice(LocalDate.now().minusDays(200),
                        new ProductPrice("헤비웨이트 속기모 리얼 와이드 히든 밴딩 슬랙스 [블랙]", "무신사 스탠다드", 49900, 49900))));
        given(musinsa.fetch(goodsNo)).willReturn(Optional.of(
                new ProductPrice("헤비웨이트 속기모 리얼 와이드 히든 밴딩 슬랙스 [블랙]", "무신사 스탠다드", 59900, 39990)));

        mvc.perform(post("/items").param("input", "https://www.musinsa.com/products/2116450").param("paidPrice", "52000"))
                .andExpect(status().is3xxRedirection());

        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("진짜 할인")))
                .andExpect(content().string(containsString("정가 인상으로 할인율 부풀림")))
                .andExpect(content().string(containsString("가짜 할인 의심"))); // 52,000원에 산 건 비싸게 산 것

        Long id = items.findByGoodsNo(goodsNo).orElseThrow().getId();
        mvc.perform(get("/items/" + id))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("과거 정가 49,900원 → 지금 59,900원")))
                .andExpect(content().string(containsString("인터넷 아카이브")))
                .andExpect(content().string(containsString("m.bunjang.co.kr")));
    }
}
