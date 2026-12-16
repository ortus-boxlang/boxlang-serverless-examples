package com.myproject.contract;

import static com.google.common.truth.Truth.assertThat;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * The Orders API contract. It never changes between clouds.
 * Each starter extends this class and implements send() with its own runner, nothing else.
 */
public abstract class OrdersApiContract {

	public record Req( String method, String path, Map<String, String> headers, Map<String, String> query, String body ) {}

	public record Resp( int status, Map<String, String> headers, String body ) {

		public JsonNode json() {
			try {
				return new ObjectMapper().readTree( body );
			} catch ( Exception e ) {
				throw new RuntimeException( "Body is not JSON: " + body, e );
			}
		}
	}

	protected abstract Resp send( Req req );

	// ---- helpers ----

	protected static final String	KEY		= "dev-key";
	protected static final String	ORDER	= """
	                                          {"customer":"Ada Lovelace","email":"ada@example.com","items":[
	                                          {"sku":"BX-1","qty":2,"price":10.50},{"sku":"BX-2","qty":1,"price":4.00}]}""";

	protected Resp call( String method, String path, String body ) {
		return call( method, path, body, Map.of( "x-api-key", KEY ), Map.of() );
	}

	protected Resp call( String method, String path, String body, Map<String, String> headers, Map<String, String> query ) {
		return send( new Req( method, path, new HashMap<>( headers ), new HashMap<>( query ), body ) );
	}

	protected int createOrder() {
		Resp r = call( "POST", "/orders", ORDER );
		assertStatus( r, 201 );
		return r.json().get( "id" ).asInt();
	}

	// ---- tests ----

	@Test
	@DisplayName( "GET /health is public" )
	void healthIsPublic() {
		Resp r = call( "GET", "/health", null, Map.of(), Map.of() );
		assertStatus( r, 200 );
		assertThat( r.json().get( "status" ).asText() ).isEqualTo( "ok" );
	}

	@Test
	@DisplayName( "Missing API key returns 401 in the error envelope" )
	void missingKey() {
		Resp r = call( "GET", "/orders", null, Map.of(), Map.of() );
		assertStatus( r, 401 );
		assertThat( r.json().get( "error" ).asText() ).isEqualTo( "unauthorized" );
	}

	@Test
	@DisplayName( "Wrong API key returns 401" )
	void wrongKey() {
		Resp r = call( "GET", "/orders", null, Map.of( "x-api-key", "nope" ), Map.of() );
		assertStatus( r, 401 );
	}

	@Test
	@DisplayName( "API key header is case-insensitive" )
	void keyHeaderCaseInsensitive() {
		Resp r = call( "GET", "/orders", null, Map.of( "X-API-Key", KEY ), Map.of() );
		assertStatus( r, 200 );
	}

	@Test
	@DisplayName( "Every response carries an x-request-id header" )
	void requestIdHeader() {
		Resp ok		= call( "GET", "/health", null, Map.of(), Map.of() );
		Resp denied	= call( "GET", "/orders", null, Map.of(), Map.of() );
		assertThat( headerIgnoreCase( ok, "x-request-id" ) ).isNotEmpty();
		assertThat( headerIgnoreCase( denied, "x-request-id" ) ).isNotEmpty();
	}

	@Test
	@DisplayName( "POST /orders creates an order and computes the total" )
	void createOrder_computesTotal() {
		Resp r = call( "POST", "/orders", ORDER );
		assertStatus( r, 201 );
		assertThat( r.json().get( "id" ).asInt() ).isGreaterThan( 0 );
		assertThat( r.json().get( "status" ).asText() ).isEqualTo( "new" );
		assertThat( r.json().get( "total" ).asDouble() ).isWithin( 0.001 ).of( 25.0 );
		assertThat( r.json().get( "items" ).isArray() ).isTrue();
		assertThat( r.json().get( "items" ).size() ).isEqualTo( 2 );
	}

	@Test
	@DisplayName( "POST with bad fields returns 400 with per-field messages" )
	void createOrder_validation() {
		Resp r = call( "POST", "/orders", """
		                                  {"customer":"","email":"nope","status":"lost","items":[{"sku":"","qty":0,"price":-1}]}""" );
		assertStatus( r, 400 );
		JsonNode fields = r.json().get( "fields" );
		assertThat( r.json().get( "error" ).asText() ).isEqualTo( "validation_failed" );
		assertThat( fields.has( "customer" ) ).isTrue();
		assertThat( fields.has( "email" ) ).isTrue();
		assertThat( fields.has( "status" ) ).isTrue();
		assertThat( fields.has( "items[1].sku" ) ).isTrue();
		assertThat( fields.has( "items[1].qty" ) ).isTrue();
		assertThat( fields.has( "items[1].price" ) ).isTrue();
	}

	@Test
	@DisplayName( "POST with no items returns 400" )
	void createOrder_noItems() {
		Resp r = call( "POST", "/orders", "{\"customer\":\"A\",\"email\":\"a@b.co\",\"items\":[]}" );
		assertStatus( r, 400 );
		assertThat( r.json().get( "fields" ).has( "items" ) ).isTrue();
	}

	@Test
	@DisplayName( "POST with malformed JSON returns 400 bad_request" )
	void createOrder_malformedJson() {
		Resp r = call( "POST", "/orders", "{not json" );
		assertStatus( r, 400 );
		assertThat( r.json().get( "error" ).asText() ).isEqualTo( "bad_request" );
	}

	@Test
	@DisplayName( "GET /orders/{id} returns the order" )
	void getOrder() {
		int	id	= createOrder();
		Resp r	= call( "GET", "/orders/" + id, null );
		assertStatus( r, 200 );
		assertThat( r.json().get( "id" ).asInt() ).isEqualTo( id );
		assertThat( r.json().get( "customer" ).asText() ).isEqualTo( "Ada Lovelace" );
	}

	@Test
	@DisplayName( "GET a missing order returns 404" )
	void getOrder_notFound() {
		Resp r = call( "GET", "/orders/999999", null );
		assertStatus( r, 404 );
		assertThat( r.json().get( "error" ).asText() ).isEqualTo( "not_found" );
	}

	@Test
	@DisplayName( "A non numeric id returns 400" )
	void getOrder_badId() {
		Resp r = call( "GET", "/orders/abc", null );
		assertStatus( r, 400 );
	}

	@Test
	@DisplayName( "PUT replaces the order and recomputes the total" )
	void updateOrder() {
		int	id	= createOrder();
		Resp r	= call( "PUT", "/orders/" + id, """
		                                       {"customer":"Ada L.","email":"ada@example.com","status":"paid","items":[{"sku":"BX-9","qty":3,"price":2.00}]}""" );
		assertStatus( r, 200 );
		assertThat( r.json().get( "status" ).asText() ).isEqualTo( "paid" );
		assertThat( r.json().get( "total" ).asDouble() ).isWithin( 0.001 ).of( 6.0 );
		assertThat( r.json().get( "items" ).size() ).isEqualTo( 1 );
	}

	@Test
	@DisplayName( "PUT a missing order returns 404" )
	void updateOrder_notFound() {
		Resp r = call( "PUT", "/orders/999999", ORDER );
		assertStatus( r, 404 );
	}

	@Test
	@DisplayName( "DELETE returns 204 and the order is gone" )
	void deleteOrder() {
		int id = createOrder();
		assertStatus( call( "DELETE", "/orders/" + id, null ), 204 );
		assertStatus( call( "GET", "/orders/" + id, null ), 404 );
	}

	@Test
	@DisplayName( "GET /orders pages results and filters by status" )
	void listOrders_pagingAndFilter() {
		int	before	= call( "GET", "/orders", null ).json().get( "total" ).asInt();
		createOrder();
		createOrder();
		createOrder();
		JsonNode page = call( "GET", "/orders", null, Map.of( "x-api-key", KEY ), Map.of( "limit", "2", "offset", "0" ) ).json();
		assertThat( page.get( "total" ).asInt() ).isEqualTo( before + 3 );
		assertThat( page.get( "data" ).isArray() ).isTrue();
		assertThat( page.get( "data" ).size() ).isEqualTo( 2 );
		assertThat( page.get( "limit" ).asInt() ).isEqualTo( 2 );

		int shippedBefore = call( "GET", "/orders", null, Map.of( "x-api-key", KEY ), Map.of( "status", "shipped" ) ).json().get( "total" ).asInt();
		int id = createOrder();
		call( "PUT", "/orders/" + id, """
		                              {"customer":"A","email":"a@b.co","status":"shipped","items":[{"sku":"S","qty":1,"price":1}]}""" );
		int shippedAfter = call( "GET", "/orders", null, Map.of( "x-api-key", KEY ), Map.of( "status", "shipped" ) ).json().get( "total" ).asInt();
		assertThat( shippedAfter ).isEqualTo( shippedBefore + 1 );
	}

	@Test
	@DisplayName( "GET /orders/{id}/summary returns an AI summary (mock provider, no network)" )
	void orderSummary() {
		int	id	= createOrder();
		Resp r	= call( "GET", "/orders/" + id + "/summary", null );
		assertStatus( r, 200 );
		assertThat( r.json().get( "id" ).asInt() ).isEqualTo( id );
		assertThat( r.json().get( "provider" ).asText() ).isEqualTo( System.getenv().getOrDefault( "AI_PROVIDER", "mock" ) );
		assertThat( r.json().get( "summary" ).asText() ).isNotEmpty();
	}

	@Test
	@DisplayName( "Summary of a missing order returns 404, and the summary route needs the API key" )
	void orderSummary_errors() {
		assertStatus( call( "GET", "/orders/999999/summary", null ), 404 );
		assertStatus( call( "GET", "/orders/1/summary", null, Map.of(), Map.of() ), 401 );
	}

	@Test
	@DisplayName( "Unsupported verb returns 405 with an Allow header" )
	void methodNotAllowed() {
		Resp r = call( "PATCH", "/orders", "{}" );
		assertStatus( r, 405 );
		assertThat( headerIgnoreCase( r, "allow" ) ).contains( "GET" );
	}

	@Test
	@DisplayName( "Unknown routes fall through to the default handler and return 404" )
	void unknownRoute() {
		Resp r = call( "GET", "/nope", null );
		assertStatus( r, 404 );
		assertThat( r.json().get( "error" ).asText() ).isEqualTo( "not_found" );
	}

	@Test
	@DisplayName( "Nested paths under /orders that do not exist return 404" )
	void unknownNestedRoute() {
		Resp r = call( "GET", "/orders/1/unknown", null );
		assertStatus( r, 404 );
	}

	// ---- util ----

	/** Fails with the response body in the message, so a red test explains itself. */
	protected static void assertStatus( Resp r, int expected ) {
		if ( r.status() != expected ) {
			throw new AssertionError( "Expected HTTP " + expected + " but got " + r.status() + " with body: " + r.body() );
		}
	}

	protected static String headerIgnoreCase( Resp r, String name ) {
		for ( var e : r.headers().entrySet() ) {
			if ( e.getKey().equalsIgnoreCase( name ) ) {
				return e.getValue();
			}
		}
		return "";
	}

}
