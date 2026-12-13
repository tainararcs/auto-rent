package trcs.autorent.graphql.input;

/**
 * GraphQL input {@code VeiculoFiltro}. Both filters are optional and combinable.
 *
 * @param agenciaId Agency ID
 * @param categoria Category (VehicleCategory constant name: CAR, MOTORCYCLE, UTILITY)
 */
public record VehicleFilter(Long agenciaId, String categoria) {
}
