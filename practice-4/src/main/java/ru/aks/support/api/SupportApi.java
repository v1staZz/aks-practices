package ru.aks.support.api;

import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import ru.aks.support.service.SupportException;
import ru.aks.support.service.SupportService;

import static jakarta.ws.rs.core.MediaType.APPLICATION_JSON;
import static jakarta.ws.rs.core.MediaType.APPLICATION_XML;
import static jakarta.ws.rs.core.MediaType.TEXT_HTML;

@Path("/")
@RequestScoped
@Consumes({APPLICATION_JSON, APPLICATION_XML})
@Produces({APPLICATION_JSON, APPLICATION_XML, TEXT_HTML + ";qs=0.5"})
public class SupportApi {
    @EJB
    private SupportService service;

    @GET
    @Path("teams")
    public ApiModels.Teams teams() {
        ApiModels.Teams result = new ApiModels.Teams();
        result.teams = service.listTeams().stream().map(ApiModels.Team::from).toList();
        return result;
    }

    @GET
    @Path("teams/{id}")
    public ApiModels.Team team(@PathParam("id") long id) {
        return ApiModels.Team.from(service.getTeam(id));
    }

    @POST
    @Path("teams")
    public Response createTeam(ApiModels.Team data, @Context UriInfo uri) {
        ApiModels.Team created = saveTeam(null, data);
        return Response.created(uri.getAbsolutePathBuilder().path(created.id.toString()).build())
                .entity(created)
                .build();
    }

    @PUT
    @Path("teams/{id}")
    public ApiModels.Team updateTeam(@PathParam("id") long id, ApiModels.Team data) {
        return saveTeam(id, data);
    }

    @DELETE
    @Path("teams/{id}")
    public Response deleteTeam(@PathParam("id") long id) {
        service.deleteTeam(id);
        return Response.noContent().build();
    }

    @GET
    @Path("tickets")
    public ApiModels.Tickets tickets() {
        ApiModels.Tickets result = new ApiModels.Tickets();
        result.tickets = service.listTickets().stream().map(ApiModels.TicketData::from).toList();
        return result;
    }

    @GET
    @Path("tickets/{id}")
    public ApiModels.TicketData ticket(@PathParam("id") long id) {
        return ApiModels.TicketData.from(service.getTicket(id));
    }

    @POST
    @Path("tickets")
    public Response createTicket(ApiModels.TicketData data, @Context UriInfo uri) {
        ApiModels.TicketData created = saveTicket(null, data);
        return Response.created(uri.getAbsolutePathBuilder().path(created.id.toString()).build())
                .entity(created)
                .build();
    }

    @PUT
    @Path("tickets/{id}")
    public ApiModels.TicketData updateTicket(@PathParam("id") long id, ApiModels.TicketData data) {
        return saveTicket(id, data);
    }

    @DELETE
    @Path("tickets/{id}")
    public Response deleteTicket(@PathParam("id") long id) {
        service.deleteTicket(id);
        return Response.noContent().build();
    }

    private ApiModels.Team saveTeam(Long id, ApiModels.Team data) {
        if (data == null) {
            throw new SupportException(SupportException.Reason.INVALID_INPUT, "Передайте данные команды.");
        }
        return ApiModels.Team.from(service.saveTeam(id, data.name, data.email));
    }

    private ApiModels.TicketData saveTicket(Long id, ApiModels.TicketData data) {
        if (data == null || data.teamId == null) {
            throw new SupportException(SupportException.Reason.INVALID_INPUT, "Передайте заявку и идентификатор команды.");
        }
        return ApiModels.TicketData.from(service.saveTicket(
                id, data.title, data.description, data.status, data.teamId));
    }
}
