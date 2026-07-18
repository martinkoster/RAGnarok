#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
COMPOSE_FILE="$PROJECT_ROOT/docker/docker-compose.yml"

# ── Verify Docker Desktop is running ─────────────────────────────────────────
if ! docker info > /dev/null 2>&1; then
  echo "ERROR: Docker Desktop is not running. Nothing to stop."
  exit 1
fi

echo "==> Stopping RAGnarok stack..."
docker compose -f "$COMPOSE_FILE" down

echo ""
echo "==> All containers stopped. Volumes (postgres_data, qdrant_data, ollama_data) are preserved."
echo "    To also remove all volumes and wipe stored data, run:"
echo "    docker compose -f docker/docker-compose.yml down --volumes"
