package trcs.autorent.sessionbean;

import java.util.List;

import jakarta.ejb.Remote;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.model.AvailabilityInterest;

/**
 * Interface remota para o cadastro de interesses por disponibilidade de veículos.
 */
@Remote
public interface IInterest {

	/**
	 * Cadastra o interesse de um usuário em ser avisado quando houver veículo disponível da categoria na agência. 
	 * Só é aceito quando, no momento, não existe veículo disponível. A entidade recebida precisa apenas dos IDs 
	 * do usuário e da agência, da categoria e das datas.
	 *
	 * @param interest Os dados do interesse
	 * @return O interesse persistido (com ID e data de inscrição)
	 * @throws BusinessException VALIDATION, NOT_FOUND (usuário/agência) ou CONFLICT
	 *         (já há veículo disponível ou interesse igual já cadastrado)
	 */
	AvailabilityInterest create(AvailabilityInterest interest) throws BusinessException;

	/**
	 * Lista os interesses cadastrados por um usuário.
	 *
	 * @param userId O ID do usuário
	 * @return Lista de interesses ordenados pelos mais recentes 
	 * @throws BusinessException NOT_FOUND se o usuário não existir
	 */
	List<AvailabilityInterest> listByUser(Long userId) throws BusinessException;
}
