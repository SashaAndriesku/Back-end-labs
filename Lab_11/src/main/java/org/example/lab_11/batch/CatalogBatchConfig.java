package org.example.lab_11.batch;

import lombok.RequiredArgsConstructor;
import org.example.lab_11.domain.Product;
import org.example.lab_11.repository.ProductRepository;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.launch.support.TaskExecutorJobLauncher;
import org.springframework.batch.core.listener.JobExecutionListener;
import org.springframework.batch.core.listener.SkipListener;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.data.RepositoryItemWriter;
import org.springframework.batch.infrastructure.item.data.builder.RepositoryItemWriterBuilder;
import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.FlatFileParseException;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.concurrent.atomic.AtomicReference;

@Configuration
@RequiredArgsConstructor
public class CatalogBatchConfig {

    public static final AtomicReference<String> CURRENT_IMPORT_FILE = new AtomicReference<>();

    @Value("${app.batch.chunk-size:5}")
    private int chunkSize;

    @Value("${app.batch.skip-limit:10}")
    private int skipLimit;

    @Bean(name = "asyncJobLauncher")
    public JobLauncher asyncJobLauncher(JobRepository jobRepository) throws Exception {
        TaskExecutorJobLauncher launcher = new TaskExecutorJobLauncher();
        launcher.setJobRepository(jobRepository);
        launcher.setTaskExecutor(new SimpleAsyncTaskExecutor("batch-import-"));
        launcher.afterPropertiesSet();
        return launcher;
    }

    @Bean
    @StepScope
    public FlatFileItemReader<CatalogCsvRow> catalogCsvReader() {
        String filePath = CURRENT_IMPORT_FILE.get();
        return new FlatFileItemReaderBuilder<CatalogCsvRow>()
                .name("catalogCsvReader")
                .resource(new FileSystemResource(filePath))
                .linesToSkip(1)
                .delimited()
                .names("sku", "name", "categoryCode", "supplierCode", "price", "stock")
                .targetType(CatalogCsvRow.class)
                .build();
    }

    @Bean
    public RepositoryItemWriter<Product> catalogProductWriter(ProductRepository productRepository) {
        return new RepositoryItemWriterBuilder<Product>()
                .repository(productRepository)
                .methodName("save")
                .build();
    }

    @Bean
    public Step catalogImportStep(JobRepository jobRepository,
                                  PlatformTransactionManager transactionManager,
                                  FlatFileItemReader<CatalogCsvRow> catalogCsvReader,
                                  CatalogItemProcessor catalogItemProcessor,
                                  RepositoryItemWriter<Product> catalogProductWriter,
                                  CatalogBatchListeners listeners) {
        return new StepBuilder("catalogImportStep", jobRepository)
                .<CatalogCsvRow, Product>chunk(chunkSize)
                .transactionManager(transactionManager)
                .reader(catalogCsvReader)
                .processor(catalogItemProcessor)
                .writer(catalogProductWriter)
                .faultTolerant()
                .skipLimit(skipLimit)
                .skip(FlatFileParseException.class)
                .skip(InvalidCatalogRowException.class)
                .skip(DataIntegrityViolationException.class)
                .listener((SkipListener<CatalogCsvRow, Product>) listeners)
                .build();
    }

    @Bean
    public Job catalogImportJob(JobRepository jobRepository,
                                Step catalogImportStep,
                                CatalogBatchListeners listeners) {
        return new JobBuilder("catalogImportJob", jobRepository)
                .listener((JobExecutionListener) listeners)
                .start(catalogImportStep)
                .build();
    }
}