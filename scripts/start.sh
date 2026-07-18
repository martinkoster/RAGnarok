#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
COMPOSE_FILE="$PROJECT_ROOT/docker/docker-compose.yml"

# ── Verify Docker Desktop is running ─────────────────────────────────────────
if ! docker info > /dev/null 2>&1; then
  echo "ERROR: Docker Desktop is not running. Please start it and try again."
  exit 1
fi

echo "==> Building application JARs..."
cd "$PROJECT_ROOT"
./gradlew :llm-service:bootJar \
          :document-ingestion-service:bootJar \
          :ragnarok-service:bootJar \
          --no-daemon -q

echo "==> Starting RAGnarok stack..."
docker compose -f "$COMPOSE_FILE" up --build -d

echo ""
echo "==> Waiting for infrastructure to become healthy..."
for svc in ollama qdrant postgres; do
  printf "    Waiting for %s..." "$svc"
  until [ "$(docker compose -f "$COMPOSE_FILE" ps -q "$svc" 2>/dev/null | xargs docker inspect --format='{{.State.Health.Status}}' 2>/dev/null)" = "healthy" ]; do
    sleep 2
    printf "."
  done
  echo " OK"
done

echo ""
echo "==> Pulling required Ollama models (skipped if already present)..."
docker compose -f "$COMPOSE_FILE" exec ollama ollama pull nomic-embed-text
docker compose -f "$COMPOSE_FILE" exec ollama ollama pull llama3.2

echo ""
echo "==> Stack is up. Service endpoints:"
echo "    Admin Dashboard         http://localhost:4200"
echo "    RAGnarok query API      http://localhost:8080"
echo "    RAGnarok Swagger UI     http://localhost:8080/swagger-ui.html"
echo "    Ingestion API           http://localhost:8081"
echo "    Ingestion Swagger UI    http://localhost:8081/swagger-ui.html"
echo "    LLM service             http://localhost:8082"
echo "    Qdrant dashboard        http://localhost:6333/dashboard"
echo "    PostgreSQL              localhost:5432  (db: ragnarok, user: ragnarok)"
echo "    Ollama                  http://localhost:11434"
echo ""
echo "    Run './scripts/stop.sh' to shut everything down."
