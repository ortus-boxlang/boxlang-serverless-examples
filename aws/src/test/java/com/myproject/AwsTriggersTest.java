package com.myproject;

import static com.google.common.truth.Truth.assertThat;
import static com.google.common.truth.Truth.assertWithMessage;

import java.io.File;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.myproject.mocks.TestContext;

import ortus.boxlang.runtime.aws.LambdaRunner;

/**
 * Non-HTTP triggers. AWS only: Azure and Google functions here are HTTP only.
 * Uses the same sample events you would feed to `sam local invoke`.
 */
@TestInstance( TestInstance.Lifecycle.PER_CLASS )
public class AwsTriggersTest {

	private static final ObjectMapper	JSON	= new ObjectMapper();
	private LambdaRunner				runner;

	@BeforeAll
	void setUp() {
		runner = new LambdaRunner( Path.of( "Lambda.bx" ).toAbsolutePath(), true );
	}

	@SuppressWarnings( "unchecked" )
	private JsonNode invoke( String sampleEvent ) throws Exception {
		// Tests run from build/lambda-root, so go back to the project for the sample events
		File	file	= Path.of( System.getProperty( "user.dir" ), "..", "..", "workbench", "sampleEvents", sampleEvent ).normalize().toFile();
		var		event	= JSON.readValue( file, Map.class );
		var		result	= ( Map<?, ?> ) runner.handleRequest( new HashMap<String, Object>( event ), new TestContext() );
		assertWithMessage( "body: " + result.get( "BODY" ) ).that( ( ( Number ) result.get( "STATUSCODE" ) ).intValue() ).isEqualTo( 200 );
		return JSON.readTree( JSON.writeValueAsString( result.get( "BODY" ) ) );
	}

	@Test
	@DisplayName( "EventBridge schedule produces the nightly report, no API key needed" )
	void nightlyReport() throws Exception {
		JsonNode body = invoke( "eventbridge-schedule.json" );
		assertThat( body.get( "report" ).asText() ).isEqualTo( "orders-by-status" );
		assertThat( body.get( "triggeredBy" ).asText() ).isEqualTo( "Scheduled Event" );
		assertThat( body.get( "totals" ).isArray() ).isTrue();
	}

	@Test
	@DisplayName( "S3 event lists created objects, decodes keys and ignores deletes" )
	void s3Upload() throws Exception {
		JsonNode body = invoke( "s3-upload.json" );
		assertThat( body.get( "processed" ).asInt() ).isEqualTo( 1 );
		assertThat( body.get( "files" ).get( 0 ).get( "bucket" ).asText() ).isEqualTo( "my-bucket" );
		assertThat( body.get( "files" ).get( 0 ).get( "key" ).asText() ).isEqualTo( "uploads/Q4 report final.csv" );
		assertThat( body.get( "files" ).get( 0 ).get( "size" ).asInt() ).isEqualTo( 1024 );
	}
}
