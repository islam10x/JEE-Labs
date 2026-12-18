package com.example.lab2jee.API;

import com.example.lab2jee.domain.Member;
import com.example.lab2jee.domain.NewMember;
import com.example.lab2jee.repository.Members;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;

import java.util.List;

@Path("/members")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class MemberResource {
    @Inject Members members;

    @GET
    public List<Member> findAll() {
        return members.findAll().toList();
    }

    @POST
    @Transactional
    public Response create(@Valid NewMember input, @Context UriInfo uriInfo) {
        if (members.findByEmail(input.email()).isPresent()) {
            throw new WebApplicationException("A member with this email already exists", 409);
        }
        Member saved = members.insert(new Member(input.name(), input.email()));
        return Response.created(uriInfo.getAbsolutePathBuilder()
                .path(saved.getId().toString()).build()).entity(saved).build();
    }
}
