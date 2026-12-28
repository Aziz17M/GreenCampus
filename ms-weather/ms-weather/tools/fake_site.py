"""Faux ms-site pour le développement : à remplacer par le vrai service du membre 3."""
from http.server import BaseHTTPRequestHandler, HTTPServer
import json


class Site(BaseHTTPRequestHandler):
    def do_GET(self):
        body = json.dumps({"id": 1, "capacity": 1000, "status": "AVAILABLE"}).encode()
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)


HTTPServer(("localhost", 8083), Site).serve_forever()
