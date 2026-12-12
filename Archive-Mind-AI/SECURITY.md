# Security Policy

ArchiveMind AI handles cultural-heritage and archival material that may be
sensitive, restricted, or legally protected. Security reports are taken
seriously.

## Supported versions

| Version | Supported |
|---------|-----------|
| 1.0.x   | Yes       |

## Reporting a vulnerability

Do not open a public issue for security problems. Report privately to the
maintainer:

- GitHub: [@Njbalamani](https://github.com/Njbalamani)
- Repository: [ARCHIVE-MIND-AI](https://github.com/Njbalamani/ARCHIVE-MIND-AI)

Include a description, reproduction steps, affected component, and any
suggested remediation. You will receive an acknowledgement as soon as
possible. Please allow reasonable time for a fix before public disclosure.

## Security model

- Authentication uses stateless JWT bearer tokens (HS256, configurable TTL).
- Role-based authorization is enforced at the HTTP layer (`ADMIN`, `CURATOR`,
  `ARCHIVIST`, `RESEARCHER`, `PUBLIC_VISITOR`) and in service-level visibility
  checks for artifacts and collections.
- Public read endpoints expose only artifacts flagged `publicVisible` and
  collections with public sensitivity.
- Uploads are size-limited (200 MB), extension blocklisted, hashed with
  SHA-256, and stored content-addressed outside the web root.
- The download endpoint authorizes the requesting principal before streaming
  bytes and always resolves the stored object from its content hash.
- Audit records capture actor, action, entity, IP address, and timestamp for
  privileged mutations.

## Deployment hardening checklist

1. Replace `ARCHIVEMIND_JWT_SECRET` with a random value of at least 32 bytes.
2. Change every demo password or disable demo data with
   `ARCHIVEMIND_DEMO_DATA=false` before exposing an instance.
3. Terminate TLS at the reverse proxy; never serve authenticated traffic over
   plain HTTP on the public internet.
4. Restrict PostgreSQL and Redis to the private container network.
5. Mount object storage on durable, backed-up media.
6. Review CORS origins and set them to exact production hosts.
7. Run `docker compose` images with a non-root user where the base image allows.
8. Keep dependencies patched and re-run the validation commands in
   `docs/TESTING.md`.

## Known limitations

The bundled AI engines are deterministic baselines (`production_validated =
false`). They must not be used to assert authenticity, authorship, provenance,
or legal status. OCR and handwriting recognition are only active when their
optional runtimes are installed; the service reports capability honestly rather
than fabricating results.
