package trcs.autorent.event;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Mensagem {@code VEICULO_DISPONIVEL}: contrato entre o produtor e o consumidor de notificações.
 *
 * <p>Contém os campos pedidos no enunciado (tipoEvento, veiculoId, placa, marca, modelo, categoria,
 * agenciaId, dataHora) mais o destinatário (usuarioId, nomeUsuario, emailUsuario). É publicada uma
 * mensagem por usuário interessado, para que o consumidor possa registrar e notificar sem consultar
 * o núcleo do sistema. Os nomes dos campos seguem o enunciado, pois formam o JSON publicado na fila.</p>
 */
public record VehicleAvailableMessage(
		String tipoEvento,
		Long veiculoId,
		String placa,
		String marca,
		String modelo,
		String categoria,
		Long agenciaId,
		String nomeAgencia,
		LocalDateTime dataHora,
		Long usuarioId,
		String nomeUsuario,
		String emailUsuario) implements Serializable {

	public static final String TYPE = "VEICULO_DISPONIVEL";
}
