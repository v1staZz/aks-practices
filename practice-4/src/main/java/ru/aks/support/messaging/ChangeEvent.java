package ru.aks.support.messaging;

import jakarta.json.Json;
import jakarta.json.JsonException;
import jakarta.json.JsonNumber;
import jakarta.json.JsonObject;
import jakarta.json.JsonObjectBuilder;
import jakarta.json.JsonReader;
import jakarta.json.JsonValue;
import ru.aks.support.data.SupportTeam;
import ru.aks.support.data.Ticket;
import ru.aks.support.data.TicketStatus;

import java.io.StringReader;
import java.util.UUID;

public record ChangeEvent(UUID eventId, Operation operation, EntityType entityType,
                          long entityId, JsonObject before, JsonObject after) {
    public enum Operation {
        CREATE, UPDATE, DELETE
    }

    public enum EntityType {
        TEAM, TICKET
    }

    public static ChangeEvent forChange(EntityType type, long id, JsonObject before, JsonObject after) {
        Operation action = before == null ? Operation.CREATE : after == null ? Operation.DELETE : Operation.UPDATE;
        return new ChangeEvent(UUID.randomUUID(), action, type, id, before, after);
    }

    public static JsonObject snapshot(SupportTeam team) {
        return Json.createObjectBuilder()
                .add("id", team.getId())
                .add("name", team.getName())
                .add("email", team.getEmail())
                .build();
    }

    public static JsonObject snapshot(Ticket ticket) {
        return Json.createObjectBuilder()
                .add("id", ticket.getId())
                .add("title", ticket.getTitle())
                .add("description", ticket.getDescription())
                .add("status", ticket.getStatus().name())
                .add("teamId", ticket.getTeam().getId())
                .add("teamEmail", ticket.getTeam().getEmail())
                .build();
    }

    public String toJson() {
        JsonObjectBuilder event = Json.createObjectBuilder()
                .add("eventId", eventId.toString())
                .add("operation", operation.name())
                .add("entityType", entityType.name())
                .add("entityId", entityId)
                .add("before", before == null ? JsonValue.NULL : before)
                .add("after", after == null ? JsonValue.NULL : after);
        return event.build().toString();
    }

    public static ChangeEvent fromJson(String body) {
        try (JsonReader reader = Json.createReader(new StringReader(body))) {
            JsonObject data = reader.readObject();
            ChangeEvent event = new ChangeEvent(
                    UUID.fromString(data.getString("eventId")),
                    Operation.valueOf(data.getString("operation")),
                    EntityType.valueOf(data.getString("entityType")),
                    readId(data, "entityId"),
                    readSnapshot(data, "before"),
                    readSnapshot(data, "after"));
            event.checkSnapshots();
            return event;
        } catch (JsonException | ClassCastException | NullPointerException | ArithmeticException exception) {
            throw new IllegalArgumentException("Неверная структура события JMS.", exception);
        }
    }

    public boolean ticketWasClosed() {
        return operation == Operation.UPDATE
                && entityType == EntityType.TICKET
                && !TicketStatus.CLOSED.name().equals(before.getString("status"))
                && TicketStatus.CLOSED.name().equals(after.getString("status"));
    }

    private void checkSnapshots() {
        boolean valid = switch (operation) {
            case CREATE -> before == null && after != null;
            case UPDATE -> before != null && after != null;
            case DELETE -> before != null && after == null;
        };
        if (!valid) {
            throw new IllegalArgumentException("Снимки должны соответствовать операции.");
        }
        checkSnapshot(before);
        checkSnapshot(after);
    }

    private void checkSnapshot(JsonObject snapshot) {
        if (snapshot == null) {
            return;
        }
        if (readId(snapshot, "id") != entityId) {
            throw new IllegalArgumentException("Идентификаторы сущности в сообщении различаются.");
        }
        if (entityType == EntityType.TEAM) {
            readText(snapshot, "name");
            readText(snapshot, "email");
        } else {
            readText(snapshot, "title");
            readText(snapshot, "description");
            TicketStatus.valueOf(snapshot.getString("status"));
            readId(snapshot, "teamId");
            readText(snapshot, "teamEmail");
        }
    }

    private static JsonObject readSnapshot(JsonObject event, String key) {
        JsonValue value = event.get(key);
        if (value == JsonValue.NULL) {
            return null;
        }
        if (value instanceof JsonObject snapshot) {
            return snapshot;
        }
        throw new IllegalArgumentException("Ожидается объект или null в поле " + key + ".");
    }

    private static long readId(JsonObject data, String key) {
        JsonNumber value = data.getJsonNumber(key);
        long id = value.longValueExact();
        if (id <= 0) {
            throw new IllegalArgumentException("Некорректный идентификатор в поле " + key + ".");
        }
        return id;
    }

    private static void readText(JsonObject data, String key) {
        if (data.getString(key).isBlank()) {
            throw new IllegalArgumentException("Пустое поле " + key + ".");
        }
    }
}
