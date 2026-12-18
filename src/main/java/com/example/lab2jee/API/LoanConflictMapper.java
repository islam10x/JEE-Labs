package com.example.lab2jee.API;

import com.example.lab2jee.service.LoanConflictException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class LoanConflictMapper implements ExceptionMapper<LoanConflictException> {
    @Override
    public Response toResponse(LoanConflictException e) {
        return Response.status(409).type(MediaType.TEXT_PLAIN).entity(e.getMessage()).build();
    }
}
