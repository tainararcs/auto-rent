package trcs.autorent.dto;

import java.io.Serializable;
import java.time.LocalDate;

import jakarta.json.bind.annotation.JsonbPropertyOrder;

/**
 * Representação de uma locação exposta pelas APIs.
 */
@JsonbPropertyOrder({"id", "clienteId", "clienteNome", "veiculo", "agenciaRetirada", "agenciaDevolucao", "dataRetirada", "dataPrevDevolucao", "dataRetiradaEfetiva", "dataDevolucao", "status", "valorTotal"})
public class RentalDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	/** Identificador da locação. */
	private Long id;
	/** ID do cliente. */
	private Long clienteId;
	/** Nome do cliente. */
	private String clienteNome;
	/** Veículo locado. */
	private VehicleDTO veiculo;
	/** Agência de retirada. */
	private AgencyDTO agenciaRetirada;
	/** Agência de devolução (prevista ou efetiva, após a devolução). */
	private AgencyDTO agenciaDevolucao;
	/** Data prevista de retirada. */
	private LocalDate dataRetirada;
	/** Data prevista de devolução. */
	private LocalDate dataPrevDevolucao;
	/** Data em que a retirada foi registrada. */
	private LocalDate dataRetiradaEfetiva;
	/** Data em que a devolução foi registrada. */
	private LocalDate dataDevolucao;
	/** Status (nome do enum RentalStatus: RESERVED, ACTIVE, COMPLETED, CANCELED). */
	private String status;
	/** Valor total da locação. */
	private Double valorTotal;

	public RentalDTO() {}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Long getClienteId() {
		return clienteId;
	}

	public void setClienteId(Long clienteId) {
		this.clienteId = clienteId;
	}

	public String getClienteNome() {
		return clienteNome;
	}

	public void setClienteNome(String clienteNome) {
		this.clienteNome = clienteNome;
	}

	public VehicleDTO getVeiculo() {
		return veiculo;
	}

	public void setVeiculo(VehicleDTO veiculo) {
		this.veiculo = veiculo;
	}

	public AgencyDTO getAgenciaRetirada() {
		return agenciaRetirada;
	}

	public void setAgenciaRetirada(AgencyDTO agenciaRetirada) {
		this.agenciaRetirada = agenciaRetirada;
	}

	public AgencyDTO getAgenciaDevolucao() {
		return agenciaDevolucao;
	}

	public void setAgenciaDevolucao(AgencyDTO agenciaDevolucao) {
		this.agenciaDevolucao = agenciaDevolucao;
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

	public LocalDate getDataRetiradaEfetiva() {
		return dataRetiradaEfetiva;
	}

	public void setDataRetiradaEfetiva(LocalDate dataRetiradaEfetiva) {
		this.dataRetiradaEfetiva = dataRetiradaEfetiva;
	}

	public LocalDate getDataDevolucao() {
		return dataDevolucao;
	}

	public void setDataDevolucao(LocalDate dataDevolucao) {
		this.dataDevolucao = dataDevolucao;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public Double getValorTotal() {
		return valorTotal;
	}

	public void setValorTotal(Double valorTotal) {
		this.valorTotal = valorTotal;
	}
}
