package io.keepsake.pdf.editor.processors;

import com.google.protobuf.Timestamp;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.geom.Rectangle;
import com.itextpdf.pdfcleanup.PdfCleanUpLocation;
import com.itextpdf.pdfcleanup.PdfCleaner;
import io.desertrat.keepsake.commons.processors.RequestProcessor;
import io.desertrat.keepsake.protocols.CommonResponseMetaOuterClass;
import io.desertrat.keepsake.protocols.FilePointersOuterClass;
import io.desertrat.keepsake.protocols.S3DataStoreOuterClass;
import io.desertrat.keepsake.protocols.pdfeditor.PdfRedactionRequest;
import io.desertrat.keepsake.protocols.pdfeditor.PdfRedactionResponse;
import io.desertrat.keepsake.protocols.pdfeditor.RedactionRectangle;
import io.keepsake.pdf.editor.entities.RedactionRectangleEntity;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;

import java.io.ByteArrayInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class PdfRedaction extends RequestProcessor<PdfRedactionRequest, PdfRedactionResponse> {

    @Override
    public PdfRedactionResponse process(PdfRedactionRequest payload) throws IOException {
        var newFileKey = payload.getS3DataStore().getFileKey() + ".redacted.pdf";
        try {
            var newPath = Path.of(baseLocalDir() + newFileKey);
            var downloadFileRequest = buildDownloadObjectRequest(payload.getS3DataStore());
            // download the entire pdf
            var downloadedFile = s3Transfer.downloadFile(downloadFileRequest);
            downloadedFile.completionFuture().join();
            var redactionRectangleEntityList = setupRedactionRectangle(payload.getRectanglesList());
            var pdfInputStream = new ByteArrayInputStream(Files.readAllBytes(Path.of(baseLocalDir() + payload.getS3DataStore().getFileKey())));
            var pdfOutputStream = new FileOutputStream(newPath.toFile());
            var locations = makeLocations(redactionRectangleEntityList);
            PdfCleaner.cleanUp(pdfInputStream, pdfOutputStream, locations);
            pdfInputStream.close();
            pdfOutputStream.close();
            // since we can only upload whole directories, once all the streams are closed get rid of the
            // original
            Files.delete(Path.of(baseLocalDir() + payload.getS3DataStore().getFileKey()));
            updateInPlace(payload.getS3DataStore(), newPath.toString());
        } catch (IOException e) {
            Log.error(e);
            throw e;
        }
        return PdfRedactionResponse.newBuilder().setStorageId(newFileKey)
                .setMeta(CommonResponseMetaOuterClass.CommonResponseMeta.newBuilder()
                        .setCorrelationId(payload.getCorrelationId())
                        .setMessage("PDF Redaction Successful")
                        .setTimestamp(Timestamp.getDefaultInstance())
                        .setCorrelationId(payload.getCorrelationId())
                        .setUserUuid(payload.getUserUuid()))
                .addFiles(FilePointersOuterClass.FilePointers.newBuilder()
                        .setFileName(newFileKey)
                        .setFileMime("application/pdf")
                )
                .setStorageId(payload.getStorageId())
                .build();
    }

    private void updateInPlace(S3DataStoreOuterClass.S3DataStore dataStore, String newPath) throws IOException {
        var pathWithoutFile = newPath.substring(0, newPath.indexOf(dataStore.getFileName()));
        var uploadRequest = buildDirectoryUploadRequest(dataStore, pathWithoutFile);
        uploadRequest.completionFuture().join();
    }

    private List<PdfCleanUpLocation> makeLocations(List<RedactionRectangleEntity> redactionRectangleEntities) {
        return redactionRectangleEntities.stream()
                .map(rect -> new PdfCleanUpLocation(
                        rect.getPageNum(),
                        new Rectangle(
                                rect.getXPos(),
                                rect.getYPos(),
                                rect.getRectangleLength(),
                                rect.getRectangleWidth()),
                        ColorConstants.BLACK))
                .toList();
    }

    private List<RedactionRectangleEntity> setupRedactionRectangle(List<RedactionRectangle> redactionRectangles) {
        var entities = new ArrayList<RedactionRectangleEntity>();
        redactionRectangles.forEach(redactionRectangle -> {
            var rectEntity = new RedactionRectangleEntity();
            rectEntity.setPageNum(redactionRectangle.getPageNum());
            rectEntity.setRectangleAlpha(redactionRectangle.getRectangleAlpha());
            rectEntity.setRectangleWidth(redactionRectangle.getRectangleWidth());
            rectEntity.setRectangleLength(redactionRectangle.getRectangleLength());
            rectEntity.setXPos(redactionRectangle.getXPos());
            rectEntity.setYPos(redactionRectangle.getYPos());
            rectEntity.setRectangleFillColor(redactionRectangle.getRectangleFillColor());
            entities.add(rectEntity);
        });
        return entities;
    }
}
