package io.github.stanislavkrasilnikov.batch.controller;

import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.beans.factory.annotation.Qualifier;

import java.util.Map;

@RestController
@RequestMapping("/api/jobs")
public class JobTriggerController {

    private final JobLauncher jobLauncher;
    private final Job csvToDbJob;
    private final Job csvToDbPartitionedJob;

    public JobTriggerController(JobLauncher jobLauncher,
                                @Qualifier("csvToDbJob") Job csvToDbJob,
                                @Qualifier("csvToDbPartitionedJob") Job csvToDbPartitionedJob) {
        this.jobLauncher = jobLauncher;
        this.csvToDbJob = csvToDbJob;
        this.csvToDbPartitionedJob = csvToDbPartitionedJob;
    }

    @PostMapping("/csv-to-db")
    public ResponseEntity<Map<String, String>> runCsvToDb() throws Exception {
        var execution = jobLauncher.run(csvToDbJob,
                new JobParametersBuilder().addLong("runId", System.currentTimeMillis()).toJobParameters());
        return ResponseEntity.ok(Map.of(
                "jobName", "csvToDbJob",
                "status", execution.getStatus().name()));
    }

    @PostMapping("/csv-to-db-partitioned")
    public ResponseEntity<Map<String, String>> runCsvToDbPartitioned() throws Exception {
        var execution = jobLauncher.run(csvToDbPartitionedJob,
                new JobParametersBuilder().addLong("runId", System.currentTimeMillis()).toJobParameters());
        return ResponseEntity.ok(Map.of(
                "jobName", "csvToDbPartitionedJob",
                "status", execution.getStatus().name()));
    }
}
