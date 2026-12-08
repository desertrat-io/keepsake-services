package io.keepsake.pdf.converter.endpoints;

import com.google.protobuf.Timestamp;
import io.desertrat.keepsake.protocols.CommonResponseMetaOuterClass;
import io.desertrat.keepsake.protocols.pdfconverter.ConvertPdfToJpegRequest;
import io.desertrat.keepsake.protocols.pdfconverter.ConvertPdfToJpegResponse;
import io.desertrat.keepsake.protocols.FilePointersOuterClass.FilePointers;
import io.desertrat.keepsake.protocols.pdfconverter.KeepsakePdfConverterGrpc.AsyncService;
import io.quarkus.grpc.GrpcService;
import io.quarkus.logging.Log;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import io.keepsake.pdf.converter.processors.PdfConversionProcessor;

@GrpcService
public class PdfConverter implements AsyncService {

    private final PdfConversionProcessor pdfConversionProcessor;

    @Inject
    public PdfConverter(PdfConversionProcessor pdfConversionService) {
        this.pdfConversionProcessor = pdfConversionService;
    }

    public Uni<ConvertPdfToJpegResponse> convertToPdf(ConvertPdfToJpegRequest pdfToJpegRequest) {
        try {
            var paths = this.pdfConversionProcessor.process(pdfToJpegRequest);
            var response = ConvertPdfToJpegResponse.newBuilder().setMeta(
                    CommonResponseMetaOuterClass
                            .CommonResponseMeta
                            .newBuilder()
                            .setCorrelationId(pdfToJpegRequest.getCorrelationId())
                            .setMessage("PDF processed")
                            .setUserUuid(pdfToJpegRequest.getUserUuid())
                            .setTimestamp(Timestamp.getDefaultInstance())
                            .build()
            ).setStorageId(pdfToJpegRequest.getStorageId());
            Log.info("Building response for storage id: " + pdfToJpegRequest.getStorageId());
            paths.forEach(path -> {
                var filePathMessage = FilePointers.newBuilder()
                        .setFileFinalLocation(path.getFileFinalLocation())
                        .setFileName(path.getFileName())
                        .setFileMime("image/jpeg")
                        .setPageFileSize(path.getPageFileSize())
                        .setPageNum(path.getPageNum())
                        .setParentImageId(path.getParentImageId())
                        .build();
                response.addFiles(filePathMessage);
            });
            return Uni.createFrom().item(response.build());
        } catch (Exception e) {

            return Uni.createFrom().item(ConvertPdfToJpegResponse.newBuilder().setMeta(
                            CommonResponseMetaOuterClass
                                    .CommonResponseMeta
                                    .newBuilder()
                                    .setCorrelationId(pdfToJpegRequest.getCorrelationId())
                                    .setMessage(e.getMessage())
                                    .setTimestamp(Timestamp.getDefaultInstance())
                                    .build()
                    )
                    .build());
        }


    }


}
