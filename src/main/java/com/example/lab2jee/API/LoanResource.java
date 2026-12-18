package com.example.lab2jee.API;

import com.example.lab2jee.domain.Loan;
import com.example.lab2jee.domain.NewLoan;
import com.example.lab2jee.service.LoanService;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;

@Path("/loans")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class LoanResource {
    @Inject LoanService loanService;

    @POST
    public Response create(@Valid NewLoan input, @Context UriInfo uriInfo) {
        Loan saved = loanService.borrow(input.bookId(), input.memberId());
        return Response.created(uriInfo.getAbsolutePathBuilder()
                .path(saved.getId().toString()).build()).entity(saved).build();
    }

    @POST
    @Path("/{id}/return")
    public Loan returnLoan(@PathParam("id") long id) {
        return loanService.giveBack(id);
    }
}
