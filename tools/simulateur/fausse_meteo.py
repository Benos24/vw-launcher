import http.server,json
n=0
class H(http.server.BaseHTTPRequestHandler):
    def do_GET(s):
        global n; n+=1; print("demande",n,s.path[:70],flush=True)
        b=json.dumps({"current":{"temperature_2m":-12-n,"weather_code":2,"wind_speed_10m":104,"relative_humidity_2m":100},"daily":{"temperature_2m_max":[-10.2],"temperature_2m_min":[-15.4]}}).encode()
        s.send_response(200); s.end_headers(); s.wfile.write(b)
    def log_message(*a): pass
http.server.HTTPServer(("0.0.0.0",8088),H).serve_forever()
