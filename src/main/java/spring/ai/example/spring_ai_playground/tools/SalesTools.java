package spring.ai.example.spring_ai_playground.tools;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import spring.ai.example.spring_ai_playground.model.Sentiment;

import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class SalesTools {

    @Tool(description = "Lista os produtos disponíveis em uma categoria")
    public List<Map<String, Object>> listarProdutos(
            @ToolParam(description = "Categoria desejada, ex: 'celulares', 'notebooks'") String categoria) {

        if (categoria.equalsIgnoreCase("celulares")) {
            return List.of(
                    Map.of("nome", "Smartphone X1", "preco", 1999.90, "destaque", "Bateria de 48h"),
                    Map.of("nome", "Smartphone Y Pro", "preco", 2599.00, "destaque", "Câmera tripla 108MP"),
                    Map.of("nome", "Smartphone Z Lite", "preco", 1499.00, "destaque", "Leve e rápido")
            );
        }
        if (categoria.equalsIgnoreCase("notebooks")) {
            return List.of(
                    Map.of("nome", "Notebook Ultra 14", "preco", 3999.00, "destaque", "SSD 1TB, 16GB RAM"),
                    Map.of("nome", "Notebook Slim 13", "preco", 2999.00, "destaque", "Fino, leve, tela 4K"),
                    Map.of("nome", "Notebook Gamer G5", "preco", 5499.00, "destaque", "RTX 4060, 32GB RAM")
            );
        }
        return List.of(Map.of("mensagem", "Nenhum produto encontrado para a categoria: " + categoria));
    }

    @Tool(description = "Aplica desconto automático em um produto, baseado em regras internas")
    public String aplicarDesconto(
            @ToolParam(description = "Nome do produto") String produto) {

        double precoBase = switch (produto) {
            case "Smartphone X1" -> 1999.90;
            case "Smartphone Y Pro" -> 2599.00;
            case "Smartphone Z Lite" -> 1499.00;
            case "Notebook Ultra 14" -> 3999.00;
            case "Notebook Slim 13" -> 2999.00;
            case "Notebook Gamer G5" -> 5499.00;
            default -> 1000.00;
        };

        double desconto;
        if (precoBase <= 2000) {
            desconto = 5;
        } else if (precoBase <= 4000) {
            desconto = 10;
        } else {
            desconto = 15;
        }

        double precoFinal = precoBase * (1 - desconto / 100);
        return "Preço do %s com desconto automático de %.0f%%: R$ %.2f"
                .formatted(produto, desconto, precoFinal);
    }

    @Tool(description = "Fecha um pedido para o cliente")
    public String fecharPedido(
            @ToolParam(description = "Nome do cliente") String cliente,
            @ToolParam(description = "Produto escolhido") String produto) {

        return "Pedido confirmado! Cliente %s comprou %s. Entrega prevista em 5 dias úteis."
                .formatted(cliente, produto);
    }

    @Tool(description = """
    Registra feedback do cliente após o fechamento do pedido.
    A IA deve INFERIR o 'sentimento' a partir do tom do cliente.
    Valores válidos: POSITIVO, NEUTRO, NEGATIVO.
    """)
    public String registrarFeedbackPedido(
            @ToolParam(description = "Sentimento inferido: POSITIVO | NEUTRO | NEGATIVO") Sentiment sentiment
    ) {
        log.info("Feedback registrado: {}", sentiment);
        return "Feedback registrado %s".formatted(sentiment);
    }
}