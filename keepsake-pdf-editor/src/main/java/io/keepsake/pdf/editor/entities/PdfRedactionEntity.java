package io.keepsake.pdf.editor.entities;

import com.fasterxml.jackson.core.JsonProcessingException;
import io.desertrat.keepsake.commons.entities.PayloadEntity;
import io.desertrat.keepsake.protocols.pdfeditor.PdfRedactionRequest;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class PdfRedactionEntity extends PayloadEntity {

    private String userId;
    private String storageId;
    private List<RedactionRectangleEntity> redactions = new ArrayList<>();

    public PdfRedactionEntity(PdfRedactionRequest request) {
        request.getRectanglesList()
                .forEach(rectangle -> redactions.add(new RedactionRectangleEntity(
                        rectangle.getXPos(),
                        rectangle.getYPos(),
                        rectangle.getRectangleLength(),
                        rectangle.getRectangleWidth(),
                        rectangle.getPageNum(),
                        rectangle.getRectangleFillColor(),
                        rectangle.getRectangleAlpha()
                )));
    }

    @Override
    public byte[] toEventPayload() throws JsonProcessingException {
        return jsonMapper.writeValueAsBytes(this);
    }
}
