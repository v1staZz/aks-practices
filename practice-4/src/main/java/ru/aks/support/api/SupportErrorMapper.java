package ru.aks.support.api;

import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Request;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Variant;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import ru.aks.support.service.SupportException;

import java.util.List;

@Provider
public class SupportErrorMapper implements ExceptionMapper<SupportException> {
    private static final List<Variant> FORMATS = Variant.mediaTypes(
            MediaType.APPLICATION_JSON_TYPE, MediaType.APPLICATION_XML_TYPE, MediaType.TEXT_HTML_TYPE).build();

    @Context
    private Request request;

    @Override
    public Response toResponse(SupportException exception) {
        ApiModels.Problem error = new ApiModels.Problem();
        error.status = switch (exception.getReason()) {
            case INVALID_INPUT -> 400;
            case NOT_FOUND -> 404;
            case CONFLICT -> 409;
        };
        error.message = exception.getMessage();
        Variant chosen = request.selectVariant(FORMATS);
        MediaType type = chosen == null ? MediaType.APPLICATION_JSON_TYPE : chosen.getMediaType();
        return Response.status(error.status).type(type).entity(error).build();
    }
}
