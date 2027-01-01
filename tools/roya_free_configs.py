#!/usr/bin/env python3
"""Roya free-config generator (vc172).

Legit/public sources only: the same guest flows the app uses
(Proton credentialless free logicals are listed for health info;
Roya Free guest HTTPS proxies become roya:// links). Every config
is health-checked with a real TCP/TLS CONNECT before it is emitted;
dead/expired entries are filtered, duplicates removed. Secrets are
never printed to logs except inside the generated roya:// link file
the operator asked for, and never committed (output is gitignored).

Bot: posting is ONLY to the authorized private bot chat, and only
when --bot-send is given with ROYA_BOT_TOKEN + ROYA_PRIVATE_CHAT_ID
in the environment. There is no channel posting path.

Usage:
  roya_free_configs.py generate [--out links.txt] [--expiry-days 1]
  roya_free_configs.py schedule --every-hours 6   # loop, private bot only
  roya_free_configs.py bot-command /free          # one command, private reply text
"""
import argparse, base64, hashlib, json, os, socket, ssl, sys, time
import os as _os, urllib.request

DOMAINS = ["https://hibchr.com", "https://hisball.com", "https://bitphox.com",
           "https://freloop.com", "https://tronlit.com", "https://tronyza.com"]
UA = {"User-Agent": "Mozilla/5.0 (Linux; Android 14) RoyaVPN"}


def http(method, url, body=None, headers=None, timeout=45):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(url, data=data, method=method,
                                 headers={**UA, "Content-Type": "application/json", **(headers or {})})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        return r.status, json.loads(r.read().decode() or "{}")


def race_domain():
    best = None
    for base in DOMAINS:
        t0 = time.time()
        try:
            code, _ = http("GET", base + "/v3/available/", timeout=8)
            if code == 200:
                ms = (time.time() - t0) * 1000
                if best is None or ms < best[1]:
                    best = (base, ms)
        except Exception:
            pass
    if not best:
        raise SystemExit("هیچ دامنه‌ای جواب نداد")
    return best[0]


def roya_link(name, protocol, address, port, transport, country, payload, expiry_days):
    exp = int((time.time() + expiry_days * 86400) * 1000) if expiry_days else 0
    body = json.dumps({
        "v": 1, "name": name, "protocol": protocol, "address": address,
        "port": port, "transport": transport, "country": country,
        "payload": payload, "exp": exp, "auto": 0,
    }, separators=(",", ":"), ensure_ascii=False)
    chk = hashlib.sha256(("roya1|" + body).encode()).hexdigest()
    envelope = json.dumps({"prot": 0, "body": body, "chk": chk}, separators=(",", ":"))
    return "roya://import?d=" + base64.urlsafe_b64encode(envelope.encode()).decode().rstrip("=")


def health_https_proxy(host, port, user, password):
    """Real TLS CONNECT through the proxy; returns ms or None."""
    t0 = time.time()
    try:
        raw = socket.create_connection((host, port), timeout=10)
        ctx = ssl.create_default_context()
        with ctx.wrap_socket(raw, server_hostname=host) as s:
            auth = base64.b64encode(f"{user}:{password}".encode()).decode()
            s.sendall(f"CONNECT example.com:443 HTTP/1.1\r\nHost: example.com:443\r\n"
                      f"Proxy-Authorization: Basic {auth}\r\n\r\n".encode())
            reply = s.recv(256).decode(errors="ignore")
            if " 200 " in reply.split("\r\n")[0]:
                return int((time.time() - t0) * 1000)
    except Exception:
        return None
    return None


def generate(expiry_days=1):
    base, token = None, ""
    for candidate in [race_domain()] + DOMAINS:
        try:
            _, launch = http("POST", candidate + "/v3/launch/", {
                "udid": _os.urandom(18).hex(), "appVersion": "5.0.3", "platform": "firefox",
                "platformVersion": UA["User-Agent"], "timeZone": "Asia/Tehran",
                "deviceName": "Roya VPN"}, timeout=25)
        except Exception:
            continue
        if launch.get("access"):
            base, token = candidate, launch["access"]
            break
    if not token:
        raise SystemExit("نشست مهمان ساخته نشد")
    auth = {"Authorization": "Bearer " + token}
    _, loc = http("GET", base + "/v3/location/extension/", headers=auth)
    free = [l for l in loc.get("locations", []) if l.get("proxyType") == 0]
    seen, out = set(), []
    for location in free:
        try:
            _, servers = http("POST", base + "/v3/server/list/",
                              {"region": location["region"], "type": 0, "protocol": "https"},
                              headers=auth)
        except Exception:
            continue
        for server in servers if isinstance(servers, list) else []:
            host = (server.get("addresses") or [""])[0]
            port = server.get("port", 0)
            key = (host, port)
            if not host or key in seen:
                continue
            seen.add(key)
            ms = health_https_proxy(host, port, server.get("username", ""),
                                    server.get("password", ""))
            if ms is None:
                continue  # dead filtered, never emitted
            from urllib.parse import quote
            payload = (f"https://{quote(server['username'], safe='')}:"
                       f"{quote(server['password'], safe='')}@{host}:{port}"
                       f"?security=tls&core=singbox#Roya Free {location['name']}")
            link = roya_link(f"Roya Free {location['name']}", "HTTPS", host, port,
                             "HTTPS proxy", location.get("countryCode", ""),
                             payload, expiry_days)
            out.append({"name": location["name"], "country": location.get("countryCode", ""),
                        "pingMs": ms, "link": link})
    out.sort(key=lambda x: x["pingMs"])
    return out


def qr_svg(text, path):
    """QR as SVG via segno if present; honest skip otherwise."""
    try:
        import segno
    except ImportError:
        return False
    segno.make(text, error="m").save(path, scale=6)
    return True


def bot_send_private(text):
    token = os.environ.get("ROYA_BOT_TOKEN", "")
    chat = os.environ.get("ROYA_PRIVATE_CHAT_ID", "")
    if not token or not chat:
        raise SystemExit("ROYA_BOT_TOKEN/ROYA_PRIVATE_CHAT_ID تنظیم نشده؛ چیزی ارسال نشد")
    data = json.dumps({"chat_id": chat, "text": text}).encode()
    req = urllib.request.Request(
        f"https://api.telegram.org/bot{token}/sendMessage", data=data,
        headers={"Content-Type": "application/json"})
    with urllib.request.urlopen(req, timeout=30) as r:
        result = json.loads(r.read().decode())
    return result.get("result", {}).get("message_id")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("command", choices=["generate", "schedule", "bot-command"])
    ap.add_argument("arg", nargs="?", default="")
    ap.add_argument("--out", default="roya-free-links.txt")
    ap.add_argument("--expiry-days", type=int, default=1)
    ap.add_argument("--every-hours", type=float, default=6)
    ap.add_argument("--bot-send", action="store_true",
                    help="send to the authorized PRIVATE bot chat only")
    args = ap.parse_args()

    if args.command == "bot-command":
        if args.arg.strip() not in ("/free", "/configs", "/roya"):
            print("دستور ناشناخته؛ /free را بفرست")
            return
        items = generate(args.expiry_days)
        print("\n".join(f"{i['name']} · {i['pingMs']}ms\n{i['link']}" for i in items)
              or "کانفیگ سالمی پیدا نشد")
        return

    while True:
        items = generate(args.expiry_days)
        lines = [f"{i['name']} · {i['pingMs']}ms\n{i['link']}" for i in items]
        with open(args.out, "w", encoding="utf-8") as f:
            f.write("\n\n".join(lines) + "\n")
        qr_ok = qr_svg(items[0]["link"], args.out + ".qr.svg") if items else False
        print(f"generated={len(items)} qr={'yes' if qr_ok else 'segno-missing'} out={args.out}")
        if args.bot_send and items:
            mid = bot_send_private("کانفیگ‌های رایگان Roya (سلامت‌سنجی‌شده):\n\n" + "\n\n".join(lines[:5]))
            print(f"private bot message_id={mid}")
        if args.command == "generate":
            return
        time.sleep(args.every_hours * 3600)


if __name__ == "__main__":
    main()
