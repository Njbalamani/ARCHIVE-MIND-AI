# Contributing to ArchiveMind AI

Thank you for helping improve open digital-archiving infrastructure.

## Development setup

```bash
git clone https://github.com/Njbalamani/ARCHIVE-MIND-AI.git
cd ARCHIVE-MIND-AI/Archive-Mind-AI
```

Run the three services described in [README.md](README.md):

- backend: Spring Boot 3.4 on Java 21, port `18090`
- frontend: React 18 + Vite + TypeScript, dev port `5173`
- ai-engine: FastAPI on Python 3.12, default port `8010`

## Branching and commits

- Work from `main` in a feature branch when collaborating.
- Use conventional, scoped commit messages, for example
  `feat(search): add language filter`.
- Keep pull requests focused and describe the problem, approach, and tests.

## Code standards

- Java: four-space indentation, constructor injection, `@Transactional` on
  service mutations, no secrets in source.
- TypeScript: strict mode, typed API models, no `any` unless unavoidable.
- Python: type hints on public functions, deterministic output, truthful
  capability reporting.
- Documentation: Markdown, Mermaid for diagrams, relative links.

## Tests

```bash
# AI contract tests
cd ai-engine
python -m pytest -q

# Frontend production build (also acts as a type check)
cd frontend
npm install
npm run build

# Backend build/tests
cd backend
mvn test
```

Integration and security scripts live in `tests/`. Run them against a live
backend and document any environment limitations.

## Reporting issues

Include the service, version, reproduction steps, expected and actual output,
and relevant logs with secrets removed.

## License

By contributing you agree that your work is licensed under the repository MIT
license and copyright line `Copyright (c) 2026 N J Bala Manikantan`.
