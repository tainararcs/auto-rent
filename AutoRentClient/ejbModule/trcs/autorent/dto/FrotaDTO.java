package trcs.autorent.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;

/**
 * Arquivo de importação de veículos enviado pelos parceiros. A mesma classe lê os dois formatos:
 * <ul>
 *   <li>XML: {@code <frota><veiculo>...</veiculo><veiculo>...</veiculo></frota>}</li>
 *   <li>JSON: {@code {"veiculos": [ {...}, {...} ]}}</li>
 * </ul>
 */
@XmlRootElement(name = "frota")
@XmlAccessorType(XmlAccessType.FIELD)
public class FrotaDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	/** Veículos do arquivo (no XML, cada um vem na tag {@code <veiculo>}). */
	@XmlElement(name = "veiculo")
	private List<VehicleDTO> veiculos = new ArrayList<>();

	public FrotaDTO() {}

	public List<VehicleDTO> getVeiculos() {
		return veiculos;
	}

	public void setVeiculos(List<VehicleDTO> veiculos) {
		this.veiculos = veiculos;
	}
}
