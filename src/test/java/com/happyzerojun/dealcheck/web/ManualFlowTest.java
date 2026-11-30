package com.happyzerojun.dealcheck.web;

import com.happyzerojun.dealcheck.collect.MusinsaClient;
import com.happyzerojun.dealcheck.collect.WaybackClient;
import com.happyzerojun.dealcheck.domain.PriceSnapshotRepository;
import com.happyzerojun.dealcheck.domain.WatchItem;
import com.happyzerojun.dealcheck.domain.WatchItemRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 기본 설정(자동 수집 꺼짐): 무신사·아카이브에 요청을 한 번도 보내지 않고, 직접 입력만으로 판정까지 간다. */
@SpringBootTest
@AutoConfigureMockMvc
class ManualFlowTest {

    @Autowired MockMvc mvc;
    @Autowired WatchItemRepository items;
    @Autowired PriceSnapshotRepository snapshots;
    @MockBean MusinsaClient musinsa;
    @MockBean WaybackClient wayback;

    @Test
    void registerFromShareTextThenJudgeFromManualPrices() throws Exception {
        mvc.perform(post("/items").param("input", "[무신사] 코튼 미니멀 라운드 니트 https://www.musinsa.com/products/2757451")
                        .param("brand", "니티드").param("paidPrice", "18150"))
                .andExpect(status().is3xxRedirection());
        WatchItem item = items.findByGoodsNo(2757451L).orElseThrow();
        assertThat(item.getName()).isEqualTo("코튼 미니멀 라운드 니트");

        String base = "/items/" + item.getId() + "/prices";
        mvc.perform(post(base).param("capturedOn", LocalDate.now().minusDays(30).toString())
                .param("normalPrice", "99000").param("salePrice", "39800")).andExpect(status().is3xxRedirection());
        mvc.perform(post(base).param("normalPrice", "99000").param("salePrice", "34800"))
                .andExpect(status().is3xxRedirection());

        mvc.perform(get("/items/" + item.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("진짜 할인")))   // 34,800 < 39,800 × 0.97
                .andExpect(content().string(containsString("직접 입력")))
                .andExpect(content().string(containsString("search.shopping.naver.com")));

        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("이 도구는 무신사 사이트를 읽지 않습니다")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("지금 전체 수집"))));

        verifyNoInteractions(musinsa, wayback);
    }

    @Test
    void rejectsBadPricesWithMessage() throws Exception {
        WatchItem item = items.save(new WatchItem(3585225L));
        String base = "/items/" + item.getId() + "/prices";

        mvc.perform(post(base).param("normalPrice", "10000").param("salePrice", "20000"))
                .andExpect(flash().attribute("err", "판매가가 정가보다 클 수 없습니다."));
        mvc.perform(post(base).param("capturedOn", LocalDate.now().plusDays(2).toString()).param("salePrice", "20000"))
                .andExpect(flash().attribute("err", "미래 날짜는 넣을 수 없습니다."));
        assertThat(snapshots.findByWatchItemIdOrderByCapturedOnAsc(item.getId())).isEmpty();
    }

    @Test
    void unknownItemIs404AndCollectButtonDoesNothing() throws Exception {
        mvc.perform(get("/items/987654")).andExpect(status().isNotFound());
        mvc.perform(post("/collect")).andExpect(flash().attributeExists("err"));
        verifyNoInteractions(musinsa, wayback);
    }
}
