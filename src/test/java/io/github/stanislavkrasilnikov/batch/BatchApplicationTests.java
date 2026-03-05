package io.github.stanislavkrasilnikov.batch;

import org.junit.jupiter.api.Test;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

@SpringBootTest
class BatchApplicationTests {

    @Autowired
    private JobLauncher jobLauncher;

    @Autowired
    @Qualifier("firstJob")
    private Job firstJob;

    @Autowired
    @Qualifier("csvToDbJob")
    private Job csvToDbJob;

    @Autowired
    @Qualifier("csvToDbPartitionedJob")
    private Job csvToDbPartitionedJob;

    @Test
    void runFirstJob() throws Exception {
        JobExecution execution = jobLauncher.run(firstJob,
                new JobParametersBuilder()
                        .addLong("runId", System.currentTimeMillis())
                        .toJobParameters());
        assertThat(execution.getStatus()).isEqualTo(BatchStatus.COMPLETED);
    }

    @Test
    void runCsvToDbJob() throws Exception {
        JobExecution execution = jobLauncher.run(csvToDbJob,
                new JobParametersBuilder()
                        .addLong("runId", System.currentTimeMillis())
                        .toJobParameters());
        assertThat(execution.getStatus()).isEqualTo(BatchStatus.COMPLETED);
    }

    @Test
    void runCsvToDbPartitionedJob() throws Exception {
        JobExecution execution = jobLauncher.run(csvToDbPartitionedJob,
                new JobParametersBuilder()
                        .addLong("runId", System.currentTimeMillis())
                        .toJobParameters());
        assertThat(execution.getStatus()).isEqualTo(BatchStatus.COMPLETED);
    }
}