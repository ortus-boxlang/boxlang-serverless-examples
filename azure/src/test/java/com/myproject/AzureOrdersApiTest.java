package com.myproject;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.TestInstance;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.azure.functions.HttpResponseMessage;
import com.myproject.contract.OrdersApiContract;
import com.myproject.mocks.MockExecutionContext;
import com.myproject.mocks.MockHttpRequestMessage;

import ortus.boxlang.runtime.azure.AzureFunctionRunner;

/**
 * Runs the shared Orders API contract through the real Azure Functions runner.
 * The only Azure specific code is send(): build an HttpRequestMessage, read the HttpResponseMessage.
 */
@TestInstance( TestInstance.Lifecycle.PER_CLASS )
public class AzureOrdersApiTest extends OrdersApiContract {

	private static final ObjectMapper	JSON	= new ObjectMapper();
	private AzureFunctionRunner			runner;

	@BeforeAll
	void setUp() {
		// Tests run from build/function-root, the same layout as the deployed package (see the stageRoot Gradle task)
		runner = new AzureFunctionRunner( Path.of( "Lambda.bx" ).toAbsolutePath(), true );
	}

	@Override
	protected Resp send( Req req ) {
		var request = new MockHttpRequestMessage( req.method(), req.path() );
		req.headers().forEach( request::withHeader );
		req.query().forEach( request::withQueryParam );
		if ( req.body() != null ) {
			request.withBody( req.body() );
		}

		HttpResponseMessage	response	= runner.run( request, new MockExecutionContext() );

		Map<String, String>	headers		= new HashMap<>();
		if ( response.getHeader( "x-request-id" ) != null ) {
			headers.put( "x-request-id", response.getHeader( "x-request-id" ) );
		}
		if ( response.getHeader( "allow" ) != null ) {
			headers.put( "allow", response.getHeader( "allow" ) );
		}

		Object body = response.getBody();
		try {
			String text = body == null ? "" : body instanceof CharSequence ? body.toString() : JSON.writeValueAsString( body );
			return new Resp( response.getStatus().value(), headers, text );
		} catch ( Exception e ) {
			throw new RuntimeException( e );
		}
	}
}
