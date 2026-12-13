package trcs.autorent.dto;

import java.io.Serializable;

import jakarta.json.bind.annotation.JsonbPropertyOrder;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;

/**
 * Representação de um veículo exposta pelas APIs. Na entrada, a agência é informada por {@code agenciaId}.
 * No XML de importação, cada tag ({@code <placa>}, {@code <marca>}...) corresponde a um atributo desta classe.
 */
@XmlAccessorType(XmlAccessType.FIELD)
@JsonbPropertyOrder({"id", "placa", "marca", "modelo", "ano", "categoria", "valorDiaria", "status", "agenciaId", "agencia"})
public class VehicleDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	/** Identificador do veículo. */
	private Long id;
	/** Placa do veículo. */
	private String placa;
	/** Marca do veículo. */
	private String marca;
	/** Modelo do veículo. */
	private String modelo;
	/** Ano de fabricação. */
	private Long ano;
	/** Categoria (nome do enum VehicleCategory: CAR, MOTORCYCLE, UTILITY). */
	private String categoria;
	/** Valor da diária. */
	private Double valorDiaria;
	/** Status (nome do enum VehicleStatus: AVAILABLE, RENTED, RESERVED, MAINTENANCE). */
	private String status;
	/** ID da agência atual do veículo. */
	private Long agenciaId;
	/** Dados da agência atual (somente na saída). */
	private AgencyDTO agencia;

	public VehicleDTO() {}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getPlaca() {
		return placa;
	}

	public void setPlaca(String placa) {
		this.placa = placa;
	}

	public String getMarca() {
		return marca;
	}

	public void setMarca(String marca) {
		this.marca = marca;
	}

	public String getModelo() {
		return modelo;
	}

	public void setModelo(String modelo) {
		this.modelo = modelo;
	}

	public Long getAno() {
		return ano;
	}

	public void setAno(Long ano) {
		this.ano = ano;
	}

	public String getCategoria() {
		return categoria;
	}

	public void setCategoria(String categoria) {
		this.categoria = categoria;
	}

	public Double getValorDiaria() {
		return valorDiaria;
	}

	public void setValorDiaria(Double valorDiaria) {
		this.valorDiaria = valorDiaria;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public Long getAgenciaId() {
		return agenciaId;
	}

	public void setAgenciaId(Long agenciaId) {
		this.agenciaId = agenciaId;
	}

	public AgencyDTO getAgencia() {
		return agencia;
	}

	public void setAgencia(AgencyDTO agencia) {
		this.agencia = agencia;
	}
}
