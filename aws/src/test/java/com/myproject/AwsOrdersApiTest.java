package com.myproject;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.TestInstance;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.myproject.contract.OrdersApiContract;
import com.myproject.mocks.TestContext;

import ortus.boxlang.runtime.aws.LambdaRunner;

/**
 * Runs the shared Orders API contract through the real AWS Lambda runner.
 * The only AWS specific code is send(): build an API Gateway style event, read the Lambda response.
 */
@TestInstance( TestInstance.Lifecycle.PER_CLASS )
public class AwsOrdersApiTest extends OrdersApiContract {

	private static final ObjectMapper	JSON	= new ObjectMapper();
	private LambdaRunner				runner;

	@BeforeAll
	void setUp() {
		// Tests run from build/lambda-root, the same layout as the deployed ZIP (see the stageRoot Gradle task)
		runner = new LambdaRunner( Path.of( "Lambda.bx" ).toAbsolutePath(), true );
	}

	@Override
	protected Resp send( Req req ) {
		Map<String, Object> event = new HashMap<>();
		event.put( "httpMethod", req.method() );
		event.put( "path", req.path() );
		event.put( "headers", req.headers() );
		event.put( "queryStringParameters", req.query() );
		if ( req.body() != null ) {
			event.put( "body", req.body() );
		}
		// Same shape API Gateway and Lambda URLs send
		event.put( "requestContext", Map.of( "requestId", java.util.UUID.randomUUID().toString(), "http", Map.of( "method", req.method(), "path", req.path() ) ) );

		Map<?, ?>			result	= ( Map<?, ?> ) runner.handleRequest( event, new TestContext() );

		Map<String, String>	headers	= new HashMap<>();
		( ( Map<?, ?> ) result.get( "HEADERS" ) ).forEach( ( k, v ) -> headers.put( String.valueOf( k ), String.valueOf( v ) ) );

		Object body = result.get( "BODY" );
		try {
			String text = body instanceof CharSequence ? body.toString() : JSON.writeValueAsString( body );
			return new Resp( ( ( Number ) result.get( "STATUSCODE" ) ).intValue(), headers, text );
		} catch ( Exception e ) {
			throw new RuntimeException( e );
		}
	}
}
