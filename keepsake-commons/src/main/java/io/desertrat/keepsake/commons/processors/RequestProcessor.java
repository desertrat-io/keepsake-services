package io.desertrat.keepsake.commons.processors;

import io.desertrat.keepsake.protocols.S3DataStoreOuterClass;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.ConfigProvider;
import software.amazon.awssdk.transfer.s3.S3TransferManager;
import software.amazon.awssdk.transfer.s3.model.DirectoryUpload;
import software.amazon.awssdk.transfer.s3.model.DownloadFileRequest;
import software.amazon.awssdk.transfer.s3.model.UploadDirectoryRequest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.ExecutionException;

public abstract class RequestProcessor<T, R> {
    @Inject
    protected S3TransferManager s3Transfer;

    public static String baseLocalDir() {
        return ConfigProvider.getConfig().getValue("keepsake.pdf.base.local", String.class);
    }

    public abstract R process(T request) throws ExecutionException, InterruptedException, IOException;

    public DownloadFileRequest buildDownloadObjectRequest(S3DataStoreOuterClass.S3DataStore dataStore) throws IOException {
        Files.createDirectories(Path.of(baseLocalDir(), dataStore.getFilePath()));
        return DownloadFileRequest.builder()
                .getObjectRequest(b -> b.bucket(dataStore.getBucketName())
                        .key(dataStore.getFileKey()))
                .destination(Path.of(baseLocalDir(), dataStore.getFileKey()))
                .build();
    }

    public DirectoryUpload buildDirectoryUploadRequest(S3DataStoreOuterClass.S3DataStore dataStore, String directoryToUpload) throws IOException {
        return s3Transfer.uploadDirectory(UploadDirectoryRequest.builder()
                .source(Paths.get(directoryToUpload))
                .s3Prefix(dataStore.getFilePath())
                .bucket(dataStore.getBucketName())
                .build());
    }
}
