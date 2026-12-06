package ru.aks.support.service;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.json.JsonObject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import ru.aks.support.data.SupportTeam;
import ru.aks.support.data.Ticket;
import ru.aks.support.data.TicketStatus;
import ru.aks.support.messaging.ChangeEvent;
import ru.aks.support.messaging.ChangePublisher;

import java.util.List;

@Stateless
public class SupportService {
    @PersistenceContext(unitName = "SupportPU")
    private EntityManager em;

    @EJB
    private ChangePublisher publisher;

    public List<SupportTeam> listTeams() {
        return em.createQuery("SELECT t FROM SupportTeam t ORDER BY t.id", SupportTeam.class)
                .getResultList();
    }

    public SupportTeam getTeam(long id) {
        return find(SupportTeam.class, id, LockModeType.NONE, "Команда не найдена.");
    }

    public SupportTeam saveTeam(Long id, String name, String email) {
        String checkedName = requiredText(name, 100, "Название команды");
        String checkedEmail = requiredText(email, 254, "Электронная почта");
        if (!checkedEmail.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new SupportException(SupportException.Reason.INVALID_INPUT, "Введите корректный адрес электронной почты.");
        }
        SupportTeam team = id == null ? new SupportTeam() : lockTeam(id);
        JsonObject before = id == null ? null : ChangeEvent.snapshot(team);
        team.setName(checkedName);
        team.setEmail(checkedEmail);
        if (id == null) {
            em.persist(team);
        }
        em.flush();
        publishChange(ChangeEvent.EntityType.TEAM, team.getId(), before, ChangeEvent.snapshot(team));
        return team;
    }

    public void deleteTeam(long id) {
        SupportTeam team = lockTeam(id);
        long ticketCount = em.createQuery(
                        "SELECT COUNT(t) FROM Ticket t WHERE t.team.id = :id", Long.class)
                .setParameter("id", id)
                .getSingleResult();
        if (ticketCount > 0) {
            throw new SupportException(SupportException.Reason.CONFLICT, "Сначала переназначьте или удалите заявки этой команды.");
        }
        JsonObject before = ChangeEvent.snapshot(team);
        em.remove(team);
        em.flush();
        publishChange(ChangeEvent.EntityType.TEAM, id, before, null);
    }

    public List<Ticket> listTickets() {
        return em.createQuery("SELECT t FROM Ticket t JOIN FETCH t.team ORDER BY t.id", Ticket.class)
                .getResultList();
    }

    public Ticket getTicket(long id) {
        return find(Ticket.class, id, LockModeType.NONE, "Заявка не найдена.");
    }

    public Ticket saveTicket(Long id, String title, String description, TicketStatus status, long teamId) {
        String checkedTitle = requiredText(title, 150, "Тема заявки");
        String checkedDescription = requiredText(description, 1000, "Описание заявки");
        if (status == null) {
            throw new SupportException(SupportException.Reason.INVALID_INPUT, "Выберите статус заявки.");
        }
        SupportTeam team = getTeam(teamId);
        Ticket ticket = id == null ? new Ticket() : lockTicket(id);
        JsonObject before = id == null ? null : ChangeEvent.snapshot(ticket);
        ticket.setTitle(checkedTitle);
        ticket.setDescription(checkedDescription);
        ticket.setStatus(status);
        ticket.setTeam(team);
        if (id == null) {
            em.persist(ticket);
        }
        em.flush();
        publishChange(ChangeEvent.EntityType.TICKET, ticket.getId(), before, ChangeEvent.snapshot(ticket));
        return ticket;
    }

    public void deleteTicket(long id) {
        Ticket ticket = lockTicket(id);
        JsonObject before = ChangeEvent.snapshot(ticket);
        em.remove(ticket);
        em.flush();
        publishChange(ChangeEvent.EntityType.TICKET, id, before, null);
    }

    private SupportTeam lockTeam(long id) {
        return find(SupportTeam.class, id, LockModeType.PESSIMISTIC_WRITE, "Команда не найдена.");
    }

    private Ticket lockTicket(long id) {
        return find(Ticket.class, id, LockModeType.PESSIMISTIC_WRITE, "Заявка не найдена.");
    }

    private void publishChange(ChangeEvent.EntityType type, long id, JsonObject before, JsonObject after) {
        if (before == null || !before.equals(after)) {
            publisher.publish(ChangeEvent.forChange(type, id, before, after));
        }
    }

    private <T> T find(Class<T> type, long id, LockModeType lock, String missingMessage) {
        T entity = em.find(type, id, lock);
        if (entity == null) {
            throw new SupportException(SupportException.Reason.NOT_FOUND, missingMessage);
        }
        return entity;
    }

    private String requiredText(String value, int maxLength, String label) {
        String text = value == null ? "" : value.strip();
        if (text.isEmpty() || text.length() > maxLength) {
            throw new SupportException(SupportException.Reason.INVALID_INPUT, label + " — от 1 до " + maxLength + " символов.");
        }
        return text;
    }
}
