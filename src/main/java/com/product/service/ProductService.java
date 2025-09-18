package com.product.service;

import java.net.URI;
import java.util.function.Function;
import java.util.function.Predicate;

import com.product.model.Product;

import io.quarkus.hibernate.reactive.panache.Panache;
import io.smallrye.mutiny.Uni;
import jakarta.persistence.PersistenceException;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;

@Path("/products")
public class ProductService {

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public String hello() {
        return "Hello from Quarkus REST for Products";
    }
    
    @GET
    @Path("/{productId}")
    @Produces(MediaType.APPLICATION_JSON)
    public Uni<Response> getProductById(@PathParam("productId") Long productId) 
    {
//		return Product.findById(productId).map(product -> product != null ? Response.ok(product).build()
//				: Response.status(Response.Status.NOT_FOUND).build());
    	return Panache.withTransaction(() ->
        Product.findById(productId)
            .map(product -> product != null ? Response.ok(product).build()
                    : Response.status(Response.Status.NOT_FOUND)
                        .entity("{\"error\": \"Product with ID " + productId + " not found\"}")
                        .type(MediaType.APPLICATION_JSON).build())
            .onFailure(PersistenceException.class)
            .recoverWithItem(e ->
                Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\": \"Failed to retrieve product: " + e.getMessage() + "\"}")
                    .type(MediaType.APPLICATION_JSON).build()
            )
            .onFailure()
            .recoverWithItem(e ->
                Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\": \"Unexpected error during retrieval: " + e.getMessage() + "\"}")
                    .type(MediaType.APPLICATION_JSON).build()
            )
    );
    }
    
    @GET
    @Path("/all")
    @Produces(MediaType.APPLICATION_JSON)
    public Uni<Response> getAllProducts(@Context HttpHeaders headers) 
    {
//    	boolean sortAsc = Boolean.parseBoolean(headers.getHeaderString("sortByPriceAsc"));
//    	String orderBy = sortAsc ? "ORDER BY p.price asc" : "ORDER BY p.price desc";
//        return Panache.withTransaction(() ->
//            Panache.getSession()
//                .chain(session -> session.createQuery("SELECT p FROM Product p " + orderBy, Product.class)
//                    .getResultList())
//                .map(products -> Response.ok(products).build())
//        );
    	String sortHeader = headers.getHeaderString("sortByPriceAsc");
        boolean sortAsc;
        if (sortHeader == null || (!sortHeader.equalsIgnoreCase("true") && !sortHeader.equalsIgnoreCase("false"))) {
            return Uni.createFrom().item(
                Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\": \"Invalid sortByPriceAsc header value. Use 'true' or 'false'\"}")
                    .type(MediaType.APPLICATION_JSON)
                    .build()
            );
        }
        try {
            sortAsc = Boolean.parseBoolean(sortHeader);
        } catch (Exception e) {
            return Uni.createFrom().item(
                Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\": \"Invalid sortByPriceAsc header value\"}")
                    .type(MediaType.APPLICATION_JSON).build()
            );
        }
        String orderBy = sortAsc ? "ORDER BY p.price asc" : "ORDER BY p.price desc";
        return Panache.withTransaction(() ->
            Panache.getSession()
                .chain(session -> session.createQuery("SELECT p FROM Product p " + orderBy, Product.class)
                    .getResultList())
                .map(products -> Response.ok(products).build())
                .onFailure(PersistenceException.class)
                .recoverWithItem(e ->
                    Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                        .entity("{\"error\": \"Failed to retrieve products: " + e.getMessage() + "\"}")
                        .type(MediaType.APPLICATION_JSON).build()
                )
                .onFailure()
                .recoverWithItem(e ->
                    Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                        .entity("{\"error\": \"Unexpected error during retrieval: " + e.getMessage() + "\"}")
                        .type(MediaType.APPLICATION_JSON).build()
                )
        );
	}
    
//    @POST
//    @Path("/create")
//    @Consumes(MediaType.APPLICATION_JSON)
//    @Produces(MediaType.APPLICATION_JSON)
//    public Uni<Response> createProduct(@Valid Product product) 
//    {
//    	return Panache.withTransaction(() ->
//        Uni.createFrom().item(product)
//            .call(p -> p.persist())
//            .call(p -> Panache.getSession().chain(session->session.flush()))
////            .map(p -> Response.created(URI.create("/products/create/" + p.getProductId())).build())
////            .map(p -> Response.ok(URI.create("/products/create/" + p.getProductId())).build())
//            .map(p -> Response.ok(p).build())
//         );
//	}
 
    
    @POST
    @Path("/create")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Uni<Response> createProduct(@Valid Product product) {
    	return Panache.withTransaction(() ->
        Uni.createFrom().item(product)
            .call(p -> p.persist())
            .call(p -> Panache.getSession().chain(session -> session.flush()))
            .map(p -> Response.ok(p).build())
            .onFailure(PersistenceException.class)
            .recoverWithItem(e -> 
                Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\": \"Failed to persist product: " + e.getMessage() + "\"}")
                    .type(MediaType.APPLICATION_JSON).build()
            )
            .onFailure()
            .recoverWithItem(e -> 
                Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\": \"Unexpected error: " + e.getMessage() + "\"}")
                    .type(MediaType.APPLICATION_JSON).build()
            )
    );
    }
    
    @PUT
    @Path("/update/{productId}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Uni<Response> updateProduct(@PathParam("productId") Long productId, @Valid Product updateProduct) 
    {
//    	return Panache.withTransaction(() ->
//        Product.findById(productId)
//            .chain(product -> {
//                if (product == null) {
//                    return Uni.createFrom().item(Response.status(Response.Status.NOT_FOUND).build());
//                }
//                Product existingProduct = (Product) product;
//                existingProduct.setName(updateProduct.getName());
//                existingProduct.setDescription(updateProduct.getDescription());
//                existingProduct.setPrice(updateProduct.getPrice());
//                existingProduct.setQuantity(updateProduct.getQuantity());
//                return existingProduct.persist()
//                    .call(p -> Panache.getSession().chain(session -> session.flush()))
////                    .map(p -> Response.noContent().build());
//                    .map(p -> Response.ok(p).build());
//            })
//    	);
    	return Panache.withTransaction(() ->
        Product.findById(productId)
            .chain(product -> {
                if (product == null) {
                    return Uni.createFrom().item(Response.status(Response.Status.NOT_FOUND)
                        .entity("{\"error\": \"Product with ID " + productId + " not found\"}")
                        .type(MediaType.APPLICATION_JSON).build());
                }
                Product existingProduct = (Product) product;
                existingProduct.setName(updateProduct.getName());
                existingProduct.setDescription(updateProduct.getDescription());
                existingProduct.setPrice(updateProduct.getPrice());
                existingProduct.setQuantity(updateProduct.getQuantity());
                return existingProduct.persist()
                    .call(p -> Panache.getSession().chain(session -> session.flush()))
                    .map(p -> Response.ok(p).build());
            })
            .onFailure(PersistenceException.class)
            .recoverWithItem(e -> 
                Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\": \"Failed to update product: " + e.getMessage() + "\"}")
                    .type(MediaType.APPLICATION_JSON).build()
            )
            .onFailure()
            .recoverWithItem(e -> 
                Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\": \"Unexpected error during update: " + e.getMessage() + "\"}")
                    .type(MediaType.APPLICATION_JSON).build()
            )
    );
	}
    
    @DELETE
    @Path("/delete/{productId}")
    public Uni<Response> deleteProduct(@PathParam("productId") Long productId) 
    {
//		return Panache.withTransaction(() -> Product.deleteById(productId)
//				.map(deleted -> deleted ? Response.noContent().build() : Response.status(Status.NOT_FOUND).build()));
    	return Panache.withTransaction(() ->
        Product.deleteById(productId)
            .map(deleted -> deleted ? Response.noContent().build()
                    : Response.status(Status.NOT_FOUND)
                        .entity("{\"error\": \"Product with ID " + productId + " not found\"}")
                        .type("application/json").build())
            .onFailure(PersistenceException.class)
            .recoverWithItem(e ->
                Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\": \"Failed to delete product: " + e.getMessage() + "\"}")
                    .type("application/json").build()
            )
            .onFailure()
            .recoverWithItem(e ->
                Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\": \"Unexpected error during deletion: " + e.getMessage() + "\"}")
                    .type("application/json").build()
            )
    );
	}
}
