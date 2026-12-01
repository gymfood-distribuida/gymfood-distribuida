data "aws_ami" "amazon_linux" {
  most_recent = true
  owners      = ["amazon"]
  filter {
    name   = "name"
    values = ["al2023-ami-*-x86_64"]
  }
}

# 1. Bastion Host en subred pública (usa la llave vockey de AWS Academy)
resource "aws_instance" "bastion" {
  ami                         = data.aws_ami.amazon_linux.id
  instance_type               = "t3.micro"
  subnet_id                   = var.public_subnet_ids[0]
  vpc_security_group_ids      = [var.bastion_sg_id]
  key_name                    = "vockey"
  associate_public_ip_address = true

  tags = { Name = "${var.project_name}-${var.environment}-bastion" }
}

# 2. Application Load Balancer (Multi-AZ público)
resource "aws_lb" "main" {
  name               = "${var.project_name}-${var.environment}-alb"
  internal           = false
  load_balancer_type = "application"
  security_groups    = [var.alb_sg_id]
  subnets            = var.public_subnet_ids

  tags = { Name = "${var.project_name}-${var.environment}-alb" }
}

# 3. Target Group principal (puerto 8080 para web-angular)
resource "aws_lb_target_group" "api_tg" {
  name     = "${var.project_name}-${var.environment}-api-tg"
  port     = 8080
  protocol = "HTTP"
  vpc_id   = var.vpc_id

  health_check {
    path                = "/"
    interval            = 15
    timeout             = 5
    healthy_threshold   = 2
    unhealthy_threshold = 3
    matcher             = "200-404"
  }
}

resource "aws_lb_listener" "http" {
  load_balancer_arn = aws_lb.main.arn
  port              = 80
  protocol          = "HTTP"

  default_action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.api_tg.arn
  }
}

# 4. Launch Template con Docker + Docker Compose + Buildx + 20GB disco
resource "aws_launch_template" "app_lt" {
  name_prefix   = "${var.project_name}-${var.environment}-lt-"
  image_id      = data.aws_ami.amazon_linux.id
  instance_type = "t3.medium"
  key_name      = "vockey"

  vpc_security_group_ids = [var.app_sg_id]

  block_device_mappings {
    device_name = "/dev/xvda"
    ebs {
      volume_size = 20
      volume_type = "gp3"
    }
  }

  iam_instance_profile {
    name = "LabInstanceProfile"
  }

  user_data = base64encode(<<-SCRIPT
    #!/bin/bash
    dnf update -y
    dnf install -y docker git
    systemctl enable --now docker
    usermod -aG docker ec2-user

    mkdir -p /usr/local/lib/docker/cli-plugins
    curl -SL https://github.com/docker/compose/releases/latest/download/docker-compose-linux-x86_64 -o /usr/local/lib/docker/cli-plugins/docker-compose
    curl -SL https://github.com/docker/buildx/releases/download/v0.19.3/buildx-v0.19.3.linux-amd64 -o /usr/local/lib/docker/cli-plugins/docker-buildx
    chmod +x /usr/local/lib/docker/cli-plugins/docker-compose /usr/local/lib/docker/cli-plugins/docker-buildx

    TOKEN=$(curl -s -X PUT "http://169.254.169.254/latest/api/token" -H "X-aws-ec2-metadata-token-ttl-seconds: 21600")
    PUBLIC_IP=$(curl -s -H "X-aws-ec2-metadata-token: $TOKEN" http://169.254.169.254/latest/meta-data/public-ipv4)

    cd /home/ec2-user
    git clone -b ${var.environment == "prod" ? "main" : var.environment} https://github.com/gymfood-distribuida/gymfood-distribuida.git
    cd gymfood-distribuida

    printf "POSTGRES_DB=gymfood_auth\nPOSTGRES_USER=gymfood_user\nPOSTGRES_PASSWORD=gymfood_pass\nPUBLIC_URL=http://%s:5678\nN8N_WEBHOOK_URL=http://n8n:5678/webhook/gymfood-notificaciones\nN8N_WEBHOOK_TOKEN=gf_sec_2026_89a7f6d5c4b3a2e1\n" "$PUBLIC_IP" > .env

    docker compose up -d --build
  SCRIPT
  )

  tag_specifications {
    resource_type = "instance"
    tags          = { Name = "${var.project_name}-${var.environment}-app-node" }
  }
}

# 5. Auto Scaling Group (Health check EC2 con 10 min de gracia para el build de Docker)
resource "aws_autoscaling_group" "app_asg" {
  name                      = "${var.project_name}-${var.environment}-asg"
  desired_capacity          = var.min_size
  min_size                  = var.min_size
  max_size                  = var.max_size
  vpc_zone_identifier       = var.public_subnet_ids
  target_group_arns         = [aws_lb_target_group.api_tg.arn]
  health_check_type         = "EC2"
  health_check_grace_period = 600

  launch_template {
    id      = aws_launch_template.app_lt.id
    version = "$Latest"
  }
}