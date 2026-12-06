package ru.aks.support.messaging;

import jakarta.annotation.Resource;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.inject.Inject;
import jakarta.jms.JMSConnectionFactory;
import jakarta.jms.JMSContext;
import jakarta.jms.Topic;

@Stateless
@TransactionAttribute(TransactionAttributeType.MANDATORY)
public class ChangePublisher {
    public static final String TOPIC = "jms/SupportEvents";
    public static final String FACTORY = "jms/SupportEventsFactory";

    @Inject
    @JMSConnectionFactory(FACTORY)
    private JMSContext context;

    @Resource(lookup = TOPIC)
    private Topic destination;

    public void publish(ChangeEvent event) {
        context.createProducer().send(destination, event.toJson());
    }
}
