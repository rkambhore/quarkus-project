package com.product.api;

import java.util.List;

import org.eclipse.microprofile.rest.client.annotation.RegisterProvider;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import com.product.exception.UsersServiceExceptionHandler;
import com.product.model.User;

import io.smallrye.mutiny.Uni;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@RegisterRestClient(configKey = "users-api")
@RegisterProvider(UsersServiceExceptionHandler.class)
public interface UserServiceAPI 
{
	@GET
	@Path("/users")
	@Produces(MediaType.APPLICATION_JSON)
	Uni<List<User>> getUsers();
}
