package com.example.lab2jee.API;

import com.example.lab2jee.domain.NewLoan;
import com.example.lab2jee.service.LoanService;
import com.example.lab2jee.service.SimulatedFailure;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

// Rollback demo. Only works when WildFly is started with -Dlibrary.demo=true,
// so it never does anything in a real deployment.
@Path("/demo")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.TEXT_PLAIN)
public class DemoResource {
    @Inject LoanService loanService;

    @POST
    @Path("/borrow-then-fail")
    public Response borrowThenFail(NewLoan input, @QueryParam("checked") boolean checked) {
        if (!Boolean.getBoolean("library.demo")) {
            throw new NotFoundException();
        }
        try {
            loanService.borrowThenFail(input.bookId(), input.memberId(), checked);
            return Response.ok("no failure?").build();
        } catch (SimulatedFailure | IllegalStateException e) {
            return Response.serverError().entity(e.getMessage()).build();
        }
    }
}
