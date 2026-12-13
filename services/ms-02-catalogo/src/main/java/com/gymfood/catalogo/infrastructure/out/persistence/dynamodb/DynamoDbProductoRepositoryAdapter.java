package com.gymfood.catalogo.infrastructure.out.persistence.dynamodb;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymfood.catalogo.domain.model.CategoriaProducto;
import com.gymfood.catalogo.domain.model.EstadoProducto;
import com.gymfood.catalogo.domain.model.Producto;
import com.gymfood.catalogo.domain.port.out.ProductoRepositoryPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbIndex;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.ScanEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador de persistencia DynamoDB para el puerto ProductoRepositoryPort.
 */
@Repository
@Profile("!test")
public class DynamoDbProductoRepositoryAdapter implements ProductoRepositoryPort {

    private static final String CATEGORIA_INDEX = "categoria-index";
    private static final TypeReference<Map<String, Object>> MAP_TYPE_REF = new TypeReference<>() {
    };

    private final DynamoDbTable<ProductoDynamoEntity> table;
    private final ObjectMapper objectMapper;

    public DynamoDbProductoRepositoryAdapter(
            DynamoDbEnhancedClient enhancedClient,
            @Value("${catalogo.dynamodb.table}") String tableName,
            ObjectMapper objectMapper
    ) {
        this.table = enhancedClient.table(tableName, TableSchema.fromBean(ProductoDynamoEntity.class));
        this.objectMapper = objectMapper;
    }

    @Override
    public Producto save(Producto producto) {
        table.putItem(toEntity(producto));
        return producto;
    }

    @Override
    public Optional<Producto> findById(UUID productoId) {
        Key key = Key.builder().partitionValue(productoId.toString()).build();
        ProductoDynamoEntity entity = table.getItem(key);
        return Optional.ofNullable(entity).map(this::toDomain);
    }

    @Override
    public Optional<Producto> findByNombreNormalizado(String nombreNormalizado) {
        Expression filter = Expression.builder()
                .expression("nombre_normalizado = :nombre")
                .putExpressionValue(":nombre", AttributeValue.fromS(nombreNormalizado))
                .build();

        ScanEnhancedRequest request = ScanEnhancedRequest.builder()
                .filterExpression(filter)
                .build();

        return table.scan(request).items().stream()
                .findFirst()
                .map(this::toDomain);
    }

    @Override
    public List<Producto> findByCategoria(CategoriaProducto categoria) {
        DynamoDbIndex<ProductoDynamoEntity> index = table.index(CATEGORIA_INDEX);
        QueryConditional conditional = QueryConditional.keyEqualTo(
                Key.builder().partitionValue(categoria.name()).build()
        );
        return index.query(conditional).stream()
                .flatMap(page -> page.items().stream())
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<Producto> findAll() {
        return table.scan().items().stream()
                .map(this::toDomain)
                .toList();
    }

    private ProductoDynamoEntity toEntity(Producto producto) {
        ProductoDynamoEntity entity = new ProductoDynamoEntity();
        entity.setProductoId(producto.getProductoId().toString());
        entity.setNombre(producto.getNombre());
        entity.setNombreNormalizado(producto.getNombreNormalizado());
        entity.setDescripcion(producto.getDescripcion());
        entity.setCategoria(producto.getCategoria().name());
        entity.setTablaNutricionalJson(serializeTablaNutricional(producto.getTablaNutricional()));
        entity.setPrecioVenta(producto.getPrecioVenta());
        entity.setCostoAdquisicion(producto.getCostoAdquisicion());
        entity.setMargenBruto(producto.getMargenBruto());
        entity.setMargenPorcentaje(producto.getMargenPorcentaje());
        entity.setEstado(producto.getEstado().name());
        entity.setImagenKey(producto.getImagenKey());
        entity.setCreadoEn(producto.getCreadoEn().toString());
        entity.setActualizadoEn(producto.getActualizadoEn().toString());
        return entity;
    }

    private Producto toDomain(ProductoDynamoEntity entity) {
        return Producto.reconstituir(
                UUID.fromString(entity.getProductoId()),
                entity.getNombre(),
                entity.getNombreNormalizado(),
                entity.getDescripcion(),
                CategoriaProducto.valueOf(entity.getCategoria()),
                deserializeTablaNutricional(entity.getTablaNutricionalJson()),
                entity.getPrecioVenta(),
                entity.getCostoAdquisicion(),
                entity.getMargenBruto(),
                entity.getMargenPorcentaje(),
                EstadoProducto.valueOf(entity.getEstado()),
                entity.getImagenKey(),
                Instant.parse(entity.getCreadoEn()),
                Instant.parse(entity.getActualizadoEn())
        );
    }

    private String serializeTablaNutricional(Map<String, Object> tabla) {
        if (tabla == null || tabla.isEmpty()) {
            return "{}";
        }
        try {
            return objectMapper.writeValueAsString(tabla);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("No se pudo serializar tablaNutricional para DynamoDB", ex);
        }
    }

    private Map<String, Object> deserializeTablaNutricional(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            return objectMapper.readValue(json, MAP_TYPE_REF);
        } catch (JsonProcessingException ex) {
            return Collections.emptyMap();
        }
    }
}
