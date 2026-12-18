package com.example.lab2jee.API;

import jakarta.data.exceptions.OptimisticLockingFailureException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

// Jakarta Data wraps the JPA OptimisticLockException into this one
@Provider
public class OptimisticLockMapper implements ExceptionMapper<OptimisticLockingFailureException> {
    @Override
    public Response toResponse(OptimisticLockingFailureException e) {
        return Response.status(409).type(MediaType.TEXT_PLAIN)
                .entity("Somebody else changed this book at the same time, try again").build();
    }
}
