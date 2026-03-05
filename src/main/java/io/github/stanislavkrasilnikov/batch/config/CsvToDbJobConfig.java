package io.github.stanislavkrasilnikov.batch.config;

import io.github.stanislavkrasilnikov.batch.dto.ProductInput;
import io.github.stanislavkrasilnikov.batch.dto.ProductOutput;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.item.database.JdbcBatchItemWriter;
import org.springframework.batch.item.database.builder.JdbcBatchItemWriterBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Configuration
public class CsvToDbJobConfig {

    private static final int CHUNK_SIZE = 10;

    @Bean
    public Job csvToDbJob(JobRepository jobRepository, Step csvToDbStep) {
        return new JobBuilder("csvToDbJob", jobRepository)
                .start(csvToDbStep)
                .build();
    }

    @Bean
    public Step csvToDbStep(JobRepository jobRepository,
                            PlatformTransactionManager transactionManager,
                            FlatFileItemReader<ProductInput> productCsvReader,
                            ItemProcessor<ProductInput, ProductOutput> productProcessor,
                            JdbcBatchItemWriter<ProductOutput> productDbWriter) {
        return new StepBuilder("csvToDbStep", jobRepository)
                .<ProductInput, ProductOutput>chunk(CHUNK_SIZE, transactionManager)
                .reader(productCsvReader)
                .processor(productProcessor)
                .writer(productDbWriter)
                .build();
    }

    @Bean
    public FlatFileItemReader<ProductInput> productCsvReader(
            @Value("${batch.csv.path:classpath:data/products.csv}") Resource resource) {
        return new FlatFileItemReaderBuilder<ProductInput>()
                .name("productCsvReader")
                .resource(resource)
                .delimited()
                .names("name", "price", "quantity")
                .fieldSetMapper(fieldSet -> new ProductInput(
                        fieldSet.readString("name"),
                        fieldSet.readBigDecimal("price"),
                        fieldSet.readInt("quantity")))
                .linesToSkip(1)
                .build();
    }

    @Bean
    public ItemProcessor<ProductInput, ProductOutput> productProcessor() {
        return input -> {
            var totalValue = input.price().multiply(
                    BigDecimal.valueOf(input.quantity().longValue()));
            return new ProductOutput(input.name(), totalValue, LocalDateTime.now());
        };
    }

    @Bean
    public JdbcBatchItemWriter<ProductOutput> productDbWriter(DataSource dataSource) {
        return new JdbcBatchItemWriterBuilder<ProductOutput>()
                .dataSource(dataSource)
                .sql("INSERT INTO output_products (name, total_value, created_at) VALUES (?, ?, ?)")
                .itemPreparedStatementSetter((item, ps) -> {
                    ps.setString(1, item.name());
                    ps.setBigDecimal(2, item.totalValue());
                    ps.setObject(3, item.createdAt());
                })
                .build();
    }
}
