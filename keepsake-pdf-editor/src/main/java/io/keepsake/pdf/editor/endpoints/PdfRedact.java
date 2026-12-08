package io.keepsake.pdf.editor.endpoints;

import io.desertrat.keepsake.protocols.pdfeditor.KeepsakePdfEditorGrpc;
import io.desertrat.keepsake.protocols.pdfeditor.PdfRedactionRequest;
import io.desertrat.keepsake.protocols.pdfeditor.PdfRedactionResponse;
import io.grpc.stub.StreamObserver;
import io.keepsake.pdf.editor.processors.PdfRedaction;
import io.quarkus.grpc.GrpcService;
import io.quarkus.logging.Log;
import jakarta.inject.Inject;


@GrpcService
public class PdfRedact extends KeepsakePdfEditorGrpc.KeepsakePdfEditorImplBase {

    private final PdfRedaction pdfRedaction;

    @Inject
    public PdfRedact(PdfRedaction pdfRedaction) {
        this.pdfRedaction = pdfRedaction;
    }

    @Override
    public void redactPdf(PdfRedactionRequest request, StreamObserver<PdfRedactionResponse> responseObserver) {
        // need to convert the request into just the needed data points
        try {
            var finalEntity = pdfRedaction.process(request);
            responseObserver.onNext(finalEntity);
            responseObserver.onCompleted();
        } catch (Exception e) {
            Log.error(e);
            responseObserver.onError(e);
        }

    }
}
