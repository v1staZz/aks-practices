package ru.aks.support.messaging;

import jakarta.ejb.ActivationConfigProperty;
import jakarta.ejb.EJBException;
import jakarta.ejb.MessageDriven;
import jakarta.jms.Message;
import jakarta.jms.MessageListener;
import jakarta.mail.Message.RecipientType;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.nio.charset.StandardCharsets;
import java.util.Properties;

@MessageDriven(activationConfig = {
        @ActivationConfigProperty(propertyName = "destinationLookup", propertyValue = ChangePublisher.TOPIC),
        @ActivationConfigProperty(propertyName = "destinationType", propertyValue = "jakarta.jms.Topic"),
        @ActivationConfigProperty(propertyName = "subscriptionDurability", propertyValue = "Durable"),
        @ActivationConfigProperty(propertyName = "clientId", propertyValue = "aks-ticket-mail"),
        @ActivationConfigProperty(propertyName = "subscriptionName", propertyValue = "ticket-mail")
})
public class TicketMailListener implements MessageListener {
    @Override
    public void onMessage(Message message) {
        ChangeEvent event = ChangeMessages.read(message);
        if (event == null || !event.ticketWasClosed()) {
            return;
        }
        try {
            sendClosedTicket(event);
        } catch (MessagingException exception) {
            throw new EJBException("Не удалось отправить письмо о закрытии заявки.", exception);
        }
    }

    private void sendClosedTicket(ChangeEvent event) throws MessagingException {
        Properties settings = new Properties();
        settings.setProperty("mail.smtp.host", System.getProperty("aks.smtp.host", "127.0.0.1"));
        settings.setProperty("mail.smtp.port", System.getProperty("aks.smtp.port", "1025"));
        settings.setProperty("mail.smtp.connectiontimeout", "5000");
        settings.setProperty("mail.smtp.timeout", "5000");
        settings.setProperty("mail.smtp.writetimeout", "5000");

        MimeMessage email = new MimeMessage(Session.getInstance(settings));
        email.setFrom(new InternetAddress("support@example.test"));
        email.setRecipient(RecipientType.TO, new InternetAddress(event.after().getString("teamEmail"), true));
        email.setSubject("Заявка №" + event.entityId() + " закрыта", StandardCharsets.UTF_8.name());
        email.setText("Заявка «" + event.after().getString("title") + "» переведена в статус CLOSED.",
                StandardCharsets.UTF_8.name());
        Transport.send(email);
    }
}
