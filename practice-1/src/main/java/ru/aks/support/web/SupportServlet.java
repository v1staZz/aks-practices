package ru.aks.support.web;

import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ru.aks.support.data.TicketStatus;
import ru.aks.support.service.SupportException;
import ru.aks.support.service.SupportService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@WebServlet(urlPatterns = {"/teams", "/tickets"})
public class SupportServlet extends HttpServlet {
    @EJB
    private SupportService service;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        boolean teams = request.getServletPath().equals("/teams");
        try {
            Long id = optionalId(request.getParameter("edit"));
            if (id != null) {
                request.setAttribute("editing", teams ? service.getTeam(id) : service.getTicket(id));
            }
        } catch (SupportException error) {
            showError(request, response, error);
        }
        showPage(request, response, teams);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding(StandardCharsets.UTF_8.name());
        boolean teams = request.getServletPath().equals("/teams");
        try {
            Long id = optionalId(request.getParameter("id"));
            switch (String.valueOf(request.getParameter("operation"))) {
                case "save" -> {
                    if (teams) {
                        service.saveTeam(id, request.getParameter("name"), request.getParameter("email"));
                    } else {
                        service.saveTicket(id, request.getParameter("title"),
                                request.getParameter("description"), status(request.getParameter("status")),
                                requiredId(request.getParameter("teamId")));
                    }
                }
                case "delete" -> {
                    long targetId = requiredId(request.getParameter("id"));
                    if (teams) {
                        service.deleteTeam(targetId);
                    } else {
                        service.deleteTicket(targetId);
                    }
                }
                default -> throw new SupportException(SupportException.Reason.INVALID_INPUT, "Неизвестная операция.");
            }
            response.setStatus(HttpServletResponse.SC_SEE_OTHER);
            response.setHeader("Location", request.getContextPath() + request.getServletPath());
        } catch (SupportException error) {
            showError(request, response, error);
            if ("save".equals(request.getParameter("operation"))) {
                request.setAttribute("saveFailed", true);
            }
            showPage(request, response, teams);
        }
    }

    private void showPage(HttpServletRequest request, HttpServletResponse response, boolean teams)
            throws ServletException, IOException {
        request.setAttribute("teams", service.listTeams());
        if (!teams) {
            request.setAttribute("tickets", service.listTickets());
            request.setAttribute("statuses", TicketStatus.values());
        }
        String view = teams ? "teams.jsp" : "tickets.jsp";
        request.getRequestDispatcher("/WEB-INF/views/" + view).forward(request, response);
    }

    private void showError(HttpServletRequest request, HttpServletResponse response, SupportException error) {
        response.setStatus(switch (error.getReason()) {
            case INVALID_INPUT -> HttpServletResponse.SC_BAD_REQUEST;
            case NOT_FOUND -> HttpServletResponse.SC_NOT_FOUND;
            case CONFLICT -> HttpServletResponse.SC_CONFLICT;
        });
        request.setAttribute("error", error.getMessage());
    }

    private Long optionalId(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return requiredId(value);
    }

    private long requiredId(String value) {
        try {
            long id = Long.parseLong(value);
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException ignored) {
            // Отсутствующий и некорректный идентификаторы обрабатываются одинаково.
        }
        throw new SupportException(SupportException.Reason.INVALID_INPUT, "Выберите запись с корректным идентификатором.");
    }

    private TicketStatus status(String value) {
        try {
            return TicketStatus.valueOf(value == null ? "" : value);
        } catch (IllegalArgumentException error) {
            throw new SupportException(SupportException.Reason.INVALID_INPUT, "Выберите статус из списка.");
        }
    }
}
