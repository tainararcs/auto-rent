package trcs.autorent.dto;

import java.io.Serializable;
import java.time.LocalDate;

import jakarta.json.bind.annotation.JsonbPropertyOrder;

/**
 * Corpo da requisição de registro de uma nova locação.
 */
@JsonbPropertyOrder({"clienteId", "veiculoId", "agenciaRetiradaId", "agenciaDevolucaoId", "dataRetirada", "dataPrevDevolucao"})
public class RentalRequestDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	/** ID do cliente. */
	private Long clienteId;
	/** ID do veículo. */
	private Long veiculoId;
	/** ID da agência de retirada. */
	private Long agenciaRetiradaId;
	/** ID da agência prevista para devolução. */
	private Long agenciaDevolucaoId;
	/** Data prevista de retirada (yyyy-MM-dd). */
	private LocalDate dataRetirada;
	/** Data prevista de devolução (yyyy-MM-dd). */
	private LocalDate dataPrevDevolucao;

	public RentalRequestDTO() {}

	public Long getClienteId() {
		return clienteId;
	}

	public void setClienteId(Long clienteId) {
		this.clienteId = clienteId;
	}

	public Long getVeiculoId() {
		return veiculoId;
	}

	public void setVeiculoId(Long veiculoId) {
		this.veiculoId = veiculoId;
	}

	public Long getAgenciaRetiradaId() {
		return agenciaRetiradaId;
	}

	public void setAgenciaRetiradaId(Long agenciaRetiradaId) {
		this.agenciaRetiradaId = agenciaRetiradaId;
	}

	public Long getAgenciaDevolucaoId() {
		return agenciaDevolucaoId;
	}

	public void setAgenciaDevolucaoId(Long agenciaDevolucaoId) {
		this.agenciaDevolucaoId = agenciaDevolucaoId;
	}

	public LocalDate getDataRetirada() {
		return dataRetirada;
	}

	public void setDataRetirada(LocalDate dataRetirada) {
		this.dataRetirada = dataRetirada;
	}

	public LocalDate getDataPrevDevolucao() {
		return dataPrevDevolucao;
	}

	public void setDataPrevDevolucao(LocalDate dataPrevDevolucao) {
		this.dataPrevDevolucao = dataPrevDevolucao;
	}
}
