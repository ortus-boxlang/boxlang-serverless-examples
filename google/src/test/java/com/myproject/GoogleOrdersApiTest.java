package com.myproject;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.TestInstance;

import com.myproject.contract.OrdersApiContract;
import com.myproject.mocks.MockHttpRequest;
import com.myproject.mocks.MockHttpResponse;

import ortus.boxlang.runtime.gcp.FunctionRunner;

/**
 * Runs the shared Orders API contract through the real Google Cloud Functions runner.
 * The only Google specific code is send(): build an HttpRequest, read the HttpResponse.
 */
@TestInstance( TestInstance.Lifecycle.PER_CLASS )
public class GoogleOrdersApiTest extends OrdersApiContract {

	private FunctionRunner runner;

	@BeforeAll
	void setUp() {
		// Tests run from build/function-root, the same layout as the deployed package (see the stageRoot Gradle task)
		runner = new FunctionRunner( Path.of( "Lambda.bx" ).toAbsolutePath(), true );
	}

	@Override
	protected Resp send( Req req ) {
		var request = new MockHttpRequest( req.method(), req.path() );
		req.headers().forEach( request::withHeader );
		req.query().forEach( request::withQueryParam );
		if ( req.body() != null ) {
			request.withContentType( "application/json" ).withBody( req.body() );
		}

		var response = new MockHttpResponse();
		try {
			runner.service( request, response );
		} catch ( Exception e ) {
			throw new RuntimeException( e );
		}

		Map<String, String> headers = new HashMap<>();
		response.getHeaders().forEach( ( k, v ) -> headers.put( k, String.join( ",", v ) ) );
		return new Resp( response.getStatusCode(), headers, response.getBody() == null ? "" : response.getBody() );
	}
}
