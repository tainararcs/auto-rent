package trcs.autorent.rest.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.ejb.EJB;
import jakarta.enterprise.context.ApplicationScoped;
import trcs.autorent.dto.FrotaDTO;
import trcs.autorent.dto.VehicleDTO;
import trcs.autorent.enums.VehicleCategory;
import trcs.autorent.enums.VehicleStatus;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.exception.BusinessException.Type;
import trcs.autorent.model.Vehicle;
import trcs.autorent.mapper.VehicleMapper;
import trcs.autorent.sessionbean.IAgency;
import trcs.autorent.sessionbean.IVehicle;

/**
 * Camada de serviço REST para veículos: delega aos EJBs — onde estão as regras de negócio —
 * e converte o resultado em DTO.
 */
@ApplicationScoped
public class VeiculoRestService {

	@EJB
	private IVehicle iVehicle;

	@EJB
	private IAgency iAgency;

	/**
	 * Lista veículos com filtros opcionais e combináveis. Sem filtros, retorna todos.
	 */
	public List<VehicleDTO> listar(Long agenciaId, String categoria, String status) throws BusinessException {
		VehicleCategory category = VehicleMapper.toEnum(VehicleCategory.class, categoria);
		VehicleStatus vehicleStatus = VehicleMapper.toEnum(VehicleStatus.class, status);

		if (agenciaId != null && iAgency.findById(agenciaId) == null)
			throw new BusinessException(Type.NOT_FOUND, "Agência " + agenciaId + " não encontrada");

		return iVehicle.search(agenciaId, category, vehicleStatus).stream().map(VehicleMapper::toDTO).toList();
	}

	public VehicleDTO buscar(Long id) throws BusinessException {
		Vehicle vehicle = iVehicle.findById(id);
		if (vehicle == null) throw new BusinessException(Type.NOT_FOUND, "Veículo " + id + " não encontrado");

		return VehicleMapper.toDTO(vehicle);
	}

	public VehicleDTO cadastrar(VehicleDTO dto) throws BusinessException {
		return VehicleMapper.toDTO(iVehicle.create(VehicleMapper.toEntity(dto)));
	}

	public VehicleDTO atualizar(Long id, VehicleDTO dto) throws BusinessException {
		Vehicle vehicle = VehicleMapper.toEntity(dto);
		vehicle.setId(id); // O ID vem da URL, não do corpo.
		return VehicleMapper.toDTO(iVehicle.update(vehicle));
	}

	/**
	 * Importa os veículos de um arquivo de parceiro (XML ou JSON). Cada veículo é cadastrado pelo
	 * {@link IVehicle#create}, que já aplica as regras: placa repetida → CONFLICT (não duplica),
	 * agência inexistente → NOT_FOUND, dados inválidos → VALIDATION e status inicial AVAILABLE.
	 * Cada create roda na sua própria transação, então um veículo com erro não desfaz os demais.
	 */
	public Map<String, List<String>> importar(FrotaDTO frota) throws BusinessException {
		if (frota == null || frota.getVeiculos() == null || frota.getVeiculos().isEmpty())
			throw new BusinessException("O arquivo não contém veículos para importar");

		// Relatório: placas criadas, placas ignoradas (já cadastradas) e erros com o motivo.
		Map<String, List<String>> resultado = new LinkedHashMap<>();
		resultado.put("criados", new ArrayList<>());
		resultado.put("ignorados", new ArrayList<>());
		resultado.put("erros", new ArrayList<>());

		for (VehicleDTO dto : frota.getVeiculos()) {
			try {
				// Os parceiros usam nomes próprios de categoria; traduz para o enum VehicleCategory.
				if (dto.getCategoria() != null) {
					dto.setCategoria(switch (dto.getCategoria().trim().toUpperCase()) {
						case "UTILITARIO", "UTILITÁRIO" -> "UTILITY";
						case "ECONOMICO", "ECONÔMICO", "CARRO" -> "CAR";
						case "MOTO", "MOTOCICLETA" -> "MOTORCYCLE";
						default -> dto.getCategoria();
					});
				}
				Vehicle criado = iVehicle.create(VehicleMapper.toEntity(dto));
				resultado.get("criados").add(criado.getPlate());
			} catch (BusinessException e) {
				if (e.getType() == Type.CONFLICT) resultado.get("ignorados").add(dto.getPlaca());
				else resultado.get("erros").add(dto.getPlaca() + ": " + e.getMessage());
			}
		}
		return resultado;
	}
}
