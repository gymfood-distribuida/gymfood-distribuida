data "aws_ami" "amazon_linux" {
  most_recent = true
  owners      = ["amazon"]
  filter {
    name   = "name"
    values = ["al2023-ami-*-x86_64"]
  }
}

resource "aws_instance" "bastion" {
  ami                         = data.aws_ami.amazon_linux.id
  instance_type               = "t3.micro"
  subnet_id                   = var.public_subnet_ids[0]
  vpc_security_group_ids      = [var.bastion_sg_id]
  key_name                    = "vockey"
  associate_public_ip_address = true

  tags = { Name = "${var.project_name}-${var.environment}-bastion" }
}

resource "aws_lb" "main" {
  name               = "${var.project_name}-${var.environment}-alb"
  internal           = false
  load_balancer_type = "application"
  security_groups    = [var.alb_sg_id]
  subnets            = var.public_subnet_ids

  tags = { Name = "${var.project_name}-${var.environment}-alb" }
}

resource "aws_lb_target_group" "auth" {
  name     = "${var.project_name}-${var.environment}-auth-tg"
  port     = 8081
  protocol = "HTTP"
  vpc_id   = var.vpc_id

  health_check {
    path                = "/actuator/health"
    interval            = 30
    timeout             = 5
    healthy_threshold   = 2
    unhealthy_threshold = 3
    matcher             = "200"
  }
}

resource "aws_lb_target_group" "notifications" {
  name     = "${var.project_name}-${var.environment}-ntf-tg"
  port     = 8088
  protocol = "HTTP"
  vpc_id   = var.vpc_id

  health_check {
    path                = "/actuator/health"
    interval            = 30
    timeout             = 5
    healthy_threshold   = 2
    unhealthy_threshold = 3
    matcher             = "200"
  }
}

resource "aws_lb_target_group" "catalogo" {
  name     = "${var.project_name}-${var.environment}-catalogo-tg"
  port     = 8082
  protocol = "HTTP"
  vpc_id   = var.vpc_id

  health_check {
    path                = "/actuator/health"
    interval            = 30
    timeout             = 5
    healthy_threshold   = 2
    unhealthy_threshold = 3
    matcher             = "200"
  }
}

resource "aws_lb_target_group" "inventario" {
  name     = "${var.project_name}-${var.environment}-inventario-tg"
  port     = 8083
  protocol = "HTTP"
  vpc_id   = var.vpc_id

  health_check {
    path                = "/actuator/health"
    interval            = 30
    timeout             = 5
    healthy_threshold   = 2
    unhealthy_threshold = 3
    matcher             = "200"
  }
}

resource "aws_lb_listener" "http" {
  load_balancer_arn = aws_lb.main.arn
  port              = 80
  protocol          = "HTTP"

  default_action {
    type = "fixed-response"
    fixed_response {
      content_type = "application/json"
      message_body = "{\"service\":\"gymfood-api\"}"
      status_code  = "200"
    }
  }
}

# Expone /api/auth/* y /api/admin/* en el ALB; /api/internal/* queda restringido a la red interna Docker
resource "aws_lb_listener_rule" "auth" {
  listener_arn = aws_lb_listener.http.arn
  priority     = 10

  action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.auth.arn
  }

  condition {
    path_pattern {
      values = ["/api/auth", "/api/auth/*", "/api/admin", "/api/admin/*"]
    }
  }
}

resource "aws_lb_listener_rule" "notifications" {
  listener_arn = aws_lb_listener.http.arn
  priority     = 20

  action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.notifications.arn
  }

  condition {
    path_pattern {
      values = ["/api/notifications", "/api/notifications/*"]
    }
  }
}

resource "aws_lb_listener_rule" "catalogo" {
  listener_arn = aws_lb_listener.http.arn
  priority     = 15

  action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.catalogo.arn
  }

  condition {
    path_pattern {
      values = ["/api/v1/catalogo", "/api/v1/catalogo/*"]
    }
  }
}

resource "aws_lb_listener_rule" "inventario" {
  listener_arn = aws_lb_listener.http.arn
  priority     = 25

  action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.inventario.arn
  }

  condition {
    path_pattern {
      values = ["/api/v1/inventario", "/api/v1/inventario/*"]
    }
  }
}

resource "aws_launch_template" "app_lt" {
  name_prefix   = "${var.project_name}-${var.environment}-lt-"
  image_id      = data.aws_ami.amazon_linux.id
  instance_type = var.instance_type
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

  user_data = base64encode(templatefile("${path.module}/user_data.sh.tpl", {
    aws_region           = var.aws_region
    registry             = split("/", var.auth_image)[0]
    auth_image           = var.auth_image
    notifications_image  = var.notifications_image
    catalogo_image       = var.catalogo_image
    inventario_image     = var.inventario_image
    catalogo_table_name  = var.catalogo_table_name
    media_bucket_name    = var.media_bucket_name
    db_host              = var.db_host
    db_port              = var.db_port
    db_name              = var.db_name
    db_username          = var.db_username
    db_password          = var.db_password
    n8n_token            = var.n8n_webhook_token
    cognito_user_pool_id = var.cognito_user_pool_id
    cognito_issuer_uri   = var.cognito_issuer_uri
    alb_dns              = aws_lb.main.dns_name
    frontend_website_url = var.frontend_website_url
    frontend_host        = replace(var.frontend_website_url, "http://", "")
    frontend_invite_url  = "${var.frontend_website_url}/invitation/accept"
    root_admin_email     = var.root_admin_email
    internal_service_key = var.internal_service_key
  }))

  tag_specifications {
    resource_type = "instance"
    tags          = { Name = "${var.project_name}-${var.environment}-app-node" }
  }
}

resource "aws_autoscaling_group" "app_asg" {
  name                      = "${var.project_name}-${var.environment}-asg"
  desired_capacity          = var.desired_capacity
  min_size                  = var.min_size
  max_size                  = var.max_size
  vpc_zone_identifier       = var.public_subnet_ids
  target_group_arns         = [aws_lb_target_group.auth.arn, aws_lb_target_group.notifications.arn, aws_lb_target_group.catalogo.arn, aws_lb_target_group.inventario.arn]
  health_check_type         = "EC2"
  health_check_grace_period = 400

  launch_template {
    id      = aws_launch_template.app_lt.id
    version = "$Latest"
  }
}