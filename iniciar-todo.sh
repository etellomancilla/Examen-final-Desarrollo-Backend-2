#!/usr/bin/env bash
# Levanta los 4 microservicios y el API Gateway de PetSalud (macOS / Linux).
# Uso: ./iniciar-todo.sh                 levanta los que no estén corriendo (compila si faltan los .jar)
#      ./iniciar-todo.sh ms-fidelizacion  levanta solo ese servicio
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p logs .pids

if [ -z "${JWT_SECRET:-}" ]; then
  if [ -f .pids/jwt-secret ]; then
    # Servicios ya en ejecución: se reutiliza la misma clave para que acepten los mismos tokens
    JWT_SECRET="$(cat .pids/jwt-secret)"
  else
    # Clave aleatoria para esta ejecución: todos los servicios comparten la misma.
    JWT_SECRET="$(openssl rand -base64 48)"
    echo "JWT_SECRET no definido: se generó una clave aleatoria para esta ejecución."
  fi
fi
export JWT_SECRET
(umask 077; printf '%s' "$JWT_SECRET" > .pids/jwt-secret)

SERVICIOS=("ms-usuarios:8081" "ms-clinica:8082" "ms-comercial:8083" "ms-fidelizacion:8084" "api-gateway:8080")
if [ $# -gt 0 ]; then
  SERVICIOS=($(printf '%s\n' "${SERVICIOS[@]}" | grep "^$1:"))
fi

for s in "${SERVICIOS[@]}"; do
  nombre="${s%%:*}"
  if ! ls "$nombre"/target/"$nombre"-*-exec.jar >/dev/null 2>&1; then
    echo "Compilando el proyecto (sin pruebas)..."
    ./mvnw -q -DskipTests package
    break
  fi
done

for s in "${SERVICIOS[@]}"; do
  nombre="${s%%:*}"; puerto="${s##*:}"
  if [ -f ".pids/$nombre" ] && kill -0 "$(cat ".pids/$nombre")" 2>/dev/null; then
    echo "$nombre ya está en ejecución (puerto $puerto)"; continue
  fi
  nohup java -jar "$nombre"/target/"$nombre"-*-exec.jar > "logs/$nombre.log" 2>&1 &
  echo $! > ".pids/$nombre"
  echo "Iniciando $nombre en el puerto $puerto (log: logs/$nombre.log)"
done

echo "Esperando que los servicios respondan..."
for s in "${SERVICIOS[@]}"; do
  nombre="${s%%:*}"; puerto="${s##*:}"
  for _ in $(seq 1 60); do
    if curl -fs "http://localhost:$puerto/actuator/health" >/dev/null 2>&1; then echo "  $nombre: UP"; break; fi
    sleep 1
  done
done

cat <<TXT

PetSalud en ejecución
  API Gateway (único punto de entrada): http://localhost:8080/api
  Swagger UI unificado:                 http://localhost:8080/swagger-ui.html
Para detener: ./detener-todo.sh
TXT
