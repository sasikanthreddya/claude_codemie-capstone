package com.calleridentifier.web;

import static com.calleridentifier.web.ApiTestSupport.contactJson;
import static com.calleridentifier.web.ApiTestSupport.postJson;
import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.calleridentifier.repository.ContactRepository;

/** Scenario 9 / P-5: simultaneous saves of the same normalised number, decided by the DB UNIQUE constraint. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConcurrentSaveIntegrationTest {

    private static final int THREADS = 10;

    @Value("${local.server.port}")
    int port;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    ContactRepository repository;

    @BeforeEach
    void clean() {
        jdbc.sql("DELETE FROM contacts").update();
    }

    @RepeatedTest(5)
    void parallelSavesOfSameNumberGiveExactlyOneCreatedAndRestConflict() throws Exception {
        // Differently formatted spellings of the same normalised number, with differing names.
        String[] spellings = {"9876543210", "+91 9876543210", "98765-43210", "+91 98765-43210", " 9876543210 "};
        CountDownLatch ready = new CountDownLatch(THREADS);
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            List<Future<HttpResponse<String>>> futures = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                String number = spellings[i % spellings.length];
                String name = "Name" + i;
                Callable<HttpResponse<String>> task = () -> {
                    ready.countDown();
                    go.await();
                    return postJson(port, contactJson(number, name));
                };
                futures.add(pool.submit(task));
            }
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            go.countDown();

            int created = 0;
            int conflict = 0;
            List<Integer> other = new ArrayList<>();
            for (Future<HttpResponse<String>> f : futures) {
                int status = f.get(30, TimeUnit.SECONDS).statusCode();
                if (status == 201) {
                    created++;
                } else if (status == 409) {
                    conflict++;
                } else {
                    other.add(status);
                }
            }

            assertThat(other).as("unexpected statuses").isEmpty();
            assertThat(created).isEqualTo(1);
            assertThat(conflict).isEqualTo(THREADS - 1);
            assertThat(jdbc.sql("SELECT COUNT(*) FROM contacts").query(Long.class).single()).isEqualTo(1);
            assertThat(repository.findNameByNumber("9876543210")).isPresent();
        } finally {
            pool.shutdownNow();
        }
    }
}
