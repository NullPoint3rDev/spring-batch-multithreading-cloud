package io.github.stanislavkrasilnikov.batch.config;

import io.github.stanislavkrasilnikov.batch.dto.ProductInput;
import io.github.stanislavkrasilnikov.batch.dto.ProductOutput;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.partition.PartitionHandler;
import org.springframework.batch.core.partition.support.Partitioner;
import org.springframework.batch.core.partition.support.TaskExecutorPartitionHandler;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.database.JdbcBatchItemWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class CsvPartitioningJobConfig {

    private static final int CHUNK_SIZE = 10;
    private static final int DEFAULT_GRID_SIZE = 4;

    @Bean
    public TaskExecutor partitionTaskExecutor(
            @Value("${batch.partition.grid-size:" + DEFAULT_GRID_SIZE + "}") int gridSize) {
        var executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(gridSize);
        executor.setMaxPoolSize(gridSize);
        executor.setQueueCapacity(0);
        executor.setThreadNamePrefix("partition-");
        executor.afterPropertiesSet();
        return executor;
    }

    @Bean
    public Partitioner productCsvPartitioner(
            @Value("${batch.csv.path:classpath:data/products.csv}") Resource resource,
            @Value("${batch.partition.grid-size:" + DEFAULT_GRID_SIZE + "}") int gridSize) {
        return new CsvLinePartitioner(resource, gridSize);
    }

    @Bean
    @StepScope
    public ItemReader<ProductInput> partitionedProductCsvReader(
            @Value("${batch.csv.path:classpath:data/products.csv}") Resource resource,
            @Value("#{stepExecutionContext['startLine']}") int startLine,
            @Value("#{stepExecutionContext['endLine']}") int endLine) {
        return new PartitionedCsvItemReader(resource, startLine, endLine);
    }

    @Bean
    public Step csvToDbSlaveStep(JobRepository jobRepository,
                                 PlatformTransactionManager txManager,
                                 ItemReader<ProductInput> partitionedProductCsvReader,
                                 ItemProcessor<ProductInput, ProductOutput> productProcessor,
                                 JdbcBatchItemWriter<ProductOutput> productDbWriter) {
        return new StepBuilder("csvToDbSlaveStep", jobRepository)
                .<ProductInput, ProductOutput>chunk(CHUNK_SIZE, txManager)
                .reader(partitionedProductCsvReader)
                .processor(productProcessor)
                .writer(productDbWriter)
                .build();
    }

    @Bean
    public PartitionHandler partitionHandler(Step csvToDbSlaveStep,
                                             TaskExecutor partitionTaskExecutor,
                                             @Value("${batch.partition.grid-size:" + DEFAULT_GRID_SIZE + "}") int gridSize) {
        var handler = new TaskExecutorPartitionHandler();
        handler.setStep(csvToDbSlaveStep);
        handler.setGridSize(gridSize);
        handler.setTaskExecutor(partitionTaskExecutor);
        return handler;
    }

    @Bean
    public Step csvToDbMasterStep(JobRepository jobRepository,
                                  Step csvToDbSlaveStep,
                                  Partitioner productCsvPartitioner,
                                  PartitionHandler partitionHandler) {
        return new StepBuilder("csvToDbMasterStep", jobRepository)
                .partitioner("csvToDbSlaveStep", productCsvPartitioner)
                .step(csvToDbSlaveStep)
                .partitionHandler(partitionHandler)
                .build();
    }

    @Bean
    public Job csvToDbPartitionedJob(JobRepository jobRepository, Step csvToDbMasterStep) {
        return new JobBuilder("csvToDbPartitionedJob", jobRepository)
                .start(csvToDbMasterStep)
                .build();
    }
}