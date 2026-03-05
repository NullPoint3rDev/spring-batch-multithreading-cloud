package io.github.stanislavkrasilnikov.batch.config;

import io.github.stanislavkrasilnikov.batch.dto.ProductInput;
import org.springframework.batch.item.ItemStream;
import org.springframework.batch.item.ItemStreamReader;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.item.file.transform.FieldSet;
import org.springframework.batch.item.ExecutionContext;
import org.springframework.core.io.Resource;

public class PartitionedCsvItemReader implements ItemStreamReader<ProductInput> {

    private final FlatFileItemReader<ProductInput> delegate;
    private final int maxItems;
    private int readCount;
    private boolean opened;

    public PartitionedCsvItemReader(Resource resource, int startLine, int endLine) {
        this.maxItems = endLine - startLine + 1;
        this.delegate = new FlatFileItemReaderBuilder<ProductInput>()
                .name("partitionedCsvReader")
                .resource(resource)
                .delimited()
                .names("name", "price", "quantity")
                .fieldSetMapper(this::mapFieldSet)
                .linesToSkip(startLine)
                .build();
        this.readCount = 0;
    }

    private ProductInput mapFieldSet(FieldSet fieldSet) {
        return new ProductInput(
                fieldSet.readString("name"),
                fieldSet.readBigDecimal("price"),
                fieldSet.readInt("quantity"));
    }

    @Override
    public void open(ExecutionContext executionContext) {
        if (delegate instanceof ItemStream) {
            ((ItemStream) delegate).open(executionContext);
            opened = true;
        }
    }

    private void ensureOpen() {
        if (!opened && delegate instanceof ItemStream) {
            ((ItemStream) delegate).open(new ExecutionContext());
            opened = true;
        }
    }

    @Override
    public void update(ExecutionContext executionContext) {
        if (delegate instanceof ItemStream) {
            ((ItemStream) delegate).update(executionContext);
        }
    }

    @Override
    public void close() {
        if (delegate instanceof ItemStream) {
            ((ItemStream) delegate).close();
        }
        opened = false;
    }

    @Override
    public ProductInput read() throws Exception {
        if (readCount >= maxItems) return null;
        ensureOpen();
        ProductInput item = delegate.read();
        if (item != null) readCount++;
        return item;
    }
}
