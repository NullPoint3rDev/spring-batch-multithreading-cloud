package io.github.stanislavkrasilnikov.batch.config;

import org.springframework.batch.core.partition.support.Partitioner;
import org.springframework.batch.item.ExecutionContext;
import org.springframework.core.io.Resource;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class CsvLinePartitioner implements Partitioner {

    private final Resource resource;
    private final int gridSize;

    public CsvLinePartitioner(Resource resource, int gridSize) {
        this.resource = resource;
        this.gridSize = gridSize;
    }

    @Override
    public Map<String, ExecutionContext> partition(int gridSize) {
        int totalLines = countLines();
        int dataLines = Math.max(0, totalLines - 1);
        if(dataLines == 0) {
            Map<String, ExecutionContext> map = new HashMap<>();
            map.put("partition0", new ExecutionContext());
            return map;
        }

        int linesPerPartition = (int) Math.ceil((double) dataLines / this.gridSize);
        Map<String, ExecutionContext> partitions = new HashMap<>();

        for(int i = 0; i < this.gridSize; i++) {
            int startLine = 1 + i * linesPerPartition;
            int endLine = Math.min(1 + (i + 1) * linesPerPartition - 1, totalLines);
            if (startLine > endLine) continue;

            ExecutionContext context = new ExecutionContext();
            context.putInt("startLine", startLine);
            context.putInt("endLine", endLine);
            context.putString("partitionName", "partition" + i);
            partitions.put("partition" + i, context);
        }
        return partitions;
    }

    private int countLines() {
        try(var reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            int count = 0;
            while(reader.readLine() != null) count++;
            return count;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to count lines in " + resource, e);
        }
    }
}
