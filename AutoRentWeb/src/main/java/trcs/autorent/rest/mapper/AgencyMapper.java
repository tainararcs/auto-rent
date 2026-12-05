package trcs.autorent.rest.mapper;

import trcs.autorent.dto.AgencyDTO;
import trcs.autorent.model.Agency;

/**
 * Converte a entidade {@link Agency} para o DTO exposto pela API.
 */
public final class AgencyMapper {

	private AgencyMapper() {}

	/**
	 * 
	 * @param agency
	 * @return
	 */
	public static AgencyDTO toDTO(Agency agency) {
		if (agency == null) return null;

		AgencyDTO dto = new AgencyDTO();
		dto.setId(agency.getId());
		dto.setNome(agency.getName());
		dto.setEndereco(agency.getAddress());
		dto.setCidade(agency.getCity());
		dto.setTelefone(agency.getPhoneNumber());
		return dto;
	}
}
