package trcs.autorent.sessionbean;

import java.util.List;

import jakarta.ejb.Remote;
import trcs.autorent.enums.RentalStatus;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.model.Rental;

/**
 * Interface remota para gerir o ciclo de vida e operações contratuais das locações.
 */
@Remote
public interface IRental extends Crud<Rental> {
	
	/**
	 * Retorna uma lista de locações filtradas pelo seu status atual.
	 * 
	 * @param status O status da locação ({@link RentalStatus})
	 * @return Lista de locações correspondentes ao status
	 */
    List<Rental> getByStatus(RentalStatus status);
    
    /**
     * Retorna todas as locações que se encontram ativas no momento.
     * 
     * @return Lista de locações ativas
     */
    List<Rental> getActiveRentals();
    
    /**
     * Retorna todas as locações associadas a um utilizador específico.
     * 
     * @param userId O ID do utilizador/cliente
     * @return Lista de locações do utilizador
     * @throws BusinessException NOT_FOUND se o utilizador não existir
     */
    List<Rental> getRentalsByUser(Long userId) throws BusinessException;

    /**
     * Retorna as locações ativas (veículo retirado e ainda não devolvido) de um cliente,
     * com veículo e agências de retirada e devolução carregados.
     *
     * @param userId O ID do utilizador/cliente
     * @return Lista de locações ativas do cliente
     * @throws BusinessException VALIDATION (ID ausente) ou NOT_FOUND (cliente inexistente)
     */
    List<Rental> getActiveRentalsByUser(Long userId) throws BusinessException;
    
    /**
     * Retorna as locações com base na cidade da agência de retirada.
     * 
     * @param city O nome da cidade
     * @return Lista de locações na respetiva cidade
     */
	List<Rental> getRentalsByPickupCity(String city);
	
	/**
	 * Regista a retirada efetiva do veículo para uma determinada locação.
	 * Altera-se o status da locação de RESERVED para ACTIVE e do veívulo de RESERVED para RENTED.
	 * Grava a data efetiva da retirada, muda a locação.
	 * 
	 * @param rentalId O ID da locação
	 * @return A locação atualizada
	 * @throws BusinessException NOT_FOUND (locação inexistente) ou CONFLICT (já retirada, finalizada ou cancelada)
	 */
	Rental registerPickup(Long rentalId) throws BusinessException;
	
	/**
	 * Regista a devolução efetiva do veículo para uma determinada locação.
	 * A locação deve estar ACTIVE: grava a data de devolução, muda a locação para COMPLETED,
	 * o veículo para AVAILABLE e transfere o veículo para a agência de devolução.
	 * 
	 * @param rentalId O ID da locação
	 * @param returnAgencyId Agência onde o veículo foi devolvido (null = agência prevista na locação)
	 * @return A locação atualizada
	 * @throws BusinessException NOT_FOUND (locação/agência inexistente) ou CONFLICT (não retirada ou já devolvida)
	 */
    Rental registerReturn(Long rentalId, Long returnAgencyId) throws BusinessException;

	/**
	 * Verifica as locações em atraso ({@code dueDate < hoje} e {@code returnDate IS NULL}, com a locação em andamento) 
	 * e publica uma notificação {@code LOCACAO_EM_ATRASO} para cada uma que ainda não tenha sido notificada. 
	 * Cada ocorrência de atraso é notificada uma única vez.
	 *
	 * @return Quantidade de notificações de atraso publicadas nesta verificação
	 */
	int checkOverdueRentals();
}
