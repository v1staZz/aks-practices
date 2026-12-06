package ru.aks.support.messaging;

import jakarta.ejb.ActivationConfigProperty;
import jakarta.ejb.MessageDriven;
import jakarta.jms.Message;
import jakarta.jms.MessageListener;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ru.aks.support.data.ChangeLogEntry;

@MessageDriven(activationConfig = {
        @ActivationConfigProperty(propertyName = "destinationLookup", propertyValue = ChangePublisher.TOPIC),
        @ActivationConfigProperty(propertyName = "destinationType", propertyValue = "jakarta.jms.Topic"),
        @ActivationConfigProperty(propertyName = "subscriptionDurability", propertyValue = "Durable"),
        @ActivationConfigProperty(propertyName = "clientId", propertyValue = "aks-change-log"),
        @ActivationConfigProperty(propertyName = "subscriptionName", propertyValue = "change-log")
})
public class ChangeLogListener implements MessageListener {
    @PersistenceContext(unitName = "SupportPU")
    private EntityManager em;

    @Override
    public void onMessage(Message message) {
        ChangeEvent event = ChangeMessages.read(message);
        if (event == null) {
            return;
        }
        String id = event.eventId().toString();
        if (em.find(ChangeLogEntry.class, id) == null) {
            em.persist(new ChangeLogEntry(id, event.operation().name(), event.entityType().name(),
                    event.entityId(), event.toJson()));
        }
    }
}
