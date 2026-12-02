# LPU Internet Speed

Consolidates a daily Ookla speed test from three agent PCs. The stack matches the gate attendance system: Spring Boot WAR on Tomcat, Hibernate, PostgreSQL, and an Angular dashboard.

Agent PCs do not run this app. Each one runs `speedtest` and posts the JSON with the script in `agents/`.

## Run

```powershell
copy .env.example .env
docker compose up --build
```

Open http://localhost . Sign in with `admin` / `ChangeMe123!`, then change the password from the header.

The first start creates three agents:

| Code | Development key |
| --- | --- |
| AGENT-01 | `dev-agent-01-change-me` |
| AGENT-02 | `dev-agent-02-change-me` |
| AGENT-03 | `dev-agent-03-change-me` |

Set `AGENT_01_KEY`, `AGENT_02_KEY`, and `AGENT_03_KEY` in `.env` before the first start if these PCs should use private keys. Keys already stored are not overwritten. Use **New key** on the Agent PCs page after that.

Postgres is reachable only from this machine, on host port 5433, so it does not collide with another campus Postgres on 5432. The dashboard and the ingest API are published on port 80.

## Agent PC

Install the [Ookla Speedtest CLI](https://www.speedtest.net/apps/cli) so `speedtest` is on PATH.

Copy `agents/post-speedtest.ps1`, `agents/install-daily-task.ps1`, and `agents/agent.env.example` onto the PC. Save the example as `agent.env`:

```
BASE_URL=http://<this-server>/internet-speed
AGENT_KEY=<key for this PC>
```

Run it once:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\post-speedtest.ps1
```

Schedule it every day at 6:00 AM on that PC's clock:

```powershell
powershell -ExecutionPolicy Bypass -File .\install-daily-task.ps1 -Time 06:00
```

The scheduled task reads `agent.env` beside the script. Results are appended to `speedtest-agent.log`.

Linux agents use `post-speedtest.sh` and `install-daily-cron.sh`. The cron installer takes the hour and minute:

```sh
./install-daily-cron.sh 6 0
```

To post a saved result instead of running a live test, pass `-JsonFile .\sample-ookla-result.json` on Windows, or set `JSON_FILE` before the shell script.

The ingest URL is `POST /internet-speed/api/ingest/reports` with header `X-Agent-Key`. The body is the JSON from `speedtest --format=json`.

## What the dashboard keeps

For the selected Manila date, each active PC contributes its latest post. The download, upload, and latency figures are the average of those latest results. A PC with no post that day is listed as missing. Every post, including retries, stays on the Reports page.
