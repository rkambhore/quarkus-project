package com.product.exception;


import io.quarkus.rest.client.reactive.ClientExceptionMapper;
import jakarta.ws.rs.core.Response;

public class UsersServiceExceptionHandler 
{
	@ClientExceptionMapper
    public static RuntimeException toException(Response response) {
        if (response.getStatus() == 500) {
            return new RuntimeException("API failed with server error: " + response.getStatusInfo().getReasonPhrase());
        } else if (response.getStatus() == 404) {
            return new RuntimeException("Resource not found: " + response.getStatusInfo().getReasonPhrase());
        }
        return null; 
    }
}
