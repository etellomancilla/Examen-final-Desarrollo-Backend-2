#!/usr/bin/env bash
# Detiene los servicios iniciados con iniciar-todo.sh
# Uso: ./detener-todo.sh                 detiene todos
#      ./detener-todo.sh ms-fidelizacion  detiene solo ese servicio (por ejemplo, para probar la resiliencia)
cd "$(dirname "$0")"
patron="${1:-*}"
for f in .pids/$patron; do
  [ -f "$f" ] || continue
  pid="$(cat "$f")"
  if kill "$pid" 2>/dev/null; then echo "Detenido $(basename "$f") (pid $pid)"; fi
  rm -f "$f"
done
# Sin servicios en ejecución se descarta la clave de la sesión
if [ -z "$(ls .pids 2>/dev/null | grep -v jwt-secret)" ]; then rm -f .pids/jwt-secret; fi
