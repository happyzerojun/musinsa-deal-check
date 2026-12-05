<div align="center">
  <h1>🏷️ 무신사 진짜 할인 판정 (개인용)</h1>
  <p><a href="https://github.com/happyzerojun/musinsa-deal-check/actions/workflows/ci.yml"><img src="https://github.com/happyzerojun/musinsa-deal-check/actions/workflows/ci.yml/badge.svg?branch=main" alt="CI"></a></p>
  <p><strong>세일가가 진짜 싼 건지, 내가 기록한 과거 가격과 비교해 판정하는 개인 도구</strong></p>
  <p>🧪 <b>테스트</b> 18개 &nbsp;·&nbsp; 💸 비용 0원, 내 컴퓨터(127.0.0.1)에서만 동작 &nbsp;·&nbsp; 🛑 기본 설정은 무신사 사이트를 읽지 않음</p>
</div>

- 정가를 올려 할인율을 부풀렸는지
- 예전에 더 싸게 판 적이 있는지
- 내가 산 가격이 잘 산 건지
- 네이버 쇼핑·쿠팡·무신사 유즈드·번개장터·중고나라·당근에 더 싼 게 있는지 (바로 가기)

가격은 내가 앱에서 본 값을 직접 입력해요. 자동 수집은 약관·데이터베이스권 위험 때문에 꺼 두었고, 켜는 방법과 위험은 6절에 있어요. 기획 문서(PRD): <https://claude.ai/artifact/6gBdUDgiQArnVGRuuss84S>

## 🎯 한눈에 보기

| 문제 | 해결 | 증거 (테스트) |
|---|---|---|
| "43% 할인"이 **정가를 올려 만든 숫자**일 수 있다 | 과거 365일 기록의 최저가·중앙값과 비교해 실제 할인율을 나란히 표시, 정가가 과거보다 높으면 "정가 부풀림" | `pastWasCheaper`, `inflatedListPrice`, `realDeal` 등 판정 테스트 6개 |
| 스케줄 수집과 버튼 수집이 겹쳐 **같은 날 기록이 여러 줄** | `(상품, 날짜, 출처)` 유니크 제약, 위반 예외는 트랜잭션 **밖**에서 처리 | `sameDaySameSourceIsStoredOnceEvenUnderConcurrentWrites` |
| 유니크 위반을 트랜잭션 안에서 잡으면 **`UnexpectedRollbackException`** | 저장을 `TransactionTemplate`의 짧은 트랜잭션으로 분리 (동시 저장 테스트가 실제로 잡아낸 버그) | 같은 테스트, "일부러 망가뜨려 볼 실험" 1번 |
| 저장 버튼 **연타**가 사용자에게 오류로 보인다 | 막힌 쪽은 새 트랜잭션으로 한 번 더 시도해 수정으로 끝냄(`upsertManual`) | `manualDoubleSubmitLeavesOneRowWithLastValue` |
| 50개 수집 중 1개 실패로 **전부 롤백** | 외부 요청은 트랜잭션 밖, 저장만 상품별 `REQUIRES_NEW` | – |

## 💻 Tech Stack

| 구분 | 기술 |
|---|---|
| **Backend** | ![Java 17](https://img.shields.io/badge/Java_17-007396?style=flat&logo=openjdk&logoColor=white) ![Spring Boot 3.3](https://img.shields.io/badge/Spring_Boot_3.3-6DB33F?style=flat&logo=springboot&logoColor=white) ![Spring Data JPA](https://img.shields.io/badge/Spring_Data_JPA-6DB33F?style=flat&logo=spring&logoColor=white) ![Maven](https://img.shields.io/badge/Maven-C71A36?style=flat&logo=apachemaven&logoColor=white) |
| **Database** | ![H2](https://img.shields.io/badge/H2_파일_DB-09476B?style=flat&logo=h2database&logoColor=white) |
| **Frontend** | ![Thymeleaf](https://img.shields.io/badge/Thymeleaf-005F0F?style=flat&logo=thymeleaf&logoColor=white) |
| **External** | ![Naver Search API](https://img.shields.io/badge/네이버_검색_API_선택-03C75A?style=flat&logo=naver&logoColor=white) |
| **Test / CI** | ![JUnit5](https://img.shields.io/badge/JUnit5-25A162?style=flat&logo=junit5&logoColor=white) ![GitHub Actions](https://img.shields.io/badge/GitHub_Actions-2088FF?style=flat&logo=githubactions&logoColor=white) |

## ✨ 화면

**▶ 내레이션 시연 영상 (49초, 목소리·배경음 포함)** 이미지를 누르면 영상이 열려요.

[<img src="docs/demo/narrated-poster.jpg" width="640" alt="musinsa-deal-check 내레이션 시연 영상 (클릭하면 재생)"/>](docs/demo/narrated.mp4)

**GIF**

`mvn spring-boot:run`으로 띄운 앱을 자동으로 조작해 녹화했어요. 가상 상품을 등록하고, 과거 가격 두 줄(9월 39,000원, 10월 42,000원)과 오늘 가격(정가 79,000원, 판매가 45,000원)을 넣으면 "가짜 할인 의심"과 "정가 부풀림(59,000원 → 79,000원)"이 나와요. 영상: [docs/demo/demo.mp4](docs/demo/demo.mp4)

<img src="docs/demo/demo.gif" width="480" alt="진짜 할인 판정 시연"/>

## 1. 준비물

- JDK 17 이상 (맥: `brew install --cask temurin@21`, 윈도우: PowerShell에서 `winget install EclipseAdoptium.Temurin.21.JDK`)
- 실행 도구 둘 중 하나
  - **IntelliJ IDEA** (Community 무료판도 됨): 가장 쉽습니다. 맥·윈도우 같은 방법.
  - **Maven** 명령줄: 맥 `brew install maven`. 윈도우는 IntelliJ를 권장합니다.

## 2. 실행

IntelliJ: `File → Open` 으로 이 폴더를 열고, Maven 프로젝트로 불러온 뒤 `DealCheckApplication` 의 실행 버튼(▶)을 누릅니다.

명령줄:

```bash
mvn spring-boot:run
```

처음 한 번은 라이브러리를 받느라 2~3분 걸립니다. `Started DealCheckApplication` 이 보이면 브라우저에서 <http://localhost:8080> 을 엽니다.

- 메모리: 명령줄 실행은 힙을 256MB로 묶어 두었습니다. IntelliJ에서는 실행 설정의 VM options 에 `-Xmx256m` 을 넣으면 8GB 윈도우 노트북에서도 가볍게 돭니다.
- 끄기: 터미널에서 `Ctrl + C`, IntelliJ에서는 정지(■) 버튼.
- 접속 범위: `127.0.0.1` 에만 열려서 같은 와이파이의 다른 사람은 들어올 수 없습니다.

## 3. 쓰는 법

1. 무신사 앱에서 상품 → 공유 → 복사. 공유 문구를 통째로 붙여 넣어도 주소 앞 글자는 상품명으로 들어갑니다(공유 문구 형식은 확인 필요).
2. 브랜드, 이미 샀다면 산 가격(쿠폰 적용 후 결제 금액)도 넣고 **등록**.
3. 상세 화면의 **앱에서 본 가격 입력**에 정가(취소선 가격)와 판매가(쿠폰 전)를 넣습니다. 날짜를 비우면 오늘, 같은 날 다시 넣으면 그날 값을 고칩니다.
4. 예전 캡처·주문 내역으로 본 가격도 그 날짜로 넣으면 바로 과거 기록이 됩니다. 과거 기록이 한 줄이라도 있으면 진짜 할인인지 판정합니다.

살까 말까 고민될 때마다 그날 가격을 한 줄씩 넣는 것이 기본 사용법입니다. 기록이 쌓일수록 판정이 정확해집니다.

## 4. 판정 기준

과거 = 오늘 이전 365일 안의 기록. 쿠폰·등급 할인 전 판매가로 비교합니다.

| 판정 | 기준 |
| --- | --- |
| 진짜 할인 | 지금 가격 ≤ 과거 최저가 × 0.97 |
| 평소 수준 | 과거 최저가와 3% 안쪽 차이 |
| 가짜 할인 의심 | 지금 가격 ≥ 과거 최저가 × 1.03 (예전에 더 싸게 판 적 있음) |
| 할인 없음 | 판매가 = 정가 |
| 판정 불가 | 과거 기록 없음 (신상품에 많음) |
| + 정가 부풀림 | 지금 정가 > 과거 정가 중 최저 |

"실제 할인율" = (과거 판매가 중앙값 − 지금 가격) ÷ 과거 판매가 중앙값. 화면 표시 할인율과 나란히 보여 줍니다.

## 5. 네이버 쇼핑 가격 비교 켜기 (선택, 무료)

키가 없으면 "다른 곳" 칸에 검색 링크만 나옵니다. 키를 넣으면 다른 쇼핑몰 최저가 5개가 표로 나옵니다.

1. <https://developers.naver.com> → Application → 애플리케이션 등록 → 사용 API에서 **검색** 선택.
2. 발급된 Client ID, Client Secret 을 환경 변수로 넣고 실행합니다.

```bash
# 맥
NAVER_CLIENT_ID=발급ID NAVER_CLIENT_SECRET=발급비밀키 mvn spring-boot:run

# IntelliJ (맥·윈도우): 실행 설정 → Environment variables 에
# NAVER_CLIENT_ID=발급ID;NAVER_CLIENT_SECRET=발급비밀키
```

키는 코드나 저장소에 적지 마세요. 하루 호출 한도는 25,000회로 안내돼 있습니다(확인 필요). 상세 화면을 열 때만 1회 부릅니다.

## 6. 사이트별로 무엇을 하고, 무엇을 안 하나

| 사이트 | 이 도구가 하는 일 | 이유 |
| --- | --- | --- |
| 무신사 | 기본: 아무 요청도 보내지 않음. 가격은 직접 입력 | 공식 공개 API 없음(확인 필요), 약관상 자동 수집 금지 조항과 데이터베이스권 위험 |
| 무신사 (자동 수집을 켰을 때) | 등록한 상품 페이지만 하루 1회 읽음 (3초 간격, 최대 100개) | 개인 열람 수준으로 제한. 결과를 공개·재배포하지 않음 |
| 인터넷 아카이브 (자동 수집을 켰을 때) | 공개 CDX API로 과거 무신사 페이지 조회 | API는 공개지만 내용이 무신사 페이지 복사본이라 같은 위험으로 보고 함께 꺼 둠 |
| 네이버 쇼핑 | 공식 검색 API (키를 넣었을 때만) | 공식 무료 API |
| 쿠팡 | 검색 링크만 만듦 | 약관이 자동 수집을 금지, 공개 검색 API 없음 |
| 무신사 유즈드·번개장터·중고나라·당근 | 검색 링크만 만듦 | 공식 공개 API 없음, 중고 장터는 개인 판매자 정보가 섞여 있음 |

자동 수집 켜기(위험을 알고 개인용으로만):

```bash
DEALCHECK_AUTO_COLLECT=true mvn spring-boot:run
# IntelliJ: Environment variables 에 DEALCHECK_AUTO_COLLECT=true
```

켜면 등록할 때 아카이브의 과거 가격과 오늘 가격을 불러오고, 매일 오전 9시 10분에 한 번씩 저장하며, 첫 화면에 **지금 전체 수집** 버튼이 나옵니다. 끄면(기본) 스케줄러도 버튼도 외부 요청을 보내지 않습니다(`ManualFlowTest` 가 확인).

주의: 이 판단은 법률 자문이 아닙니다. 이 도구를 **공개 서비스로 바꾸거나 수집 범위를 넓히면** 약관 위반·데이터베이스권 침해 문제가 생길 수 있으니 그 전에 전문가 확인이 필요합니다.

## 7. 구조

```
domain/   WatchItem(관심 상품), PriceSnapshot(하루 한 줄 가격)
collect/  MusinsaClient, WaybackClient, PoliteHttp(요청 간격), SnapshotWriter(저장 트랜잭션), PriceCollector(스케줄)
judge/    DealJudge(순수 판정 로직)
compare/  NaverShoppingClient(공식 API), CompareLinks(검색 링크)
web/      화면(Thymeleaf)
```

설계에서 신경 쓴 점

- **트랜잭션 경계**: 외부 요청은 트랜잭션 밖에서 끝내고, 저장만 상품별 짧은 트랜잭션(`REQUIRES_NEW`)으로 커밋합니다. 50개 중 1개가 실패해도 나머지는 남습니다.
- **동시성**: 스케줄 수집과 버튼 수집이 겹치면 `AtomicBoolean` 으로 하나만 돌고, 같은 날 같은 출처 기록은 `(상품, 날짜, 출처)` 유니크 제약으로 한 줄만 남습니다. 유니크 위반 예외는 트랜잭션 **밖**에서 잡습니다. 안에서 잡으면 rollback-only 로 표시돼 커밋 때 `UnexpectedRollbackException` 이 납니다(동시 저장 테스트가 실제로 잡아낸 버그).
- **직접 입력의 동시성**: 저장 버튼을 두 번 눌러 두 요청이 동시에 들어오면 둘 다 "그날 기록 없음"을 보고 삽입을 시도합니다. 유니크 제약이 하나를 막고, 막힌 쪽은 트랜잭션 밖에서 예외를 잡아 새 트랜잭션으로 한 번 더 시도해 수정으로 끝납니다(`SnapshotWriter.upsertManual`).
- **인덱스**: `(watch_item_id, captured_on, source)` 유니크 인덱스가 "한 상품의 기록을 날짜순으로" 읽는 조회도 덮습니다. 그래서 1차 판에 따로 있던 `(watch_item_id, captured_on)` 인덱스는 중복이라 뺐습니다. 100개 × 365일 = 최대 36,500줄이라 H2 파일 DB로 충분합니다.
- **출처 컬럼은 문자열**: H2 는 `EnumType.STRING` 을 ENUM 타입으로 만들어, 값(MANUAL)을 추가하면 기존 테이블과 안 맞습니다. `@JdbcTypeCode(VARCHAR)` 로 문자열 컬럼에 고정했습니다. 1차 판을 실행한 적이 있다면 `data/` 폴더를 지우고 다시 실행하세요.
- **병목**: 속도를 막는 건 DB가 아니라 일부러 넣은 3초 요청 간격입니다. 100개 수집 ≈ 5분. 공개 서비스로 키우면 첫 병목은 수집 처리량과 차단 위험입니다.

## 8. 일부러 망가뜨려 볼 실험

1. `SnapshotWriter` 에서 `TransactionTemplate` 을 빼고 메서드에 `@Transactional` 을 붙인 뒤 `try/catch` 를 안으로 옮겨 `SnapshotWriterTest` 를 돌려 보기. 왜 `UnexpectedRollbackException` 이 나는지 설명해 보기.
2. `price_snapshot` 의 유니크 제약을 지우고 같은 테스트를 돌려 보기. 동시에 8번 저장하면 몇 줄이 남는지, 판정의 "과거 기록 수"가 어떻게 틀어지는지 보기.
3. `upsertManual` 의 `catch` 재시도를 지우고 `manualDoubleSubmitLeavesOneRowWithLastValue` 를 돌려 보기. 연타한 요청 중 몇 개가 사용자에게 오류로 보이게 되는지 세어 보기.

## 9. 한계

- 기본 설정은 직접 입력이라, 내가 넣은 날의 가격만 압니다. 넣지 않은 날 더 싸게 팔았다면 놓칩니다.
- 인터넷 아카이브 기록(자동 수집을 켰을 때)은 상품당 몇 장뿐이고 신상품은 없습니다.
- 쿠폰·회원 등급·카드 할인은 사람마다 달라 반영하지 않았습니다.
- (자동 수집을 켰을 때) 무신사 페이지 구조가 바뀌면 가격 읽기가 실패할 수 있습니다. 그때 화면에 "가격을 찾지 못함"이 뜹니다 → `MusinsaPageParser` 수정.
- 네이버 결과에는 이름만 비슷한 다른 상품이 섞일 수 있습니다.

## 테스트

```bash
mvn test      # 또는 IntelliJ에서 src/test 우클릭 → Run Tests
```

판정 기준 테스트는 2026-11-24에 실제로 본 무신사 블프 가격으로 만들었습니다. GitHub Actions가 푸시·PR마다 같은 테스트를 돌립니다.
