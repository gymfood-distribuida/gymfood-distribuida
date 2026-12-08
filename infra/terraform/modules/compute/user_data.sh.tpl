#!/bin/bash
set -euxo pipefail
exec > /var/log/gymfood-bootstrap.log 2>&1

dnf install -y docker
systemctl enable --now docker
usermod -aG docker ec2-user

cat > /home/ec2-user/start-gymfood.sh << 'EOF'
#!/bin/bash
set -euxo pipefail
aws ecr get-login-password --region ${aws_region} | docker login --username AWS --password-stdin ${registry}
docker pull ${auth_image}:latest
docker pull ${notifications_image}:latest
docker pull n8nio/n8n:latest
docker rm -f ms-01-auth ms-08-notificaciones n8n || true
docker network inspect gymfood >/dev/null 2>&1 || docker network create gymfood

docker run -d --name n8n --network gymfood --restart always -p 5678:5678 \
  -e N8N_HOST=0.0.0.0 \
  -e N8N_PORT=5678 \
  -e N8N_PROTOCOL=http \
  -e N8N_SECURE_COOKIE=false \
  -e GENERIC_TIMEZONE=America/Guayaquil \
  -v n8n_data:/home/node/.n8n \
  n8nio/n8n:latest

docker run -d --name ms-08-notificaciones --network gymfood --restart always -p 8088:8088 \
  -e SERVER_PORT=8088 \
  -e N8N_WEBHOOK_URL=http://n8n:5678/webhook/gymfood-notificaciones \
  -e N8N_WEBHOOK_TOKEN=${n8n_token} \
  ${notifications_image}:latest

docker run -d --name ms-01-auth --network gymfood --restart always -p 8081:8081 \
  -e SERVER_PORT=8081 \
  -e SPRING_DATASOURCE_URL="jdbc:postgresql://${db_host}:${db_port}/${db_name}?sslmode=require" \
  -e SPRING_DATASOURCE_USERNAME="${db_username}" \
  -e SPRING_DATASOURCE_PASSWORD="${db_password}" \
  -e SPRING_JPA_HIBERNATE_DDL_AUTO=update \
  -e NOTIFICATIONS_SERVICE_URL=http://ms-08-notificaciones:8088/api/notifications/welcome \
  ${auth_image}:latest
EOF

chmod +x /home/ec2-user/start-gymfood.sh
chown ec2-user:ec2-user /home/ec2-user/start-gymfood.sh
/home/ec2-user/start-gymfood.sh || echo "Aviso: esperando primer push de imagenes hacia ECR"
