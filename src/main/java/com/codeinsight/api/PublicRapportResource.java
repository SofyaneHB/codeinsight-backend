package com.codeinsight.api;

import com.codeinsight.dao.AnalyseDao;
import com.codeinsight.service.RapportService;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.io.ByteArrayOutputStream;
import java.util.logging.Level;
import java.util.logging.Logger;

@Path("/public/rapports")
@Produces(MediaType.APPLICATION_JSON)
public class PublicRapportResource {
    private static final Logger LOGGER = Logger.getLogger(PublicRapportResource.class.getName());

    @Inject private AnalyseDao analyseDao;
    @Inject private RapportService rapportService;

    @GET
    @Path("/{token}")
    @Produces("application/pdf")
    public Response pdf(@PathParam("token") String token) {
        if (token == null || !token.matches("[0-9a-f]{64}")) {
            return notFound();
        }

        var analyse = analyseDao.findByShareToken(token);
        if (analyse.isEmpty()) return notFound();

        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            rapportService.genererPdf(analyse.get(), out);
            return Response.ok(out.toByteArray())
                    .type("application/pdf")
                    .header("Content-Disposition", "inline; filename=\"codeinsight-analyse-"
                            + analyse.get().getId() + ".pdf\"")
                    .header("Cache-Control", "no-store")
                    .build();
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Unable to generate shared PDF report", e);
            return Response.serverError()
                    .type(MediaType.TEXT_PLAIN)
                    .entity("Unable to generate PDF")
                    .build();
        }
    }

    private static Response notFound() {
        return Response.status(Response.Status.NOT_FOUND)
                .type(MediaType.TEXT_PLAIN)
                .entity("Shared report not found")
                .build();
    }
}
