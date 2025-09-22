package com.product.service;

import java.util.Collections;
import java.util.List;

import org.eclipse.microprofile.rest.client.inject.RestClient;

import com.product.api.UserServiceAPI;
import com.product.model.User;

import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/users")
public class UserService 
{
	@Inject
	@RestClient
	UserServiceAPI userServiceAPI;
	
	
	@GET
	@Path("/all")
	@Produces(MediaType.APPLICATION_JSON)
	public Uni<List<User>> fetchUsers() 
	{
		return userServiceAPI.getUsers()
                .onItem().ifNotNull().transform(users -> users)
                .onFailure().recoverWithItem(Collections.emptyList());
	}
}
