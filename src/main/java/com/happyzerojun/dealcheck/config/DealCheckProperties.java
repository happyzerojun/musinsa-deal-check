package com.happyzerojun.dealcheck.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * application.yml 의 dealcheck.* 설정.
 *
 * @param requestIntervalMillis 외부 요청 사이 최소 간격
 * @param maxWatchItems         지켜볼 수 있는 상품 수 상한 (개인용 규모 유지)
 * @param lookbackDays          판정에 쓰는 과거 기간
 * @param waybackMaxSnapshots   아카이브에서 상품당 불러올 최대 장수
 * @param naverClientId         네이버 검색 API (비워 두면 네이버 비교는 링크만)
 * @param naverClientSecret     네이버 검색 API 비밀키
 * @param autoCollectEnabled    무신사 페이지·인터넷 아카이브 자동 수집. 약관·데이터베이스권 위험이 있어 기본 꺼짐
 */
@ConfigurationProperties(prefix = "dealcheck")
public record DealCheckProperties(
        @DefaultValue("3000") long requestIntervalMillis,
        @DefaultValue("100") int maxWatchItems,
        @DefaultValue("365") int lookbackDays,
        @DefaultValue("8") int waybackMaxSnapshots,
        @DefaultValue("") String naverClientId,
        @DefaultValue("") String naverClientSecret,
        @DefaultValue("false") boolean autoCollectEnabled) {

    public boolean naverEnabled() {
        return naverClientId != null && !naverClientId.isBlank()
                && naverClientSecret != null && !naverClientSecret.isBlank();
    }
}
