package ru.aks.support.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.aks.support.data.SupportTeam;
import ru.aks.support.data.SupportTeamRepository;
import ru.aks.support.data.Ticket;
import ru.aks.support.data.TicketRepository;
import ru.aks.support.data.TicketStatus;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class SupportService {
    private final SupportTeamRepository teams;
    private final TicketRepository tickets;

    public SupportService(SupportTeamRepository teams, TicketRepository tickets) {
        this.teams = teams;
        this.tickets = tickets;
    }

    public List<SupportTeam> listTeams() {
        return teams.findAllByOrderByIdAsc();
    }

    public SupportTeam getTeam(long id) {
        return teams.findById(id)
                .orElseThrow(() -> new SupportException(SupportException.Reason.NOT_FOUND, "Команда не найдена."));
    }

    @Transactional
    public void saveTeam(Long id, String name, String email) {
        String checkedName = requiredText(name, 100, "Название команды");
        String checkedEmail = requiredText(email, 254, "Электронная почта");
        if (!checkedEmail.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new SupportException(SupportException.Reason.INVALID_INPUT, "Введите корректный адрес электронной почты.");
        }
        SupportTeam team = id == null ? new SupportTeam() : getTeam(id);
        team.setName(checkedName);
        team.setEmail(checkedEmail);
        teams.save(team);
    }

    @Transactional
    public void deleteTeam(long id) {
        SupportTeam team = getTeam(id);
        if (tickets.existsByTeam_Id(id)) {
            throw new SupportException(SupportException.Reason.CONFLICT, "Сначала переназначьте или удалите заявки этой команды.");
        }
        teams.delete(team);
    }

    public List<Ticket> listTickets() {
        return tickets.findAllByOrderByIdAsc();
    }

    public Ticket getTicket(long id) {
        return tickets.findById(id)
                .orElseThrow(() -> new SupportException(SupportException.Reason.NOT_FOUND, "Заявка не найдена."));
    }

    @Transactional
    public void saveTicket(Long id, String title, String description, TicketStatus status, long teamId) {
        String checkedTitle = requiredText(title, 150, "Тема заявки");
        String checkedDescription = requiredText(description, 1000, "Описание заявки");
        SupportTeam team = getTeam(teamId);
        Ticket ticket = id == null ? new Ticket() : getTicket(id);
        ticket.setTitle(checkedTitle);
        ticket.setDescription(checkedDescription);
        ticket.setStatus(status);
        ticket.setTeam(team);
        tickets.save(ticket);
    }

    @Transactional
    public void deleteTicket(long id) {
        tickets.delete(getTicket(id));
    }

    private String requiredText(String value, int maxLength, String label) {
        String text = value == null ? "" : value.strip();
        if (text.isEmpty() || text.length() > maxLength) {
            throw new SupportException(SupportException.Reason.INVALID_INPUT, label + " — от 1 до " + maxLength + " символов.");
        }
        return text;
    }
}
