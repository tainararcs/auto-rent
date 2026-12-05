package trcs.autorent.sessionbean;

import java.util.List;

import trcs.autorent.exception.BusinessException;

/**
 * Interface genérica para operações de CRUD (Create, Read, Update, Delete).
 * 
 * @param <T> O tipo da entidade a ser gerida
 */
public interface Crud<T> {
	
	/**
	 * Persiste uma nova entidade no sistema.
	 * 
	 * @param t A entidade a ser criada
	 * @return A entidade persistida (com o ID gerado)
	 * @throws BusinessException Se alguma regra de negócio for violada
	 */
	T create(T t) throws BusinessException;
	
	/**
	 * Atualiza os dados de uma entidade existente.
	 * 
	 * @param t A entidade com os dados atualizados
	 * @return A entidade atualizada
	 * @throws BusinessException Se alguma regra de negócio for violada
	 */
	T update(T t) throws BusinessException;
	
	/**
	 * Remove uma entidade do sistema com base no seu identificador único.
	 * 
	 * @param id O identificador único da entidade
	 * @return true se a remoção for bem-sucedida, false caso contrário
	 */
	boolean remove(Long id);
	
	/**
	 * Busca uma entidade pelo seu identificador único.
	 * 
	 * @param id O identificador único
	 * @return A entidade encontrada ou null se não existir
	 */
	T findById(Long id);
	
	/**
	 * Lista todas as entidades cadastradas.
	 * 
	 * @return Uma lista com todas as entidades
	 */
	List<T> listAll();
}