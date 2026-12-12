package com.gymfood.auth.infrastructure.config;

import com.gymfood.auth.application.service.InvitationSagaService;
import com.gymfood.auth.application.service.InvitationSagaTxHelper;
import com.gymfood.auth.application.service.LoginUserService;
import com.gymfood.auth.application.service.ProfileSyncAndRevocationService;
import com.gymfood.auth.application.service.RegisterUserService;
import com.gymfood.auth.application.service.RootAdminBootstrapService;
import com.gymfood.auth.domain.port.in.LoginUserUseCase;
import com.gymfood.auth.domain.port.in.RegisterUserUseCase;
import com.gymfood.auth.domain.port.out.AuditLogPort;
import com.gymfood.auth.domain.port.out.EventDispatchStrategy;
import com.gymfood.auth.domain.port.out.IdentityProviderPort;
import com.gymfood.auth.domain.port.out.InvitationNotificationPort;
import com.gymfood.auth.domain.port.out.NotificationPort;
import com.gymfood.auth.domain.port.out.PasswordEncoderPort;
import com.gymfood.auth.domain.port.out.TokenProviderPort;
import com.gymfood.auth.domain.port.out.UserRepositoryPort;
import com.gymfood.auth.infrastructure.adapter.out.event.InvitationNotificationHttpAdapter;
import com.gymfood.auth.infrastructure.adapter.out.event.NotificationHttpAdapter;
import com.gymfood.auth.infrastructure.adapter.out.event.WelcomeEventDispatchStrategy;
import com.gymfood.auth.infrastructure.adapter.out.identity.CognitoIdentityAdapter;
import com.gymfood.auth.infrastructure.adapter.out.identity.LocalIdentityAdapter;
import com.gymfood.auth.infrastructure.adapter.out.persistence.AuditLogJpaRepository;
import com.gymfood.auth.infrastructure.adapter.out.persistence.AuditLogPersistenceAdapter;
import com.gymfood.auth.infrastructure.adapter.out.persistence.UserInvitationJpaRepository;
import com.gymfood.auth.infrastructure.adapter.out.persistence.UserJpaRepository;
import com.gymfood.auth.infrastructure.adapter.out.persistence.UserPersistenceAdapter;
import com.gymfood.auth.infrastructure.adapter.out.security.BcryptPasswordAdapter;
import com.gymfood.auth.infrastructure.adapter.out.security.JwtService;
import com.gymfood.auth.infrastructure.adapter.out.security.JwtTokenAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.List;

@Configuration
public class BeanConfiguration {

    private static final Logger log = LoggerFactory.getLogger(BeanConfiguration.class);

    @Bean
    public JwtService jwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration}") long expiration
    ) {
        return new JwtService(secret, expiration);
    }

    @Bean
    public TokenProviderPort tokenProviderPort(JwtService jwtService) {
        return new JwtTokenAdapter(jwtService);
    }

    @Bean
    public PasswordEncoderPort passwordEncoderPort(PasswordEncoder passwordEncoder) {
        return new BcryptPasswordAdapter(passwordEncoder);
    }

    @Bean
    public UserRepositoryPort userRepositoryPort(UserJpaRepository repository) {
        return new UserPersistenceAdapter(repository);
    }

    @Bean
    public AuditLogPort auditLogPort(AuditLogJpaRepository repository) {
        return new AuditLogPersistenceAdapter(repository);
    }

    @Bean
    @Profile("aws")
    public CognitoIdentityProviderClient cognitoClient(@Value("${aws.region:us-east-1}") String region) {
        return CognitoIdentityProviderClient.builder()
                .region(Region.of(region))
                .build();
    }

    @Bean
    @Profile("aws")
    public IdentityProviderPort awsIdentityProviderPort(
            CognitoIdentityProviderClient cognitoClient,
            @Value("${aws.cognito.user-pool-id}") String userPoolId
    ) {
        return new CognitoIdentityAdapter(cognitoClient, userPoolId);
    }

    @Bean
    @Profile("!aws")
    public IdentityProviderPort localIdentityProviderPort() {
        return new LocalIdentityAdapter();
    }

    @Bean
    public NotificationPort notificationPort(
            RestClient.Builder restClientBuilder,
            @Value("${notifications.service.url}") String notificationsUrl
    ) {
        return new NotificationHttpAdapter(restClientBuilder, notificationsUrl);
    }

    @Bean
    public InvitationNotificationPort invitationNotificationPort(
            RestClient.Builder restClientBuilder,
            @Value("${notifications.invitations.url}") String invitationsUrl,
            @Value("${gymfood.internal.service-key}") String internalServiceKey
    ) {
        return new InvitationNotificationHttpAdapter(restClientBuilder, invitationsUrl, internalServiceKey);
    }

    @Bean
    public EventDispatchStrategy welcomeEventDispatchStrategy(NotificationPort notificationPort) {
        return new WelcomeEventDispatchStrategy(notificationPort);
    }

    @Bean
    public RegisterUserUseCase registerUserUseCase(
            UserRepositoryPort users,
            PasswordEncoderPort passwords,
            TokenProviderPort tokens,
            List<EventDispatchStrategy> strategies
    ) {
        return new RegisterUserService(users, passwords, tokens, strategies);
    }

    @Bean
    public LoginUserUseCase loginUserUseCase(
            UserRepositoryPort users,
            PasswordEncoderPort passwords,
            TokenProviderPort tokens
    ) {
        return new LoginUserService(users, passwords, tokens);
    }

    @Bean
    public InvitationSagaTxHelper invitationSagaTxHelper(
            UserInvitationJpaRepository invitations,
            UserRepositoryPort users
    ) {
        return new InvitationSagaTxHelper(invitations, users);
    }

    @Bean
    public InvitationSagaService invitationSagaService(
            UserInvitationJpaRepository invitations,
            UserRepositoryPort users,
            IdentityProviderPort identityProvider,
            InvitationNotificationPort invitationNotificationPort,
            AuditLogPort auditLog,
            InvitationSagaTxHelper txHelper,
            @Value("${gymfood.invitations.frontend-base-url}") String frontendBaseUrl,
            @Value("${gymfood.invitations.jefe-ttl-hours:2}") long jefeTtlHours,
            @Value("${gymfood.invitations.empleado-ttl-hours:24}") long empleadoTtlHours,
            @Value("${gymfood.invitations.processing-timeout-seconds:120}") long processingTimeoutSeconds,
            @Value("${gymfood.invitations.max-attempts:3}") int maxAttempts
    ) {
        return new InvitationSagaService(
                invitations,
                users,
                identityProvider,
                invitationNotificationPort,
                auditLog,
                txHelper,
                frontendBaseUrl,
                jefeTtlHours,
                empleadoTtlHours,
                processingTimeoutSeconds,
                maxAttempts
        );
    }

    @Bean
    public ProfileSyncAndRevocationService profileSyncAndRevocationService(
            UserRepositoryPort users,
            IdentityProviderPort identityProvider,
            AuditLogPort auditLog
    ) {
        return new ProfileSyncAndRevocationService(users, identityProvider, auditLog);
    }

    @Bean
    public RootAdminBootstrapService rootAdminBootstrapService(
            UserRepositoryPort users,
            IdentityProviderPort identityProvider,
            AuditLogPort auditLog,
            @Value("${gymfood.root-admin.email:}") String rootAdminEmail
    ) {
        return new RootAdminBootstrapService(users, identityProvider, auditLog, rootAdminEmail);
    }

    @Bean
    public ApplicationRunner databaseAndBootstrapInitializer(
            DataSource dataSource,
            JdbcTemplate jdbcTemplate,
            RootAdminBootstrapService bootstrapService
    ) {
        return args -> {
            try (Connection conn = dataSource.getConnection()) {
                String dbProduct = conn.getMetaData().getDatabaseProductName();
                if (dbProduct != null && dbProduct.toLowerCase().contains("postgresql")) {
                    jdbcTemplate.execute(
                            "CREATE UNIQUE INDEX IF NOT EXISTS uk_users_single_admin ON users (role) WHERE role = 'ADMIN'"
                    );
                }
            } catch (Exception ex) {
                log.warn("No se pudo crear índice parcial uk_users_single_admin: {}", ex.getMessage());
            }
            bootstrapService.bootstrapIfConfigured();
        };
    }
}