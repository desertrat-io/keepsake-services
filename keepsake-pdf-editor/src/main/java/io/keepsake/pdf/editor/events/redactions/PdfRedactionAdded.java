package io.keepsake.pdf.editor.events.redactions;

import com.eventstore.dbclient.EventData;
import com.eventstore.dbclient.EventStoreDBClient;
import com.fasterxml.jackson.core.JsonProcessingException;
import io.desertrat.keepsake.commons.events.Event;
import io.keepsake.pdf.editor.entities.PdfRedactionEntity;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.UUID;
import java.util.concurrent.ExecutionException;

@ApplicationScoped
public class PdfRedactionAdded implements Event<PdfRedactionEntity> {

    private final EventStoreDBClient eventStoreDBClient;

    @ConfigProperty(name = "keepsake.default.stream.name")
    String defaultStreamName;

    @ConfigProperty(name = "keepsake.pdf.redact.add.event.name")
    String eventName;

    @Inject
    public PdfRedactionAdded(EventStoreDBClient eventStoreDBClient) {
        this.eventStoreDBClient = eventStoreDBClient;

    }

    @Override
    public void saveToEventStore(PdfRedactionEntity payload) throws ExecutionException, InterruptedException, JsonProcessingException {
        saveToEventStore(payload, defaultStreamName);
    }

    @Override
    public void saveToEventStore(PdfRedactionEntity payload, String streamName) throws ExecutionException, InterruptedException, JsonProcessingException {
        try {
            var eventData = EventData
                    .builderAsJson(UUID.randomUUID(), PdfRedactionAdded.class.getCanonicalName(), payload.toEventPayload()).build();
            eventStoreDBClient.appendToStream(streamName, eventData).get();
            Log.info("saved to stream: " + streamName);
        } catch (ExecutionException | InterruptedException | JsonProcessingException e) {
            Log.error(e);
            throw e;
        }
    }

    @Override
    public String getEventName() {
        return this.eventName;
    }
}
