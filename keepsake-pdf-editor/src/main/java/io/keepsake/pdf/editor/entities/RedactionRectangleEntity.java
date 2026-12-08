package io.keepsake.pdf.editor.entities;

import com.fasterxml.jackson.core.JsonProcessingException;
import io.desertrat.keepsake.commons.entities.PayloadEntity;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class RedactionRectangleEntity extends PayloadEntity {

    private int xPos;
    private int yPos;
    private int rectangleLength;
    private int rectangleWidth;
    private int pageNum;
    private float rectangleFillColor; // hex representations
    private float rectangleAlpha;


    @Override
    public byte[] toEventPayload() throws JsonProcessingException {
        return jsonMapper.writeValueAsBytes(this);
    }
}
