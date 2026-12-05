# Publishing to HoloMarket from your CI/CD

Push APKs from GitHub Actions (or any CI) with a single `curl` step. Every
accepted build becomes a **review draft** in HoloMarket's moderation queue; a
HoloMarket owner approves it to publish. **No API keys or secrets.**

---

## Endpoint

```
POST https://<public-host>/publish      (e.g. https://public.neotica.id/publish)
Content-Type: multipart/form-data
```

Public — no authentication. Rate-limited (10/min per IP). Max APK 100 MB.

---

## Add the step

```yaml
# …after your release APK is built…
- name: Publish to HoloMarket
  if: github.ref_type == 'tag'
  run: |
    curl -fsS -o /tmp/holomarket-response.txt -w "HTTP %{http_code}\n" \
      -X POST "https://<public-host>/publish" \
      -F "file=@app/build/outputs/apk/release/app-release.apk" \
      -F "repository=${{ github.repository }}" \
      -F "tag=${{ github.ref_name }}"
```

That's it — no `id-token`, no token, no audience, no enrollment.

---

## How it works

1. Your CI uploads the APK (plus optional `repository`, `tag`, `changelog`).
2. HoloMarket parses the APK to read the package name, version, and SDK bounds
   (`min`/`target`/`max`); the owner sees them on the draft. Then:
    - not newer than the published version → `200` no-op;
    - same version already awaiting review → `200` no-op;
    - otherwise → **creates a moderation draft** (`202`).
3. A HoloMarket **owner reviews the draft** in the admin moderation list and
   approves it to publish.

Nothing goes live without owner approval.

---

## Fields

| Field | Required | Notes |
|-------|----------|-------|
| `file` | yes (unless fetching) | The built APK. |
| `repository` | no | Self-reported `owner/repo`, stored as an audit label. Also enables fetch mode. |
| `tag` | no | Release tag. |
| `changelog` | no | Release notes for the version. |
| `title`, `description`, `developer`, `categories`, `screenshots` | no | Used only when creating a **new** app draft. |

**Fetch mode (optional):** omit `file` and send `repository` (and optionally
`tag`) and HoloMarket downloads the APK asset from that GitHub release. Public
repos only. Uploading the file works for private repos.

---

## Responses

| Status | Body | Meaning |
|--------|------|---------|
| `202` | `{ "id": "...", "status": "PENDING" }` | Draft created — awaiting owner review |
| `200` | `{ "created": false, "reason": "version_not_newer", "latest_version_code": N }` | Version isn't newer; nothing to do |
| `200` | `{ "created": false, "reason": "already_pending", "id": "..." }` | Same version already awaiting review |
| `400` | error text | Invalid APK or package mismatch |
| `404` | error text | Fetch mode: no release/APK found |
| `429` | — | Rate limited — retry later |

`202` and `200` are both **successful**; treat the job as green.

---

## Notes

- **No auth, no secrets.** The endpoint is public; every push is moderated.
- **Only newer versions** create drafts; re-runs while a draft is pending are
  no-ops.
- **Private repos:** upload the APK (the default). Fetch mode needs a public
  release.
- `repository` is a self-reported label (not verified) used for auditing.

---

## Troubleshooting

- **`400` package mismatch** — the built APK's `applicationId` doesn't match the
  app's package name.
- **`200` no-op (`version_not_newer`)** — bump `versionCode` in `build.gradle(.kts)`.
- **`200` no-op (`already_pending`)** — the same version is already awaiting
  owner review; no action needed.
- **APK not found** — check the `-F "file=@…"` path matches your release output.
- **`429`** — rate limited; wait and retry.