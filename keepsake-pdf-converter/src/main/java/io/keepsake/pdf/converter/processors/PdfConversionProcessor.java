package io.keepsake.pdf.converter.processors;


import io.desertrat.keepsake.commons.processors.RequestProcessor;
import io.keepsake.pdf.converter.entities.PageEntity;
import io.keepsake.pdf.converter.entities.PdfDocumentEntity;
import io.keepsake.pdf.converter.events.DocumentSplit;
import io.keepsake.pdf.converter.events.NewDocumentToProcess;
import io.desertrat.keepsake.protocols.S3DataStoreOuterClass;
import io.desertrat.keepsake.protocols.pdfconverter.ConvertPdfToJpegRequest;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.tools.imageio.ImageIOUtil;
import org.eclipse.microprofile.config.Config;
import software.amazon.awssdk.transfer.s3.S3TransferManager;
import software.amazon.awssdk.transfer.s3.model.DirectoryUpload;
import software.amazon.awssdk.transfer.s3.model.DownloadFileRequest;
import software.amazon.awssdk.transfer.s3.model.UploadDirectoryRequest;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

@ApplicationScoped
public class PdfConversionProcessor extends RequestProcessor<ConvertPdfToJpegRequest, List<PageEntity>> {
    private final NewDocumentToProcess newDocumentToProcess;
    private final DocumentSplit documentSplit;
    private final S3TransferManager s3Transfer;
    private final int PAGE_DPI;


    @Inject
    public PdfConversionProcessor(NewDocumentToProcess newDocumentToProcess, DocumentSplit documentSplit, S3TransferManager s3Transfer, Config config) {
        this.newDocumentToProcess = newDocumentToProcess;
        this.documentSplit = documentSplit;
        this.s3Transfer = s3Transfer;
        this.PAGE_DPI = Integer.parseInt(config.getConfigValue("keepsake.pdf.page.dpi").getValue());
    }

    public List<PageEntity> process(final ConvertPdfToJpegRequest pdfToJpegRequest)
            throws ExecutionException, InterruptedException, IOException {
        Log.info("Trying to download " + pdfToJpegRequest.getFileLocator());
        try {
            Log.info("build the request");
            var downloadFileRequest = buildDownloadObjectRequest(pdfToJpegRequest.getS3DataStore());
            Log.info("do the download");
            var downloadedFile = s3Transfer.downloadFile(downloadFileRequest);

            Log.info("grabbed a filename:" + downloadedFile.progress().toString());

            Log.info("then resolve");

            var completedFileDownloadRequest = downloadedFile.completionFuture().join();
            Log.info(completedFileDownloadRequest.toString());
            Log.info("Grabbed {" + completedFileDownloadRequest.response().contentLength() + "} bytes");
            var fileKey = pdfToJpegRequest.getS3DataStore().getFileKey();
            var entity = new PdfDocumentEntity();
            entity.setFileKey(fileKey);
            entity.setFileName(pdfToJpegRequest.getS3DataStore().getFileName());
            entity.setUserId(pdfToJpegRequest.getUserUuid());
            var newPagePaths = splitDocument(baseLocalDir(), fileKey, pdfToJpegRequest.getS3DataStore().getFileName(), pdfToJpegRequest.getImageId());
            entity.setNumPages(newPagePaths.size());
            newDocumentToProcess.saveToEventStore(entity, fileKey);
            var pathWithoutFile = fileKey.substring(0, fileKey.indexOf(pdfToJpegRequest.getS3DataStore().getFileName()));
            var directoryUpload = buildDirectoryUploadRequest(pdfToJpegRequest.getS3DataStore(), baseLocalDir() + pathWithoutFile);
            var completedDirectoryUpload = directoryUpload.completionFuture().join();
            completedDirectoryUpload.failedTransfers().forEach(failedTransfer -> Log.warn(failedTransfer.toString() + " failed to upload"));
            return newPagePaths;
        } catch (InterruptedException | ExecutionException | IOException e) {
            Log.error(e);
            throw e;
        }

    }

    private List<PageEntity> splitDocument(String pdfBasePath, String pdfFileKey, String pdfFileName, Long parentImageId) {

        try {
            Log.info("Trying to split: " + pdfFileKey);
            var document = Loader.loadPDF(new File(baseLocalDir() + pdfFileKey));
            var renderer = new PDFRenderer(document);
            Log.info("PDF Loaded, grabbing pages");
            var pages = document.getPages();
            var fileNameWithoutExtension = pdfFileName.substring(0, pdfFileName.indexOf("."));
            var pathWithoutFile = pdfFileKey.substring(0, pdfFileKey.indexOf(pdfFileName));
            Log.info("Pages retrieved, now splitting");
            List<PageEntity> pageEntities = new ArrayList<>();
            for (PDPage page : pages) {
                var fileName = fileNameWithoutExtension + "_page_" + pages.indexOf(page) + ".jpg";
                Log.info("splitting into " + fileName);
                var bufferedImage = renderer.renderImageWithDPI(pages.indexOf(page), PAGE_DPI, ImageType.RGB);
                ImageIOUtil.writeImage(bufferedImage, baseLocalDir() + pathWithoutFile + '/' + fileName, PAGE_DPI);
                var pageEntity = new PageEntity();
                pageEntity.setFileName(fileName);
                // should always be s3
                pageEntity.setFileFinalLocation(pathWithoutFile + fileName);
                pageEntity.setPageNum(pages.indexOf(page) + 1);
                pageEntity.setPageFileSize(0);
                pageEntity.setContainingPath(pathWithoutFile);
                pageEntity.setParentImageId(parentImageId);
                pageEntities.add(pageEntity);
                Log.info("Page added");
                documentSplit.saveToEventStore(pageEntity, pdfFileKey);
            }
            document.close();
            return pageEntities;
        } catch (IOException | ExecutionException | InterruptedException e) {
            Log.error(e);
            Thread.currentThread().interrupt();
            return List.of();
        }
    }
}
