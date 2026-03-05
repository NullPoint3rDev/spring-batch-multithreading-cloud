package io.github.stanislavkrasilnikov.batch.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemWriter;
import org.springframework.context.annotation.Bean;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.List;

@Configuration
public class SimpleJobConfig {

    private static final int CHUNK_SIZE = 10;

    @Bean
    public Job firstJob(JobRepository jobRepository, Step firstStep) {
        return new JobBuilder("firstJob", jobRepository)
                .start(firstStep).build();
    }

    @Bean
    public Step firstStep(JobRepository jobRepository,
                          PlatformTransactionManager transactionManager,
                          ItemReader<String> reader,
                          ItemProcessor<String, String> processor,
                          ItemWriter<String> writer) {
        return new StepBuilder("firstStep", jobRepository)
                .<String, String>chunk(CHUNK_SIZE, transactionManager)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .build();
    }

    @Bean
    public ItemReader<String> stringReader() {
        var items = List.of("alfa", "beta", "gamma", "delta", "epsilon");
        var iterator = items.iterator();
        return () -> iterator.hasNext() ? iterator.next() : null;
    }

    @Bean
    public ItemProcessor<String, String> upperCaseProcessor() {
        return String::toUpperCase;
    }

    @Bean
    public ItemWriter<String> loggingWriter() {
        return chunk -> {
            for (String item : chunk) {
                System.out.println("Write: " + item);
            }
        };
    }
}
