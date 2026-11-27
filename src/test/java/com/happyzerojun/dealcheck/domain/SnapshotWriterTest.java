package com.happyzerojun.dealcheck.domain;

import com.happyzerojun.dealcheck.collect.ProductPrice;
import com.happyzerojun.dealcheck.collect.SnapshotWriter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.util.concurrent.*;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class SnapshotWriterTest {

    @Autowired WatchItemRepository items;
    @Autowired PriceSnapshotRepository snapshots;
    @Autowired SnapshotWriter writer;

    @Test
    void sameDaySameSourceIsStoredOnceEvenUnderConcurrentWrites() throws Exception {
        WatchItem item = items.save(new WatchItem(999001L));
        LocalDate day = LocalDate.of(2026, 11, 27);
        ProductPrice price = new ProductPrice("테스트 니트", "브랜드", 49000, 25650);

        ExecutorService pool = Executors.newFixedThreadPool(4);
        CountDownLatch start = new CountDownLatch(1);
        var futures = IntStream.range(0, 8).mapToObj(i -> pool.submit(() -> {
            start.await();
            return writer.save(item.getId(), day, price, PriceSource.MUSINSA);
        })).toList();
        start.countDown();
        long saved = 0;
        for (Future<Boolean> f : futures) if (f.get(10, TimeUnit.SECONDS)) saved++;
        pool.shutdown();

        assertThat(saved).isEqualTo(1);
        assertThat(snapshots.findByWatchItemIdOrderByCapturedOnAsc(item.getId())).hasSize(1);
        // 같은 날이라도 출처가 다르면 따로 남는다
        assertThat(writer.save(item.getId(), day, price, PriceSource.WAYBACK)).isTrue();
        assertThat(items.findById(item.getId()).orElseThrow().getName()).isEqualTo("테스트 니트");
    }
}
