# Life OS Python SMTP & Reminder Service

Zero-dependency Python 3 SMTP server for:
- Welcome emails (`/api/email/welcome`)
- Password reset 6-digit codes (`/api/email/reset-code`)
- Task, Goal & Payment reminders (`/api/email/reminder`, `/api/email/payment`)
- Daily Tracker / Hifz / Health summaries (`/api/email/tracker`)
- WhatsApp reminder webhook hook (`/api/whatsapp/remind`)

## Run Locally

```bash
export SMTP_HOST="smtp.gmail.com"
export SMTP_PORT="587"
export SMTP_USER="your-email@gmail.com"
export SMTP_PASS="your-16-char-app-password"
python3 smtp_service.py
```

Then set **Python SMTP Server URL** in the Android app (**More → Profile → SMTP Email & WhatsApp**) to your machine's LAN IP (e.g. `http://192.168.1.10:8080`) or `http://10.0.2.2:8080` on Android Emulator.
