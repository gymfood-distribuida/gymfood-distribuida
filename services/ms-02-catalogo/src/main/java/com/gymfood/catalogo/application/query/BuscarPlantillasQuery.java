package com.gymfood.catalogo.application.query;

/**
 * Query CQRS para autocompletado instantáneo de plantillas maestras desde Redis.
 */
public record BuscarPlantillasQuery(String q) {
}
