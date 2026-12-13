#!/bin/bash
set -euxo pipefail
exec > /var/log/gymfood-bootstrap.log 2>&1

# Crear 2 GB de swap para evitar OOM-killer
fallocate -l 2G /swapfile || dd if=/dev/zero of=/swapfile bs=1M count=2048
chmod 600 /swapfile
mkswap /swapfile
swapon /swapfile
echo '/swapfile none swap sw 0 0' >> /etc/fstab

dnf install -y docker
systemctl enable --now docker
usermod -aG docker ec2-user

cat > /home/ec2-user/start-gymfood.sh << 'SCRIPT'
#!/bin/bash
set -euxo pipefail

docker network inspect gymfood >/dev/null 2>&1 || docker network create gymfood

docker pull redis:7-alpine
docker pull n8nio/n8n:latest
docker pull caddy:alpine
docker pull postgres:16-alpine

docker rm -f redis n8n caddy || true

docker run -d --name redis --network gymfood --restart always \
  redis:7-alpine

docker run -d --name n8n --network gymfood --restart always -p 5678:5678 \
  -e NODE_OPTIONS="--max-old-space-size=384" \
  -e N8N_HOST=0.0.0.0 \
  -e N8N_PORT=5678 \
  -e N8N_PROTOCOL=http \
  -e N8N_SECURE_COOKIE=false \
  -e GENERIC_TIMEZONE=America/Guayaquil \
  -v n8n_data:/home/node/.n8n \
  n8nio/n8n:latest

IMDS_TOKEN=$(curl -fsS -X PUT "http://169.254.169.254/latest/api/token" -H "X-aws-ec2-metadata-token-ttl-seconds: 21600")
PUBLIC_IP=$(curl -fsS -H "X-aws-ec2-metadata-token: $IMDS_TOKEN" http://169.254.169.254/latest/meta-data/public-ipv4)
SSIP_DOMAIN="$(printf '%s' "$PUBLIC_IP" | tr '.' '-').sslip.io"

mkdir -p /home/ec2-user/caddy
cat > /home/ec2-user/caddy/Caddyfile << EOF
$${SSIP_DOMAIN} {
	handle /api/* {
		reverse_proxy http://${alb_dns}
	}
	handle /* {
		reverse_proxy ${frontend_website_url} {
                        header_up Host ${frontend_host}
                }
	}
}
EOF

docker run -d --name caddy --restart always \
  -p 80:80 -p 443:443 \
  -v /home/ec2-user/caddy/Caddyfile:/etc/caddy/Caddyfile:ro \
  -v caddy_data:/data \
  -v caddy_config:/config \
  caddy:alpine

DB_HOST_CLEAN=$(echo "${db_host}" | cut -d: -f1)

if ! docker run --rm -e PGPASSWORD="${db_password}" -e PGSSLMODE=require postgres:16-alpine \
  psql -h "$DB_HOST_CLEAN" -p "${db_port}" -U "${db_username}" -d "${db_name}" -tAc "SELECT 1 FROM pg_database WHERE datname = 'gymfood_inventory'" | grep -q 1; then
  docker run --rm -e PGPASSWORD="${db_password}" -e PGSSLMODE=require postgres:16-alpine \
    psql -h "$DB_HOST_CLEAN" -p "${db_port}" -U "${db_username}" -d "${db_name}" -c "CREATE DATABASE gymfood_inventory;"
fi

aws ecr get-login-password --region ${aws_region} | docker login --username AWS --password-stdin ${registry}

if docker pull ${notifications_image}:latest; then
  docker rm -f ms-08-notificaciones || true
  docker run -d --name ms-08-notificaciones --network gymfood --restart always -p 8088:8088 \
    -e JAVA_TOOL_OPTIONS="-Xmx256m -Xms128m" \
    -e SERVER_PORT=8088 \
    -e N8N_WEBHOOK_URL=http://n8n:5678/webhook/gymfood-notificaciones \
    -e N8N_WEBHOOK_TOKEN=${n8n_token} \
    -e GYMFOOD_INTERNAL_SERVICE_KEY=${internal_service_key} \
    ${notifications_image}:latest
else
  echo "Aviso: imagen ${notifications_image}:latest aun no disponible en ECR"
fi

if docker pull ${auth_image}:latest; then
  docker rm -f ms-01-auth || true
  docker run -d --name ms-01-auth --network gymfood --restart always -p 8081:8081 \
    -e JAVA_TOOL_OPTIONS="-Xmx384m -Xms128m" \
    -e SERVER_PORT=8081 \
    -e SPRING_PROFILES_ACTIVE=aws \
    -e AWS_REGION=${aws_region} \
    -e AWS_COGNITO_USER_POOL_ID=${cognito_user_pool_id} \
    -e SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI=${cognito_issuer_uri} \
    -e GYMFOOD_ROOT_ADMIN_EMAIL=${root_admin_email} \
    -e GYMFOOD_INTERNAL_SERVICE_KEY=${internal_service_key} \
    -e SPRING_DATASOURCE_URL="jdbc:postgresql://$DB_HOST_CLEAN:${db_port}/${db_name}?sslmode=require" \
    -e SPRING_DATASOURCE_USERNAME="${db_username}" \
    -e SPRING_DATASOURCE_PASSWORD="${db_password}" \
    -e SPRING_JPA_HIBERNATE_DDL_AUTO=update \
    -e NOTIFICATIONS_SERVICE_URL=http://ms-08-notificaciones:8088/api/notifications/welcome \
    -e NOTIFICATIONS_INVITATIONS_URL=http://ms-08-notificaciones:8088/api/internal/invitations/dispatch \
    -e FRONTEND_INVITE_BASE_URL=${frontend_invite_url} \
    ${auth_image}:latest
else
  echo "Aviso: imagen ${auth_image}:latest aun no disponible en ECR"
fi

if docker pull ${catalogo_image}:latest; then
  docker rm -f ms-02-catalogo || true
  docker run -d --name ms-02-catalogo --network gymfood --restart always -p 8082:8082 \
    -e JAVA_TOOL_OPTIONS="-Xmx320m -Xms128m" \
    -e SERVER_PORT=8082 \
    -e AWS_REGION=${aws_region} \
    -e CATALOGO_DYNAMODB_TABLE=${catalogo_table_name} \
    -e CATALOGO_MEDIA_BUCKET=${media_bucket_name} \
    -e REDIS_HOST=redis \
    -e REDIS_PORT=6379 \
    -e SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI=${cognito_issuer_uri} \
    -e GYMFOOD_INTERNAL_SERVICE_KEY=${internal_service_key} \
    ${catalogo_image}:latest
else
  echo "Aviso: imagen ${catalogo_image}:latest aun no disponible en ECR"
fi

if docker pull ${inventario_image}:latest; then
  docker rm -f ms-03-inventario || true
  docker run -d --name ms-03-inventario --network gymfood --restart always -p 8083:8083 \
    -e JAVA_TOOL_OPTIONS="-Xmx320m -Xms128m" \
    -e SERVER_PORT=8083 \
    -e SPRING_DATASOURCE_URL="jdbc:postgresql://$DB_HOST_CLEAN:${db_port}/gymfood_inventory?sslmode=require" \
    -e SPRING_DATASOURCE_USERNAME="${db_username}" \
    -e SPRING_DATASOURCE_PASSWORD="${db_password}" \
    -e REDIS_HOST=redis \
    -e REDIS_PORT=6379 \
    -e SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI=${cognito_issuer_uri} \
    -e NOTIFICATIONS_EXPIRY_URL=http://ms-08-notificaciones:8088/api/internal/inventory/expiring \
    -e GYMFOOD_INTERNAL_SERVICE_KEY=${internal_service_key} \
    ${inventario_image}:latest
else
  echo "Aviso: imagen ${inventario_image}:latest aun no disponible en ECR"
fi
SCRIPT

chmod +x /home/ec2-user/start-gymfood.sh
chown ec2-user:ec2-user /home/ec2-user/start-gymfood.sh
/home/ec2-user/start-gymfood.sh || echo "Aviso: esperando primer push de imagenes hacia ECR"
