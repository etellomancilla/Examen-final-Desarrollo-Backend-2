#!/usr/bin/env bash
# Detiene los servicios iniciados con iniciar-todo.sh
cd "$(dirname "$0")"
for f in .pids/*; do
  [ -f "$f" ] || continue
  pid="$(cat "$f")"
  if kill "$pid" 2>/dev/null; then echo "Detenido $(basename "$f") (pid $pid)"; fi
  rm -f "$f"
done
