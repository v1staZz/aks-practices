package ru.aks.support.web;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;
import ru.aks.support.data.SupportTeam;
import ru.aks.support.data.Ticket;
import ru.aks.support.data.TicketStatus;
import ru.aks.support.service.SupportException;
import ru.aks.support.service.SupportService;

@Controller
public class SupportController {
    private final SupportService service;

    public SupportController(SupportService service) {
        this.service = service;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/tickets";
    }

    @GetMapping("/teams")
    public String teams(@RequestParam(required = false) Long edit, Model model) {
        model.addAttribute("teams", service.listTeams());
        model.addAttribute("editing", edit == null ? new SupportTeam() : service.getTeam(edit));
        return "teams";
    }

    @PostMapping("/teams")
    public RedirectView saveTeam(@RequestParam(required = false) Long id, @RequestParam String name,
                                 @RequestParam String email) {
        service.saveTeam(id, name, email);
        return backToList("/teams");
    }

    @PostMapping("/teams/delete")
    public RedirectView deleteTeam(@RequestParam long id) {
        service.deleteTeam(id);
        return backToList("/teams");
    }

    @GetMapping("/tickets")
    public String tickets(@RequestParam(required = false) Long edit, Model model) {
        model.addAttribute("teams", service.listTeams());
        model.addAttribute("tickets", service.listTickets());
        model.addAttribute("statuses", TicketStatus.values());
        model.addAttribute("editing", edit == null ? new Ticket() : service.getTicket(edit));
        return "tickets";
    }

    @PostMapping("/tickets")
    public RedirectView saveTicket(@RequestParam(required = false) Long id, @RequestParam String title,
                                   @RequestParam String description, @RequestParam TicketStatus status,
                                   @RequestParam long teamId) {
        service.saveTicket(id, title, description, status, teamId);
        return backToList("/tickets");
    }

    @PostMapping("/tickets/delete")
    public RedirectView deleteTicket(@RequestParam long id) {
        service.deleteTicket(id);
        return backToList("/tickets");
    }

    @ExceptionHandler(SupportException.class)
    public ModelAndView showError(SupportException exception) {
        HttpStatus status = switch (exception.getReason()) {
            case INVALID_INPUT -> HttpStatus.BAD_REQUEST;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
        };
        ModelAndView page = new ModelAndView("problem");
        page.setStatus(status);
        page.addObject("message", exception.getMessage());
        return page;
    }

    private RedirectView backToList(String path) {
        RedirectView redirect = new RedirectView(path, true);
        redirect.setStatusCode(HttpStatus.SEE_OTHER);
        return redirect;
    }
}
