package ru.aks.support.api;

import jakarta.json.bind.annotation.JsonbTransient;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlTransient;
import ru.aks.support.data.SupportTeam;
import ru.aks.support.data.Ticket;
import ru.aks.support.data.TicketStatus;

import java.util.ArrayList;
import java.util.List;

public final class ApiModels {
    private ApiModels() {
    }

    @XmlTransient
    public abstract static class Document {
        @XmlAttribute
        @JsonbTransient
        public String contextPath;

        @XmlAttribute
        @JsonbTransient
        public String linkFormat;
    }

    @XmlRootElement(name = "team")
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class Team extends Document {
        public Long id;
        public String name;
        public String email;

        static Team from(SupportTeam entity) {
            Team team = new Team();
            team.id = entity.getId();
            team.name = entity.getName();
            team.email = entity.getEmail();
            return team;
        }
    }

    @XmlRootElement(name = "ticket")
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class TicketData extends Document {
        public Long id;
        public String title;
        public String description;
        public TicketStatus status;
        public Long teamId;

        static TicketData from(Ticket entity) {
            TicketData ticket = new TicketData();
            ticket.id = entity.getId();
            ticket.title = entity.getTitle();
            ticket.description = entity.getDescription();
            ticket.status = entity.getStatus();
            ticket.teamId = entity.getTeam().getId();
            return ticket;
        }
    }

    @XmlRootElement(name = "teams")
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class Teams extends Document {
        @XmlElement(name = "team")
        public List<Team> teams = new ArrayList<>();
    }

    @XmlRootElement(name = "tickets")
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class Tickets extends Document {
        @XmlElement(name = "ticket")
        public List<TicketData> tickets = new ArrayList<>();
    }

    @XmlRootElement(name = "error")
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class Problem extends Document {
        public int status;
        public String message;
    }
}
