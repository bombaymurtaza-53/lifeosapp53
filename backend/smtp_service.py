import json
import os
import random
import smtplib
from email.message import EmailMessage
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer


SMTP_HOST = os.getenv("SMTP_HOST", "smtp.gmail.com")
SMTP_PORT = int(os.getenv("SMTP_PORT", "587"))
SMTP_USER = os.getenv("SMTP_USER", "")
SMTP_PASS = os.getenv("SMTP_PASS", "")
FROM_NAME = os.getenv("FROM_NAME", "Life OS — Buraq Studios")


def send_smtp_email(to_email: str, subject: str, body: str) -> None:
    if not SMTP_USER or not SMTP_PASS:
        print(f"[DRY-RUN SMTP] To: {to_email} | Subject: {subject}\n{body}\n---")
        return

    msg = EmailMessage()
    msg["From"] = f"{FROM_NAME} <{SMTP_USER}>"
    msg["To"] = to_email
    msg["Subject"] = subject
    msg.set_content(body)

    with smtplib.SMTP(SMTP_HOST, SMTP_PORT, timeout=15) as server:
        server.starttls()
        server.login(SMTP_USER, SMTP_PASS)
        server.send_message(msg)


class LifeOsMailHandler(BaseHTTPRequestHandler):
    def _send_json(self, status: int, payload: dict) -> None:
        raw = json.dumps(payload).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)

    def do_GET(self) -> None:
        if self.path == "/health":
            self._send_json(200, {"status": "ok", "service": "lifeos-smtp"})
            return
        self._send_json(404, {"error": "Not found"})

    def do_POST(self) -> None:
        length = int(self.headers.get("Content-Length", "0"))
        body_bytes = self.rfile.read(length) if length > 0 else b"{}"
        try:
            data = json.loads(body_bytes.decode("utf-8"))
        except json.JSONDecodeError:
            self._send_json(400, {"error": "Invalid JSON"})
            return

        to_email = str(data.get("to_email", "")).strip()
        name = str(data.get("name", "there")).strip() or "there"

        if self.path == "/api/email/welcome":
            subject = data.get("subject") or "Welcome to Life OS"
            body = data.get("body") or (
                f"Hi {name},\n\n"
                "Welcome to Life OS — Built to Keep You Ahead.\n"
                "Your tasks, timetable, budget, focus, and daily trackers are ready.\n\n"
                "— Buraq Studios"
            )
            send_smtp_email(to_email, subject, body)
            self._send_json(200, {"sent": True, "type": "welcome"})
            return

        if self.path == "/api/email/reset-code":
            code = str(data.get("code") or random.randint(100000, 999999))
            subject = "Your Life OS Password Reset Code"
            body = (
                f"Hi {name},\n\n"
                f"Your 6-digit Life OS verification code is: {code}\n\n"
                "If you did not request this, you can safely ignore this email."
            )
            send_smtp_email(to_email, subject, body)
            self._send_json(200, {"sent": True, "type": "reset-code"})
            return

        if self.path in ("/api/email/reminder", "/api/email/payment", "/api/email/tracker"):
            subject = data.get("subject") or "Life OS Reminder"
            body = data.get("body") or "You have a scheduled update in Life OS."
            send_smtp_email(to_email, subject, body)
            self._send_json(200, {"sent": True, "type": self.path.rsplit("/", 1)[-1]})
            return

        if self.path == "/api/whatsapp/remind":
            phone = str(data.get("phone", "")).strip()
            message = str(data.get("message", "")).strip()
            print(f"[WHATSAPP HOOK] To: {phone} | Message: {message}")
            self._send_json(200, {"queued": True, "channel": "whatsapp"})
            return

        self._send_json(404, {"error": "Unknown endpoint"})


if __name__ == "__main__":
    port = int(os.getenv("PORT", "8080"))
    server = ThreadingHTTPServer(("0.0.0.0", port), LifeOsMailHandler)
    print(f"Life OS Python SMTP service listening on http://0.0.0.0:{port}")
    server.serve_forever()
