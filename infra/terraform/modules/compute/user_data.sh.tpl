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
aws ecr get-login-password --region ${aws_region} | docker login --username AWS --password-stdin ${registry}
docker pull ${auth_image}:latest
docker pull ${notifications_image}:latest
docker pull n8nio/n8n:latest
docker pull caddy:alpine
docker rm -f ms-01-auth ms-08-notificaciones n8n caddy || true
docker network inspect gymfood >/dev/null 2>&1 || docker network create gymfood

DB_HOST_CLEAN=$(echo "${db_host}" | cut -d: -f1)

docker run -d --name n8n --network gymfood --restart always -p 5678:5678 \
  -e NODE_OPTIONS="--max-old-space-size=384" \
  -e N8N_HOST=0.0.0.0 \
  -e N8N_PORT=5678 \
  -e N8N_PROTOCOL=http \
  -e N8N_SECURE_COOKIE=false \
  -e GENERIC_TIMEZONE=America/Guayaquil \
  -v n8n_data:/home/node/.n8n \
  n8nio/n8n:latest

docker run -d --name ms-08-notificaciones --network gymfood --restart always -p 8088:8088 \
  -e JAVA_TOOL_OPTIONS="-Xmx320m -Xms128m" \
  -e SERVER_PORT=8088 \
  -e N8N_WEBHOOK_URL=http://n8n:5678/webhook/gymfood-notificaciones \
  -e N8N_WEBHOOK_TOKEN=${n8n_token} \
  -e GYMFOOD_INTERNAL_SERVICE_KEY=${internal_service_key} \
  ${notifications_image}:latest

docker run -d --name ms-01-auth --network gymfood --restart always -p 8081:8081 \
  -e JAVA_TOOL_OPTIONS="-Xmx448m -Xms128m" \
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

IMDS_TOKEN=$(curl -fsS -X PUT "http://169.254.169.254/latest/api/token" -H "X-aws-ec2-metadata-token-ttl-seconds: 21600")
PUBLIC_IP=$(curl -fsS -H "X-aws-ec2-metadata-token: $IMDS_TOKEN" http://169.254.169.254/latest/meta-data/public-ipv4)
SSIP_DOMAIN="$(printf '%s' "$PUBLIC_IP" | tr '.' '-').sslip.io"

mkdir -p /home/ec2-user/caddy
cat > /home/ec2-user/caddy/Caddyfile << EOF
$${SSIP_DOMAIN} {
	handle /api/* {
		reverse_proxy http://gymfood-qa-alb-833911226.us-east-1.elb.amazonaws.com
	}
	handle /* {
		reverse_proxy http://gymfood-qa-web-171078600470.s3-website-us-east-1.amazonaws.com {
			header_up Host gymfood-qa-web-171078600470.s3-website-us-east-1.amazonaws.com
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
SCRIPT

chmod +x /home/ec2-user/start-gymfood.sh
chown ec2-user:ec2-user /home/ec2-user/start-gymfood.sh
/home/ec2-user/start-gymfood.sh || echo "Aviso: esperando primer push de imagenes hacia ECR"
