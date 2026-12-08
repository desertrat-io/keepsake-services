package io.keepsake.pdf.editor.events.redactions;

import com.eventstore.dbclient.EventStoreDBClient;
import io.desertrat.keepsake.commons.events.Event;
import io.keepsake.pdf.editor.entities.PdfRedactionEntity;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

public class PdfRedactionModified implements Event<PdfRedactionEntity> {

    private final EventStoreDBClient client;

    @ConfigProperty(name = "keepsake.pdf.redact.modified.event.name")
    String eventName;

    @ConfigProperty(name = "keepsake.default.stream.name")
    String streamName;

    @Inject
    public PdfRedactionModified(EventStoreDBClient client) {
        this.client = client;
    }

    @Override
    public void saveToEventStore(PdfRedactionEntity payload) {

    }

    @Override
    public void saveToEventStore(PdfRedactionEntity payload, String streamName) {

    }

    @Override
    public String getEventName() {
        return eventName;
    }
}
