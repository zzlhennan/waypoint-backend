package com.zzl.waypointbackend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * 采样点并发采集线程池。
 *
 * <p>显式 {@link ThreadPoolExecutor}（不用 {@code Executors.newFixedThreadPool}），
 * 把核心/最大线程数、队列容量、拒绝策略都摆到台面上，避免默认无界队列的隐患。
 *
 * <p>固定 3 线程：配合免费版单 key 3 QPS + 多 key 轮询，打满而不超限。
 * 全局共享一个池（不每次请求新建），避免反复创建销毁线程的开销。
 */
@Configuration
public class CollectExecutorConfig {

    @Bean(destroyMethod = "shutdown")
    public ExecutorService collectExecutor() {
        return new ThreadPoolExecutor(
                3,                                      // corePoolSize：核心线程数
                3,                                      // maximumPoolSize：最大线程数（固定池）
                0L,                                     // keepAliveTime：多余线程空闲存活时间
                TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(200),         // 有界队列（装采样点任务，200 足够）
                r -> {                                   // threadFactory：给线程命名，排查问题好定位
                    Thread t = new Thread(r, "collect-pool");
                    t.setDaemon(false);
                    return t;
                },
                new ThreadPoolExecutor.CallerRunsPolicy() // 拒绝策略：队列满了让调用线程自己跑（不丢任务）
        );
    }
}