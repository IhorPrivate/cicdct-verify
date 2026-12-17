#!/bin/sh
# Opens the lecture "CI/CD/CT Pipeline" in the default browser.
# The page is served from http://127.0.0.1:8765 so that the Copy buttons and the saved
# progress (timer, ticked steps) work. Stop with Ctrl+C or by closing this window.
# Usage: ./start-lecture.sh [port]      or      sh start-lecture.sh [port]

cd "$(dirname "$0")" || exit 1

if ! command -v python3 >/dev/null 2>&1; then
    echo "python3 not found: opening lecture.html directly from disk"
    xdg-open lecture.html 2>/dev/null || open lecture.html
    exit
fi

exec python3 - "${1:-8765}" <<'PY'
import functools, http.server, sys, webbrowser

class Handler(http.server.SimpleHTTPRequestHandler):
    def log_message(self, *args):
        pass  # keep the terminal quiet

handler = functools.partial(Handler, directory=".")
try:
    server = http.server.ThreadingHTTPServer(("127.0.0.1", int(sys.argv[1])), handler)
except OSError:
    # Port busy (for example a second copy is running): take any free port
    server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), handler)

url = "http://127.0.0.1:%d/lecture.html" % server.server_address[1]
print("Lecture: " + url)
print("Stop: Ctrl+C or close this window", flush=True)
webbrowser.open(url)
try:
    server.serve_forever()
except KeyboardInterrupt:
    print()
PY
