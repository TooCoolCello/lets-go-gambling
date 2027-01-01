"""The relay's check: a fake webhook on localhost; the first run posts no backlog, the next posts only what is new,
once each, in order, with mentions off; a webhook that refuses keeps the item for the next run. python test_discord_relay.py"""
import http.server
import json
import os
import sys
import tempfile
import threading

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import discord_relay  # noqa: E402

got, status = [], [204]


class Hook(http.server.BaseHTTPRequestHandler):
    def do_POST(self):
        body = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        if status[0] == 204:
            got.append(body)
        self.send_response(status[0])
        self.end_headers()

    def log_message(self, *a):
        pass


def write(path, ids):
    with open(path, "w", encoding="utf-8") as f:
        json.dump({"items": [{"id": i, "text": f"win {i}"} for i in ids]}, f)


server = http.server.HTTPServer(("127.0.0.1", 0), Hook)
threading.Thread(target=server.serve_forever, daemon=True).start()
url = f"http://127.0.0.1:{server.server_port}/api/webhooks/1/x"
with tempfile.TemporaryDirectory() as d:
    os.makedirs(os.path.join(d, "kubejs", "data"))
    box = os.path.join(d, "kubejs", "data", "letsgogambling_discord.json")
    state = box + ".posted"
    write(box, [1, 2])
    assert discord_relay.relay(box, state, url) == 0 and got == [], "the backlog was posted"
    write(box, [1, 2, 3, 4])
    assert discord_relay.relay(box, state, url) == 2
    assert [g["content"] for g in got] == ["win 3", "win 4"] and got[0]["allowed_mentions"] == {"parse": []}, got
    assert discord_relay.relay(box, state, url) == 0, "posted twice"
    status[0] = 400
    write(box, [3, 4, 5])
    assert discord_relay.relay(box, state, url) == 0, "a refused post counted"
    status[0] = 204
    assert discord_relay.relay(box, state, url) == 1 and got[-1]["content"] == "win 5", "the refused one was lost"
    with open(box, "w") as f:
        f.write('{"items": [{"id": 6, "te')  # half-written
    assert discord_relay.relay(box, state, url) == 0
    assert discord_relay.main([d, url, "--once"]) == 0 and discord_relay.main([d, "--once"]) == 2
server.shutdown()
print("discord_relay: all checks hold")
