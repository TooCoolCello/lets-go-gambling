"""Brings youtube.json up to date: the YouTube apps that yt-dlp knows to give out a video's sound without a login, a token or
running YouTube's own scripts. The mod's Casino Radio asks YouTube as one of them. It has no list of its own: every game reads this one.

    pip install --pre yt-dlp
    python radio/update.py
"""
import datetime
import json
from pathlib import Path

LIST = Path(__file__).with_name('youtube.json')


def usable(c):
    """No script to run, no login, no proof-of-origin token for a plain download, and nothing the mod does not send."""
    if c.get('REQUIRE_JS_PLAYER') or c.get('REQUIRE_AUTH') or set(c['INNERTUBE_CONTEXT']) != {'client'}:
        return False
    policy = {k.name: v for k, v in (c.get('GVS_PO_TOKEN_POLICY') or {}).items()}
    return not (policy.get('HTTPS') and policy['HTTPS'].required) and 'userAgent' in c['INNERTUBE_CONTEXT']['client']


def updated(old, table, month):
    """The list from yt-dlp's table: what is in the old one first, in its order. An empty one stops the job, and GitHub sends a mail."""
    new = []
    for c in table.values():
        if usable(c):
            client = {k: v for k, v in c['INNERTUBE_CONTEXT']['client'].items() if k != 'hl'}
            new.append({'number': c['INNERTUBE_CONTEXT_CLIENT_NAME'], 'client': client})
    if not new:
        raise SystemExit('yt-dlp knows no app the radio can use: the mod needs another way')
    order = [c['number'] for c in old['clients']]
    new.sort(key=lambda c: order.index(c['number']) if c['number'] in order else len(order))
    return {'checked': month, 'clients': new}  # the month: GitHub stops the daily job of a repository where nothing changes for 60 days


if __name__ == '__main__':
    from yt_dlp.extractor.youtube._base import INNERTUBE_CLIENTS
    now = updated(json.loads(LIST.read_text('utf-8')), INNERTUBE_CLIENTS, f'{datetime.date.today():%Y-%m}')
    LIST.write_text(json.dumps(now, indent=2) + '\n', 'utf-8', newline='\n')
    print(', '.join(c['client']['clientName'] for c in now['clients']))
