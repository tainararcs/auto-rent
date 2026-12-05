package trcs.autorent.managedbean;

import java.io.Serializable;
import java.util.Map;

import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;
import trcs.autorent.sessionbean.IFleet;

/**
 * Managed Bean com escopo de requisição para gerir e exibir as estatísticas globais da frota no painel (Dashboard).
 */
@RequestScoped
@Named("fleetMB")
public class FleetMB implements Serializable {
	
	/** Constante de serialização. */
	private static final long serialVersionUID = 1L;

	@EJB
	private IFleet iFleet;

	/**
	 * Retorna o número total de veículos na frota.
	 * 
	 * @return Total de veículos
	 */
	public long getTotalVehicles() {
		return iFleet.getTotalVehicles();
	}

	/**
	 * Retorna o total de veículos disponíveis.
	 * 
	 * @return Total disponíveis
	 */
	public long getTotalAvailable() {
		return iFleet.getTotalAvailable();
	}

	/**
	 * Retorna o total de veículos alugados.
	 * 
	 * @return Total alugados
	 */
	public long getTotalRented() {
		return iFleet.getTotalRented();
	}

	/**
	 * Retorna o total de veículos reservados.
	 * 
	 * @return Total reservados
	 */
	public long getTotalReserved() {
		return iFleet.getTotalReserved();
	}

	/**
	 * Retorna o total de veículos em manutenção.
	 * 
	 * @return Total em manutenção
	 */
	public long getTotalMaintenance() {
		return iFleet.getTotalMaintenance();
	}

	/**
	 * Retorna o mapa de veículos disponíveis agrupados por agência.
	 * 
	 * @return Mapa com ID da agência e respetiva quantidade disponível
	 */
	public Map<Long, Long> getAvailableByAgency() {
		return iFleet.getAvailableByAgency();
	}
	
	/**
	 * Força a atualização manual das métricas da frota.
	 */
	public void refresh() {
		iFleet.refresh();
	}
}