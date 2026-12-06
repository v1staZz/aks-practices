package ru.aks.support.data;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "change_log")
public class ChangeLogEntry {
    @Id
    @Column(name = "event_id", length = 36)
    private String eventId;

    @Column(nullable = false, length = 10)
    private String operation;

    @Column(name = "entity_type", nullable = false, length = 10)
    private String entityType;

    @Column(name = "entity_id", nullable = false)
    private long entityId;

    @Column(nullable = false, columnDefinition = "text")
    private String payload;

    protected ChangeLogEntry() {
    }

    public ChangeLogEntry(String eventId, String operation, String entityType, long entityId, String payload) {
        this.eventId = eventId;
        this.operation = operation;
        this.entityType = entityType;
        this.entityId = entityId;
        this.payload = payload;
    }
}
