package trcs.autorent.sessionbean;

import java.util.List;

import jakarta.ejb.Remote;
import trcs.autorent.enums.VehicleCategory;
import trcs.autorent.enums.VehicleStatus;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.model.Agency;
import trcs.autorent.model.Vehicle;

/**
 * Interface remota para a gestão da frota de veículos.
 */
@Remote
public interface IVehicle extends Crud<Vehicle> {
	
	/**
	 * Retorna todos os veículos alocados numa determinada agência.
	 * 
	 * @param agency A agência ({@link Agency}) de referência
	 * @return Lista de veículos pertencentes à agência
	 */
    List<Vehicle> getByAgency(Agency agency);
    
    /**
     * Retorna os veículos filtrados por categoria.
     * 
     * @param category A categoria do veículo ({@link VehicleCategory})
     * @return Lista de veículos da categoria especificada
     */
    List<Vehicle> getByCategory(VehicleCategory category);
    
    /**
     * Retorna os veículos filtrados pelo seu estado operacional atual.
     * 
     * @param status O status do veículo ({@link VehicleStatus})
     * @return Lista de veículos com o status correspondente
     */
    List<Vehicle> getByStatus(VehicleStatus status);
    
    /**
     * Atualiza o estado operacional de um veículo específico.
     * 
     * @param vehicleId O ID do veículo
     * @param status O novo status ({@link VehicleStatus}) a ser aplicado
     * @return true se a atualização for bem-sucedida, false caso contrário
     */
    boolean updateStatus(Long vehicleId, VehicleStatus status);

    /**
     * Busca um veículo pela placa (sem diferenciar maiúsculas/minúsculas), já com a agência carregada.
     *
     * @param plate A placa do veículo
     * @return O veículo encontrado ou null se não existir
     */
    Vehicle findByPlate(String plate);

    /**
     * Altera manualmente o status de um veículo, respeitando as regras de transição:
     * <ul>
     *   <li>AVAILABLE → MAINTENANCE e MAINTENANCE → AVAILABLE são permitidas;</li>
     *   <li>RESERVED e RENTED só são alcançados/abandonados pelo fluxo de locação
     *       (criação, retirada e devolução), nunca manualmente;</li>
     *   <li>o veículo não pode ter locação reservada ou em andamento.</li>
     * </ul>
     *
     * @param vehicleId O ID do veículo
     * @param status O novo status
     * @return O veículo atualizado
     * @throws BusinessException VALIDATION (dados ausentes), NOT_FOUND (veículo inexistente)
     *         ou CONFLICT (transição não permitida)
     */
    Vehicle changeStatus(Long vehicleId, VehicleStatus status) throws BusinessException;

    /**
     * Lista veículos aplicando filtros opcionais e combináveis (filtros nulos são ignorados).
     * Sem nenhum filtro, retorna todos os veículos.
     *
     * @param agencyId ID da agência 
     * @param category Categoria 
     * @param status Status 
     * @return Lista de veículos que atendem a todos os filtros informados
     */
    List<Vehicle> search(Long agencyId, VehicleCategory category, VehicleStatus status);
}
