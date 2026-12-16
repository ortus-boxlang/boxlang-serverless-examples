#!/usr/bin/env python3
"""A stand-in for Ollama's /api/chat, so the ollama code path can be exercised where no model can run.
It does NOT run a model. It returns a canned reply and logs what it was asked.
Usage: scripts/fake-ollama.py [port]   (default 11434)"""
import json, sys
from http.server import BaseHTTPRequestHandler, HTTPServer

class H( BaseHTTPRequestHandler ):
	def do_POST( self ):
		body = json.loads( self.rfile.read( int( self.headers.get( "content-length", 0 ) ) ) or "{}" )
		print( "FAKE-OLLAMA", self.path, json.dumps( { "model": body.get( "model" ), "stream": body.get( "stream" ), "messages": body.get( "messages" ) } ), flush = True )
		reply = { "model": body.get( "model" ), "created_at": "2026-12-16T00:00:00Z",
			"message": { "role": "assistant", "content": "<think>checking the items</think>Ada Lovelace has a new order of 3 items worth 25.00." },
			"done": True, "done_reason": "stop" }
		data = json.dumps( reply ).encode()
		self.send_response( 200 )
		self.send_header( "content-type", "application/json" )
		self.send_header( "content-length", str( len( data ) ) )
		self.end_headers()
		self.wfile.write( data )
	def log_message( self, *a ): pass

HTTPServer( ( "127.0.0.1", int( sys.argv[1] ) if len( sys.argv ) > 1 else 11434 ), H ).serve_forever()
