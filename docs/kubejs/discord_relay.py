"""Let's Go Gambling!: posts the KubeJS outbox's announcements to a Discord webhook.

The mod has no network code, and KubeJS scripts cannot open a connection, so server_scripts/letsgogambling_discord.js writes
big wins and jackpots to <instance>/kubejs/data/letsgogambling_discord.json and this relay, run beside the server, posts each
new one to a Discord channel's webhook. Python 3.8 or newer, standard library only.

    python discord_relay.py <instance folder> [webhook URL]

The webhook URL can instead be in the environment variable LETSGOGAMBLING_DISCORD_WEBHOOK (keep it out of shell history:
anyone with it can post to the channel). The relay remembers the last id it posted in the outbox's ".posted" file; on
its first start it posts nothing that was already there. --once posts what is new and exits (for a scheduler or a test).
"""
import json
import os
import sys
import time
import urllib.error
import urllib.request

POLL_SECONDS = 5


def read(path):
    """The outbox's items, oldest first ([] while it is missing or half-written)."""
    try:
        with open(path, encoding="utf-8") as f:
            items = json.load(f).get("items", [])
    except (OSError, ValueError):
        return []
    return sorted((i for i in items if isinstance(i, dict) and isinstance(i.get("id"), (int, float))), key=lambda i: i["id"])


def send(url, text):
    """One message to the webhook; True when Discord took it. Mentions are never pinged."""
    body = json.dumps({"content": str(text)[:2000], "allowed_mentions": {"parse": []}}).encode("utf-8")
    req = urllib.request.Request(url, data=body, headers={"Content-Type": "application/json", "User-Agent": "LetsGoGamblingRelay/1.0"})
    for _ in range(3):
        try:
            with urllib.request.urlopen(req, timeout=10):
                return True
        except urllib.error.HTTPError as e:
            if e.code != 429:  # rate limited: wait as Discord says, then again
                print(f"relay: the webhook refused it ({e.code})", file=sys.stderr)
                return False
            time.sleep(float(e.headers.get("Retry-After", "2")))
        except (urllib.error.URLError, OSError) as e:
            print(f"relay: could not reach the webhook: {e}", file=sys.stderr)
            return False
    return False


def relay(outbox, state, url):
    """Posts every item newer than the last one posted; returns how many were."""
    items = read(outbox)
    if not os.path.exists(state):  # first start: from now on, not the backlog
        last = items[-1]["id"] if items else 0
        with open(state, "w") as f:
            f.write(str(int(last)))
        return 0
    with open(state) as f:
        last = int(f.read().strip() or 0)
    sent = 0
    for i in items:
        if i["id"] <= last:
            continue
        if not send(url, i.get("text", "")):
            break  # tried again next time
        last = int(i["id"])
        with open(state, "w") as f:
            f.write(str(last))
        sent += 1
    return sent


def main(argv):
    args = [a for a in argv if a != "--once"]
    if not args:
        print(__doc__)
        return 2
    url = args[1] if len(args) > 1 else os.environ.get("LETSGOGAMBLING_DISCORD_WEBHOOK", "")
    if not url.startswith(("https://", "http://")):
        print("relay: give the webhook URL (or set LETSGOGAMBLING_DISCORD_WEBHOOK)", file=sys.stderr)
        return 2
    outbox = os.path.join(args[0], "kubejs", "data", "letsgogambling_discord.json")
    state = outbox + ".posted"
    while True:
        n = relay(outbox, state, url)
        if n:
            print(f"relay: posted {n}")
        if "--once" in argv:
            return 0
        time.sleep(POLL_SECONDS)


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
