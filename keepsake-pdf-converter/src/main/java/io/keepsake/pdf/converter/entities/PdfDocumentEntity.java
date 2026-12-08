package io.keepsake.pdf.converter.entities;

import com.fasterxml.jackson.core.JsonProcessingException;
import io.desertrat.keepsake.commons.entities.PayloadEntity;


public class PdfDocumentEntity extends PayloadEntity {

    private String fileKey;
    private String fileName;
    private int numPages;
    private String userId;

    public PdfDocumentEntity() {
    }

    public PdfDocumentEntity(String fileKey, String fileName, int numPages, String userId) {
        this.fileKey = fileKey;
        this.fileName = fileName;
        this.numPages = numPages;
    }

    public String getFileKey() {
        return fileKey;
    }

    public void setFileKey(String fileKey) {
        this.fileKey = fileKey;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public int getNumPages() {
        return numPages;
    }

    public void setNumPages(int numPages) {
        this.numPages = numPages;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }


    public byte[] toEventPayload() throws JsonProcessingException {
        return null;
    }
}
