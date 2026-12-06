package ru.aks.support.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.ext.MessageBodyWriter;
import jakarta.ws.rs.ext.Provider;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Marshaller;

import javax.xml.XMLConstants;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.TransformerException;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.annotation.Annotation;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;

@Provider
@Produces({MediaType.APPLICATION_XML, MediaType.TEXT_HTML})
public class ApiDocumentWriter implements MessageBodyWriter<ApiModels.Document> {
    private static final String STYLESHEET = "/xsl/support.xsl";
    private static final String ENCODING = StandardCharsets.UTF_8.name();

    @Context
    private HttpServletRequest request;

    private final JAXBContext xmlContext = createContext();

    @Override
    public boolean isWriteable(Class<?> type, Type genericType, Annotation[] annotations, MediaType mediaType) {
        return ApiModels.Document.class.isAssignableFrom(type);
    }

    @Override
    public void writeTo(ApiModels.Document document, Class<?> type, Type genericType, Annotation[] annotations,
                        MediaType mediaType, MultivaluedMap<String, Object> headers, OutputStream output)
            throws IOException {
        boolean html = mediaType.isCompatible(MediaType.TEXT_HTML_TYPE);
        document.contextPath = request.getContextPath();
        document.linkFormat = html ? "html" : "xml";
        try {
            if (html) {
                headers.putSingle(HttpHeaders.CONTENT_TYPE, MediaType.TEXT_HTML + ";charset=UTF-8");
                ByteArrayOutputStream xml = new ByteArrayOutputStream();
                writeXml(document, xml, false);
                transform(xml.toByteArray(), output);
            } else {
                writeXml(document, output, true);
            }
        } catch (JAXBException | XMLStreamException | TransformerException exception) {
            throw new IOException("Не удалось сформировать ответ API.", exception);
        }
    }

    private void writeXml(ApiModels.Document document, OutputStream output, boolean linkStylesheet)
            throws JAXBException, XMLStreamException {
        XMLStreamWriter writer = XMLOutputFactory.newFactory().createXMLStreamWriter(output, ENCODING);
        writer.writeStartDocument(ENCODING, "1.0");
        if (linkStylesheet) {
            writer.writeProcessingInstruction("xml-stylesheet",
                    "type=\"text/xsl\" href=\"" + document.contextPath + STYLESHEET + "\"");
        }
        Marshaller marshaller = xmlContext.createMarshaller();
        marshaller.setProperty(Marshaller.JAXB_FRAGMENT, true);
        marshaller.marshal(document, writer);
        writer.writeEndDocument();
        writer.flush();
    }

    private void transform(byte[] xml, OutputStream output) throws IOException, TransformerException {
        try (InputStream xsl = request.getServletContext().getResourceAsStream(STYLESHEET)) {
            if (xsl == null) {
                throw new IOException("XSLT-шаблон не найден.");
            }
            TransformerFactory factory = TransformerFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
            factory.newTransformer(new StreamSource(xsl)).transform(
                    new StreamSource(new ByteArrayInputStream(xml)), new StreamResult(output));
        }
    }

    private static JAXBContext createContext() {
        try {
            return JAXBContext.newInstance(ApiModels.Team.class, ApiModels.TicketData.class, ApiModels.Teams.class,
                    ApiModels.Tickets.class, ApiModels.Problem.class);
        } catch (JAXBException exception) {
            throw new IllegalStateException("Не удалось настроить JAXB.", exception);
        }
    }
}
