package com.example.lab2jee.API;

import com.example.lab2jee.domain.Book;
import com.example.lab2jee.domain.NewBook;
import com.example.lab2jee.repository.Books;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;

import java.util.List;

@Path("/books")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class BookResource {
    @Inject Books books;

    @GET
    public List<Book> findAll() {
        return books.findAll().toList();
    }

    @GET
    @Path("/{id}")
    public Book find(@PathParam("id") long id) {
        return books.findById(id)
                .orElseThrow(() -> new NotFoundException("Book not found"));
    }

    @POST
    @Transactional
    public Response create(@Valid NewBook input, @Context UriInfo uriInfo) {
        Book saved = books.insert(new Book(input.title(), input.author(), input.isbn()));
        return Response.created(uriInfo.getAbsolutePathBuilder()
                .path(saved.getId().toString()).build()).entity(saved).build();
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public Book update(@PathParam("id") long id, @Valid NewBook input) {
        Book book = books.findById(id)
                .orElseThrow(() -> new NotFoundException("Book not found"));
        book.setTitle(input.title());
        book.setAuthor(input.author());
        book.setIsbn(input.isbn());
        return books.update(book);
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public Response delete(@PathParam("id") long id) {
        if (books.findById(id).isEmpty()) {
            throw new NotFoundException("Book not found");
        }
        books.deleteById(id);
        return Response.noContent().build();
    }
}
