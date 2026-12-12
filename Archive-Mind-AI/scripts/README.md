# Scripts

| Script | Purpose |
|--------|---------|
| `start-all.ps1` | Start AI engine, backend, and frontend in the background with logs in `%TEMP%\archivemind-logs` |
| `stop-all.ps1` | Stop processes listening on the configured ports |
| `health.ps1` | Probe frontend, backend, and AI engine |

## Examples

```powershell
powershell -ExecutionPolicy Bypass -File scripts\start-all.ps1
powershell -ExecutionPolicy Bypass -File scripts\health.ps1
powershell -ExecutionPolicy Bypass -File scripts\stop-all.ps1
```

If port 8010 is occupied, start with a different AI port and pass the matching
`ARCHIVEMIND_AI_URL` to the backend:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\start-all.ps1 -AiPort 8011
```

`start-all.ps1` uses the AI virtual environment when present and falls back to
the `python` on PATH. Maven must be available as `mvn`.
