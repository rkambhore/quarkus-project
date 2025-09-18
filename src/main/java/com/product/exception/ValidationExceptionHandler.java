package com.product.exception;

import java.util.stream.Collectors;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class ValidationExceptionHandler implements ExceptionMapper<ConstraintViolationException> 
{
	@Override
	public Response toResponse(ConstraintViolationException exception) {
		 String errorMessages = exception.getConstraintViolations().stream()
		            .map(ConstraintViolation::getMessage)
		            .collect(Collectors.joining("\", \"", "{\"errors\": [\"", "\"]}"));

		        return Response.status(Response.Status.BAD_REQUEST)
		                .entity(errorMessages)
		                .type("application/json")
		                .build();
	}

}
