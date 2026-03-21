# AuditLog

A lightweight Minecraft staff action logger for Paper/Spigot servers. Every staff action — bans, kicks, gamemode changes, op/deop and logs chat as well — is saved to a local H2 database and sent to a Discord channel as a rich embed in real time.

Made by **3bdoabk**

---

## Features

- Logs ban, kick, gamemode change, op, and deop actions
- **NEW** added a chat logging but it turned off in config (you can turn on in `config.yml`) 
- Detects gamemode changes from F3+F4, `/gamemode`, and console
- Correctly identifies the staff member who performed each action
- Skips duplicate kick entries when a ban is the cause
- Sends color-coded Discord embeds instantly (async, no server lag)
- Persistent H2 database — logs survive server restarts
- In-game `/auditlog` command with filtering and tab completion

---

## Requirements

- Paper or Spigot 1.13+
- Java 17+
- H2 dependency shaded into the jar (included in build)

---

## Installation

1. Drop `AuditLog.jar` into your `/plugins` folder
2. Start the server once to generate `config.yml`
3. Add your Discord webhook URL to `config.yml`
4. Restart the server

---

## Configuration

```yaml
# plugins/AuditLog/config.yml

discord:
  webhook-url: "https://discord.com/api/webhooks/..."

log:
  ban: true
  kick: true
  mute: true
  gamemode: true
  teleport: false   # disabled by default — noisy on most servers
  chat: false

query:
  default-limit: 10
```

---

## Commands

| Command | Description |
|---|---|
| `/auditlog` | Show last 10 entries |
| `/auditlog target <name>` | Filter by target player |
| `/auditlog staff <name>` | Filter by staff member |
| `/auditlog action <type>` | Filter by action type |
| `/auditlog limit <n>` | Change result count (max 100) |
| `/auditlog help` | Show help |

Flags can be combined:
```
/auditlog target Steve action BAN limit 5
```

### Action types

| Type | Trigger |
|---|---|
| `BAN` | `/ban <player> [reason]` from player or console |
| `KICK` | `/kick <player>` — skipped if caused by a ban |
| `GAMEMODE_CHANGE` | F3+F4, `/gamemode`, `/gm`, `/gmc`, `/gms` |
| `OP` | `/op <player>` from player or console |
| `DEOP` | `/deop <player>` from player or console |
| `TP` | Command-based teleport (disabled by default) |
| `CHAT` | It logs every Staff who typed in chat (regular or staff) | 

---

## Permissions

| Permission | Description | Default |
|---|---|---|
| `auditlog.view` | Access to `/auditlog` | OP |

---

## Discord Embeds

Each action sends a color-coded embed:

- 🟢 Green — low severity (gamemode, teleport, CHAT)
- 🟠 Orange — medium severity (kick, mute, op, deop)
- 🔴 Red — high severity (ban)

Embeds include staff name, target name, detail, before/after state, and timestamp.

---

## Building

```bash
git clone https://github.com/AbdelrahmanM1/AuditLogPlugin
cd AuditLogPlugin
mvn clean package
```

The shaded jar will be in `/target/auditlog-1.0-SNAPSHOT.jar`.

---

## License

MIT License — free to use, modify, and distribute.
