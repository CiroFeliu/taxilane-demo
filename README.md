# Taxilane demo: three agents, one backend

A small Spring Boot API over Postgres for running several AI coding agents on the same project at once, with and without [Taxilane](https://github.com/CiroFeliu/Taxilane).

## The problem it shows

The `compose.yaml` publishes fixed ports and names its project, as many real projects do. Two agents in two worktrees that run `docker compose up --build` don't get two stacks: the second one recreates the first one's containers, and the first agent ends up testing the second agent's code on `localhost:8080`, without any error.

With Taxilane, the repository declares once what each worktree needs in `.taxilane.json`:

```json
{
  "copy": ["/.env"],
  "providers": {
    "docker-compose": { "portVariables": ["DB_PORT", "API_PORT"] },
    "maven": { "mavenMaxHeap": "1g" }
  }
}
```

Every worktree then gets its copy of `.env`, its own `COMPOSE_PROJECT_NAME`, its own free `DB_PORT` and `API_PORT`, and Maven builds bounded to 1 GB.

## Requirements

- Docker with Compose.
- [Taxilane](https://github.com/CiroFeliu/Taxilane#installation) with the `taxilane` command.
- An agent such as [Claude Code](https://claude.com/claude-code).
- A JDK 25 or later for `./mvnw test`, which every task asks the agent to run. The API itself is built inside Docker and `./mvnw` downloads Maven.

## Running it

```bash
git clone https://github.com/CiroFeliu/taxilane-demo.git
cd taxilane-demo
cp .env.example .env
```

Add the folder as a project in the Taxilane app, or with `taxilane project add`. Claude Code only runs the hooks in the repository's `.claude/settings.json` once you trust the folder: run `claude` there once, accept the trust dialog and exit. Those hooks make `claude --worktree` create its worktrees through Taxilane, so start one session per task, each in its own terminal:

```bash
claude --worktree search "Do the task in tasks/search.md"
claude --worktree pagination "Do the task in tasks/pagination.md"
claude --worktree health "Do the task in tasks/health.md"
```

Each session brings up its own stack; `docker compose ls` lists one project per worktree, and the Taxilane app shows which agent is working, which one is waiting for you and which one is done. When a task is merged, `taxilane clean --yes --down-compose-projects` removes its worktree and takes its stack down.

To throw the demo's worktrees away without merging them, remove each one and then take down the stacks they leave running:

```bash
taxilane remove search --force --force-delete-branch
taxilane remove pagination --force --force-delete-branch
taxilane remove health --force --force-delete-branch
taxilane compose down --volumes
taxilane compose prune --yes
```

Without Claude Code, create the worktrees with `taxilane new <task>` and load their variables with `eval "$(taxilane env)"` before `docker compose up -d --build`.

## Without Taxilane

The `without-taxilane` branch has no `.taxilane.json` and no Taxilane hooks: `claude --worktree` creates plain Git worktrees, starting from that branch and with a copy of `.env`. Switch to it and run the same three sessions to see the agents step on each other:

```bash
git switch without-taxilane
claude --worktree search "Do the task in tasks/search.md"
claude --worktree pagination "Do the task in tasks/pagination.md"
claude --worktree health "Do the task in tasks/health.md"
```

They leave their worktrees in `.claude/worktrees/` and their containers under the shared `bookshelf` project; once the sessions have ended, take down every project `docker compose ls` lists for them (`docker compose -p bookshelf down --volumes`) and remove each worktree with `git worktree remove --force .claude/worktrees/<task>`.

If you installed Taxilane's hooks for every repository (`taxilane hooks install`), the worktrees are still created through Taxilane, but without `.taxilane.json` they get no ports or Compose project of their own, so the agents collide just the same.

## The API

| Endpoint | What it does |
|---|---|
| `GET /books?page=0&size=10` | One page of books as `{"items": [...], "page", "size", "total"}`; `page` from 0, `size` 1 to 50 (default 10), otherwise 400 |
| `GET /books/{id}` | One book, or 404 |
| `POST /books` | Adds a book (`title`, `author`, `publishedYear`) |

The tasks in `tasks/` add search, pagination and a health endpoint.

## License

[MIT](./LICENSE)
