package com.product.service;

import io.quarkus.test.TestReactiveTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.vertx.UniAsserter;
import io.restassured.http.ContentType;
import io.smallrye.mutiny.Uni;

import org.junit.jupiter.api.Test;


import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.hasItems;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.Matchers.hasSize;

@QuarkusTest
class ProductServiceTest 
{

	@Test
    void testHelloEndpoint() 
	{
        given()
          .when().get("/products")
          .then()
             .statusCode(200)
             .body(is("Hello from Quarkus REST for Products"));
    }

	@Test
    @TestReactiveTransaction
    public void testGetProductByIdSuccess(UniAsserter asserter) {
		 // Use JSON without productId if it's auto-generated
        String productJson = """
            {
                "name": "Test Product",
                "description": "Test Description",
                "price": 10.0,
                "quantity": 5
            }
            """;

        // Create the product and get the productId
        asserter.assertThat(
            () -> Uni.createFrom().item(
                given()
                    .contentType(ContentType.JSON)
                    .body(productJson)
                    .post("/products/create")
                    .then()
            ),
            response -> {
                response.statusCode(200)
                        .contentType(ContentType.JSON)
                        .body("name", is("Test Product"))
                        .body("description", is("Test Description"))
                        .body("price", is(10.0f))
                        .body("quantity", is(5));
                // Extract the auto-generated productId
                int productId = response.extract().path("productId");
                System.out.println("Created productId: " + productId);

                // Use the same asserter to test the get request
                asserter.assertThat(
                    () -> Uni.createFrom().item(
                        given()
                            .when().get("/products/" + productId)
                            .then()
                    ),
                    getResponse -> {
                        getResponse.statusCode(200)
                                .contentType(ContentType.JSON)
                                .body("name", is("Test Product"))
                                .body("description", is("Test Description"))
                                .body("price", is(10.0f))
                                .body("quantity", is(5));
                    }
                );
            }
        );
    }

    @Test
    @TestReactiveTransaction
    public void testGetProductByIdNotFound(UniAsserter asserter) {
        asserter.assertThat(
            () -> Uni.createFrom().item(
                given()
                    .when().get("/products/999")
            ),
            response -> {
                response.then()
                    .statusCode(404)
                    .contentType(ContentType.JSON)
                    .body("error", containsString("Product with ID 999 not found"));
            }
        );
    }

    @Test
    @TestReactiveTransaction
    public void testGetAllProductsSuccess(UniAsserter asserter) {
    	String product1Json = """
                {
                    "name": "Product A",
                    "description": "Desc A",
                    "price": 10.0,
                    "quantity": 5
                }
                """;
            String product2Json = """
                {
                    "name": "Product B",
                    "description": "Desc B",
                    "price": 20.0,
                    "quantity": 5
                }
                """;

            asserter.assertThat(
                () -> Uni.createFrom().item(
                    given().contentType(ContentType.JSON).body(product1Json).post("/products/create").then()
                ),
                response -> response.statusCode(200)
            );

            asserter.assertThat(
                () -> Uni.createFrom().item(
                    given().contentType(ContentType.JSON).body(product2Json).post("/products/create").then()
                ),
                response -> response.statusCode(200)
            );

            asserter.assertThat(
                () -> Uni.createFrom().item(
                    given()
                        .header("sortByPriceAsc", "true")
                        .when().get("/products/all")
                        .then()
                ),
                response -> {
                    response.statusCode(200)
                            .contentType(ContentType.JSON)
                            .body("name", hasItems("Product A", "Product B")) // Filter by name to verify expected products
                            .body("price", hasItems(10.0f, 20.0f)); // Filter by price to verify expected values
                }
            );
    }

    @Test
    @TestReactiveTransaction
    public void testGetAllProductsInvalidSort(UniAsserter asserter) {
        asserter.assertThat(
            () -> Uni.createFrom().item(
                given()
                    .header("sortByPriceAsc", "invalid")
                    .when().get("/products/all")
            ),
            response -> {
                response.then()
                    .statusCode(400)
                    .contentType(ContentType.JSON)
                    .body("error", containsString("Invalid sortByPriceAsc header value"));
            }
        );
    }

    @Test
    @TestReactiveTransaction
    public void testCreateProductSuccess(UniAsserter asserter) {
        String productJson = """
            {
                "name": "Test Product",
                "description": "Test Description",
                "price": 10.0,
                "quantity": 5
            }
            """;

        asserter.assertThat(
            () -> Uni.createFrom().item(
                given()
                    .contentType(ContentType.JSON)
                    .body(productJson)
                    .post("/products/create")
            ),
            response -> {
                response.then()
                    .statusCode(200)
                    .contentType(ContentType.JSON)
//                    .body("productId", is(1))
                    .body("name", is("Test Product"))
                    .body("description", is("Test Description"))
                    .body("price", is(10.0f))
                    .body("quantity", is(5));
                
            }
        );
    }

    @Test
    @TestReactiveTransaction
    public void testCreateProductValidationFailure(UniAsserter asserter) {
        String invalidProductJson = """
            {
                "name": "",
                "description": "",
                "price": -5.0,
                "quantity": -1
            }
            """;

        asserter.assertThat(
            () -> Uni.createFrom().item(
                given()
                    .contentType(ContentType.JSON)
                    .body(invalidProductJson)
                    .post("/products/create")
            ),
            response -> {
                response.then()
                    .statusCode(400)
                    .contentType(ContentType.JSON)
                    .body("errors", hasSize(3))
                    .body("errors", hasItems(
                            "Name is required",
                            "Price must be positive",
                            "Quantity must be positive"
                        ));
            }
        );
    }

    @Test
    @TestReactiveTransaction
    public void testUpdateProductSuccess(UniAsserter asserter) {
   
        String updateProductJson = """
            {
                "name": "Updated Product",
                "description": "Updated Description",
                "price": 15.0,
                "quantity": 10
            }
            """;

        asserter.assertThat(
            () -> Uni.createFrom().item(
                given()
                    .contentType(ContentType.JSON)
                    .body(updateProductJson)
                    .put("/products/update/24")
            ),
            response -> {
                response.then()
                    .statusCode(200)
                    .contentType(ContentType.JSON)
                    .body("productId", is(24))
                    .body("name", is("Updated Product"))
                    .body("description", is("Updated Description"))
                    .body("price", is(15.0f))
                    .body("quantity", is(10));
            }
        );
    }

    @Test
    @TestReactiveTransaction
    public void testUpdateProductNotFound(UniAsserter asserter) {
        String updateProductJson = """
            {
                "name": "Test Product",
                "description": "Test Description",
                "price": 10.0,
                "quantity": 5
            }
            """;

        asserter.assertThat(
            () -> Uni.createFrom().item(
                given()
                    .contentType(ContentType.JSON)
                    .body(updateProductJson)
                    .put("/products/update/999")
            ),
            response -> {
                response.then()
                    .statusCode(404)
                    .contentType(ContentType.JSON)
                    .body("error", containsString("Product with ID 999 not found"));
            }
        );
    }

    @Test
    @TestReactiveTransaction
    public void testDeleteProductSuccess(UniAsserter asserter) {
    	// Use JSON without productId for auto-generation
        String productJson = """
            {
                "name": "Test Product",
                "description": "Test Description",
                "price": 10.0,
                "quantity": 5
            }
            """;

        // Chain the create, delete, and get assertions
        asserter.assertThat(
            () -> Uni.createFrom().item(
                given()
                    .contentType(ContentType.JSON)
                    .body(productJson)
                    .post("/products/create")
                    .then()
            ),
            response -> {
                // Validate create response
                response.statusCode(200)
                        .contentType(ContentType.JSON)
                        .body("name", is("Test Product"))
                        .body("description", is("Test Description"))
                        .body("price", is(10.0f))
                        .body("quantity", is(5));
                // Extract the auto-generated productId
                int productId = response.extract().path("productId");
                System.out.println("Created productId: " + productId);

                // Perform and validate delete
                asserter.assertThat(
                    () -> Uni.createFrom().item(
                        given()
                            .when().delete("/products/delete/" + productId)
                            .then()
                    ),
                    deleteResponse -> {
                        deleteResponse.statusCode(204);
                    }
                );

                // Perform and validate get after delete
                asserter.assertThat(
                    () -> Uni.createFrom().item(
                        given()
                            .when().get("/products/" + productId)
                            .then()
                    ),
                    getResponse -> {
                        getResponse.statusCode(404)
                                .contentType(ContentType.JSON)
                                .body("error", containsString("Product with ID " + productId + " not found"));
                    }
                );
            }
        );
    }

    @Test
    @TestReactiveTransaction
    public void testDeleteProductNotFound(UniAsserter asserter) {
        asserter.assertThat(
            () -> Uni.createFrom().item(
                given()
                    .when().delete("/products/delete/999")
            ),
            response -> {
                response.then()
                    .statusCode(404)
                    .contentType(ContentType.JSON)
                    .body("error", containsString("Product with ID 999 not found"));
            }
        );
    }
}