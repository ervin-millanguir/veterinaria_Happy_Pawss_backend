#!/usr/bin/env bash
set -euo pipefail
CLINIC=/home/ubuntu/happy-paws-cierre-backend/backend/clinica
NODE_ROOT=/home/ubuntu/happy-paws-ep3/backend/nodejs
ENV="$HOME/.happy-paws-clinica.env"
NAME=happy-paws-clinica
if sudo docker container inspect "$NAME" >/dev/null 2>&1; then echo 'Contenedor ya existe; no se reemplaza automáticamente'; exit 1; fi
cd "$NODE_ROOT"
if [ ! -f "$ENV" ]; then
  node --env-file=.env "$CLINIC/scripts/provision.cjs" "$ENV"
fi
chmod 600 "$ENV"
CA=$(node --env-file=.env -e 'process.stdout.write(require("node:path").resolve(process.env.DB_CA_PATH))')
test -f "$CA"
# CA pública de RDS: copia independiente de sólo lectura para el usuario sin privilegios del contenedor.
sudo install -D -m 644 "$CA" /etc/happy-paws/clinica-rds-ca.pem
sudo docker run -d --name "$NAME" --restart unless-stopped --network host --env-file "$ENV" --mount type=bind,source=/etc/happy-paws/clinica-rds-ca.pem,target=/run/rds-ca.pem,readonly happy-paws-clinica:ep3
if ! curl --noproxy '*' -fsS --retry 25 --retry-delay 2 --retry-connrefused http://127.0.0.1:8082/api/v1/clinica/health; then
  sudo docker logs --tail 35 "$NAME"
  sudo docker stop "$NAME"
  exit 1
fi
echo
sudo docker ps --filter name=happy-paws-clinica
