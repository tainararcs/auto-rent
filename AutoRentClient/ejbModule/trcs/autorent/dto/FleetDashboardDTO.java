package trcs.autorent.dto;

import java.io.Serializable;

/**
 * Indicadores gerais da frota, calculados em uma única consulta agregada.
 * Exposto pela API GraphQL como o tipo {@code Dashboard}.
 */
public class FleetDashboardDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	/** Total de veículos cadastrados. */
	private int totalVeiculos;
	/** Veículos com status AVAILABLE. */
	private int totalDisponiveis;
	/** Veículos com status RENTED. */
	private int totalAlugados;
	/** Veículos com status RESERVED. */
	private int totalReservados;
	/** Veículos com status MAINTENANCE. */
	private int totalManutencao;

	public FleetDashboardDTO() {}

	public int getTotalVeiculos() {
		return totalVeiculos;
	}

	public void setTotalVeiculos(int totalVeiculos) {
		this.totalVeiculos = totalVeiculos;
	}

	public int getTotalDisponiveis() {
		return totalDisponiveis;
	}

	public void setTotalDisponiveis(int totalDisponiveis) {
		this.totalDisponiveis = totalDisponiveis;
	}

	public int getTotalAlugados() {
		return totalAlugados;
	}

	public void setTotalAlugados(int totalAlugados) {
		this.totalAlugados = totalAlugados;
	}

	public int getTotalReservados() {
		return totalReservados;
	}

	public void setTotalReservados(int totalReservados) {
		this.totalReservados = totalReservados;
	}

	public int getTotalManutencao() {
		return totalManutencao;
	}

	public void setTotalManutencao(int totalManutencao) {
		this.totalManutencao = totalManutencao;
	}
}
