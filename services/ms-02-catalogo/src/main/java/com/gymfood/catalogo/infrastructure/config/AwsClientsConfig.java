package com.gymfood.catalogo.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.s3.S3Client;

import java.net.URI;

/**
 * Configuración de clientes AWS SDK v2 para DynamoDB y S3 fuera del perfil test.
 */
@Configuration
@Profile("!test")
public class AwsClientsConfig {

    @Bean
    public DynamoDbClient dynamoDbClient(
            @Value("${aws.region:us-east-1}") String awsRegion,
            @Value("${aws.endpoint-override:}") String endpointOverride
    ) {
        var builder = DynamoDbClient.builder().region(Region.of(awsRegion));
        if (endpointOverride != null && !endpointOverride.isBlank()) {
            builder.endpointOverride(URI.create(endpointOverride.trim()));
        }
        return builder.build();
    }

    @Bean
    public DynamoDbEnhancedClient dynamoDbEnhancedClient(DynamoDbClient dynamoDbClient) {
        return DynamoDbEnhancedClient.builder()
                .dynamoDbClient(dynamoDbClient)
                .build();
    }

    @Bean
    public S3Client s3Client(
            @Value("${aws.region:us-east-1}") String awsRegion,
            @Value("${aws.endpoint-override:}") String endpointOverride
    ) {
        var builder = S3Client.builder().region(Region.of(awsRegion));
        if (endpointOverride != null && !endpointOverride.isBlank()) {
            builder.endpointOverride(URI.create(endpointOverride.trim()));
        }
        return builder.build();
    }
}
