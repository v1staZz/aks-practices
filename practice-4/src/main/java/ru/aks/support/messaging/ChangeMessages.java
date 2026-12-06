package ru.aks.support.messaging;

import jakarta.ejb.EJBException;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;

import java.util.Objects;
import java.util.logging.Logger;

final class ChangeMessages {
    private static final Logger LOG = Logger.getLogger(ChangeMessages.class.getName());

    private ChangeMessages() {
    }

    static ChangeEvent read(Message message) {
        if (!(message instanceof TextMessage text)) {
            LOG.warning("Ожидалось текстовое сообщение об изменении.");
            return null;
        }
        try {
            return ChangeEvent.fromJson(Objects.requireNonNullElse(text.getText(), ""));
        } catch (IllegalArgumentException exception) {
            LOG.warning("Сообщение JMS пропущено: " + exception.getMessage());
            return null;
        } catch (JMSException exception) {
            throw new EJBException("Не удалось прочитать сообщение JMS.", exception);
        }
    }
}
