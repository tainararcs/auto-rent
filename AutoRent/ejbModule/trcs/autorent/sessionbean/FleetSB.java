package trcs.autorent.sessionbean;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Remote;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import trcs.autorent.util.Utils;
import trcs.autorent.dto.FleetDashboardDTO;
import trcs.autorent.enums.VehicleStatus;

/**
 * Status/Catálogo Global da Frota.
 * Mantém o estado compartilhado global da frota entre todas as agências.
 */
@Singleton
@Startup
@Remote(IFleet.class)
public class FleetSB implements IFleet {

    @PersistenceContext(unitName = Utils.DATABASE_NAME) 
    private EntityManager em;

    private long totalVehicles;
    private long totalAvailable;
    private long totalRented;
    private long totalReserved;
    private long totalMaintenance;
    private Map<Long, Long> availableByAgency;

    /**
     * Inicializa o bean carregando as métricas iniciais da frota.
     */
    @PostConstruct
    public void init() {
        refresh();
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public void refresh() {
        // Uma única consulta agregada substitui as cinco contagens separadas.
        Map<VehicleStatus, Long> byStatus = countByStatus();
        totalAvailable = byStatus.getOrDefault(VehicleStatus.AVAILABLE, 0L);
        totalRented = byStatus.getOrDefault(VehicleStatus.RENTED, 0L);
        totalReserved = byStatus.getOrDefault(VehicleStatus.RESERVED, 0L);
        totalMaintenance = byStatus.getOrDefault(VehicleStatus.MAINTENANCE, 0L);
        totalVehicles = byStatus.values().stream().mapToLong(Long::longValue).sum();

        // Carrega disponíveis por agência
        availableByAgency = new HashMap<>();
        var results = em.createQuery(
        		"SELECT v.agency.id, COUNT(v) FROM Vehicle v WHERE v.status = :status GROUP BY v.agency.id", 
        		Object[].class
        ).setParameter("status", VehicleStatus.AVAILABLE).getResultList();

        for (Object[] row : results) 
            availableByAgency.put((Long) row[0], (Long) row[1]);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public long getTotalVehicles() { 
    	return totalVehicles; 
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public long getTotalAvailable() { 
    	return totalAvailable; 
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public long getTotalRented() { 
    	return totalRented; 
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public long getTotalReserved() { 
    	return totalReserved; 
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public long getTotalMaintenance() { 
    	return totalMaintenance; 
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public Map<Long, Long> getAvailableByAgency() {
        if (availableByAgency == null) refresh();
        return availableByAgency;
    }

    /**
     * {@inheritDoc}
     * Os valores são lidos do banco no momento da chamada (não do cache do refresh),
     * usando uma única consulta {@code GROUP BY status}.
     */
    @Override
    public FleetDashboardDTO getDashboard() {
        Map<VehicleStatus, Long> byStatus = countByStatus();

        FleetDashboardDTO dashboard = new FleetDashboardDTO();
        dashboard.setTotalDisponiveis(byStatus.getOrDefault(VehicleStatus.AVAILABLE, 0L).intValue());
        dashboard.setTotalAlugados(byStatus.getOrDefault(VehicleStatus.RENTED, 0L).intValue());
        dashboard.setTotalReservados(byStatus.getOrDefault(VehicleStatus.RESERVED, 0L).intValue());
        dashboard.setTotalManutencao(byStatus.getOrDefault(VehicleStatus.MAINTENANCE, 0L).intValue());
        dashboard.setTotalVeiculos((int) byStatus.values().stream().mapToLong(Long::longValue).sum());
        return dashboard;
    }

    /**
     * Conta os veículos agrupados por status em uma única consulta.
     *
     * @return Mapa status → quantidade (status sem veículos não aparecem)
     */
    private Map<VehicleStatus, Long> countByStatus() {
        Map<VehicleStatus, Long> counts = new EnumMap<>(VehicleStatus.class);
        var rows = em.createQuery(
        		"SELECT v.status, COUNT(v) FROM Vehicle v GROUP BY v.status",
        		Object[].class
        ).getResultList();

        for (Object[] row : rows)
            counts.put((VehicleStatus) row[0], (Long) row[1]);
        return counts;
    }

}