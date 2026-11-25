package br.usp.aces.config;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SoundClassifierExecutorConfiguration {
    @Bean(name = "efficientAtExecutor", destroyMethod = "shutdown")
    Executor efficientAtExecutor() {
        return new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(32),
                runnable -> { Thread thread = new Thread(runnable, "efficientat-classifier"); thread.setDaemon(true); return thread; },
                new ThreadPoolExecutor.AbortPolicy());
    }
    @Bean(name = "soundClassifierExecutor", destroyMethod = "shutdown")
    Executor soundClassifierExecutor(YamnetProperties properties) {
        int workers = Math.max(1, properties.getWorkerThreads());
        return new ThreadPoolExecutor(workers, workers, 0L, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(2),
                runnable -> { Thread thread = new Thread(runnable, "yamnet-classifier"); thread.setDaemon(true); return thread; },
                new ThreadPoolExecutor.AbortPolicy());
    }
}
