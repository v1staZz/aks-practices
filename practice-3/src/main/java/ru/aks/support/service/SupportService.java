package ru.aks.support.service;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ru.aks.support.data.SupportTeam;
import ru.aks.support.data.Ticket;
import ru.aks.support.data.TicketStatus;

import java.util.List;

@Stateless
public class SupportService {
    @PersistenceContext(unitName = "SupportPU")
    private EntityManager em;

    public List<SupportTeam> listTeams() {
        return em.createQuery("SELECT t FROM SupportTeam t ORDER BY t.id", SupportTeam.class)
                .getResultList();
    }

    public SupportTeam getTeam(long id) {
        return find(SupportTeam.class, id, "Команда не найдена.");
    }

    public SupportTeam saveTeam(Long id, String name, String email) {
        String checkedName = requiredText(name, 100, "Название команды");
        String checkedEmail = requiredText(email, 254, "Электронная почта");
        if (!checkedEmail.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new SupportException(SupportException.Reason.INVALID_INPUT, "Введите корректный адрес электронной почты.");
        }
        SupportTeam team = id == null ? new SupportTeam() : getTeam(id);
        team.setName(checkedName);
        team.setEmail(checkedEmail);
        if (id == null) {
            em.persist(team);
        }
        return team;
    }

    public void deleteTeam(long id) {
        SupportTeam team = getTeam(id);
        long ticketCount = em.createQuery(
                        "SELECT COUNT(t) FROM Ticket t WHERE t.team.id = :id", Long.class)
                .setParameter("id", id)
                .getSingleResult();
        if (ticketCount > 0) {
            throw new SupportException(SupportException.Reason.CONFLICT, "Сначала переназначьте или удалите заявки этой команды.");
        }
        em.remove(team);
    }

    public List<Ticket> listTickets() {
        return em.createQuery("SELECT t FROM Ticket t JOIN FETCH t.team ORDER BY t.id", Ticket.class)
                .getResultList();
    }

    public Ticket getTicket(long id) {
        return find(Ticket.class, id, "Заявка не найдена.");
    }

    public Ticket saveTicket(Long id, String title, String description, TicketStatus status, long teamId) {
        String checkedTitle = requiredText(title, 150, "Тема заявки");
        String checkedDescription = requiredText(description, 1000, "Описание заявки");
        if (status == null) {
            throw new SupportException(SupportException.Reason.INVALID_INPUT, "Выберите статус заявки.");
        }
        SupportTeam team = getTeam(teamId);
        Ticket ticket = id == null ? new Ticket() : getTicket(id);
        ticket.setTitle(checkedTitle);
        ticket.setDescription(checkedDescription);
        ticket.setStatus(status);
        ticket.setTeam(team);
        if (id == null) {
            em.persist(ticket);
        }
        return ticket;
    }

    public void deleteTicket(long id) {
        em.remove(getTicket(id));
    }

    private <T> T find(Class<T> type, long id, String missingMessage) {
        T entity = em.find(type, id);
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
