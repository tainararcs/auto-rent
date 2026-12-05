package trcs.autorent.dto;

import java.io.Serializable;

import jakarta.json.bind.annotation.JsonbPropertyOrder;

/**
 * Representação de uma agência exposta pelas APIs (REST/GraphQL).
 */
@JsonbPropertyOrder({"id", "nome", "endereco", "cidade", "telefone"})
public class AgencyDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	/** Identificador da agência. */
	private Long id;
	/** Nome da agência. */
	private String nome;
	/** Endereço da agência. */
	private String endereco;
	/** Cidade da agência. */
	private String cidade;
	/** Telefone de contato. */
	private String telefone;

	public AgencyDTO() {}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public String getEndereco() {
		return endereco;
	}

	public void setEndereco(String endereco) {
		this.endereco = endereco;
	}

	public String getCidade() {
		return cidade;
	}

	public void setCidade(String cidade) {
		this.cidade = cidade;
	}

	public String getTelefone() {
		return telefone;
	}

	public void setTelefone(String telefone) {
		this.telefone = telefone;
	}
}
