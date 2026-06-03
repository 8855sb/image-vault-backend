# GitHub Publish Checklist

## Before Commit

- Confirm the upload directory is `image-vault-backend`, not the original extracted project directory.
- Do not copy old `.git`, `.idea`, `target`, log files, local uploads, or real environment files.
- Keep real values only in your local environment variables or private deployment platform.
- Review `.env.example` and make sure it contains placeholders only.
- Run a final search for leaked values:

```bash
git grep -n "AKID\\|secretKey\\|apiKey\\|password\\|SESSION=\\|satoken="
```

## Keys To Rotate

These values appeared in the source zip before cleanup, so they should be considered exposed:

- Tencent COS SecretId and SecretKey
- Aliyun DashScope API Key
- Production database username and password
- Redis host and password
- HTTP Client session cookies

Regenerate them in the corresponding cloud console or application system before using the project again.

## First Push

```bash
git init
git add .
git status
git commit -m "init image vault backend"
git branch -M main
git remote add origin <your-github-repo-url>
git push -u origin main
```

## Interview Notes

- Explain that the project is a learning practice around image asset management, then focus on your own changes and what each design solves.
- Good topics: environment-variable configuration, Redis Session, Sa-Token permissions, team-space authorization, request tracing, image metadata processing, WebSocket collaboration, sharding strategy.
- Be ready to describe what you would improve next: password hashing upgrade, rate limiting, audit logs, CI secret scanning, object storage fallback, and integration tests.
