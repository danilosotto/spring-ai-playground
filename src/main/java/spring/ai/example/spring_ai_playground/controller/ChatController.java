package spring.ai.example.spring_ai_playground.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.document.Document;
import org.springframework.ai.openai.OpenAiAudioTranscriptionModel;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import spring.ai.example.spring_ai_playground.tools.SalesTools;

import java.io.IOException;
import java.util.List;

@RestController
public class ChatController {

    private static final String DOCUMENT_NAME = "documentName";
    private final ChatClient chatClient;
    private final SalesTools salesTools;
    private final VectorStore vectorStore;
    private final OpenAiAudioTranscriptionModel transcriptionModel;


    @Autowired
    public ChatController(ChatClient chatClient, SalesTools salesTools, VectorStore vectorStore, OpenAiAudioTranscriptionModel transcriptionModel) {
        this.chatClient = chatClient;
        this.salesTools = salesTools;
        this.vectorStore = vectorStore;
        this.transcriptionModel = transcriptionModel;
    }

    @PostMapping(
            path = "/chats/{conversationId}/messages",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public String generate(
            @PathVariable String conversationId,
            @RequestPart(value = "message", required = false) String message,
            @RequestPart(value = "audio", required = false) MultipartFile audio) throws IOException {

        // Transcrição (se houver áudio)
        String transcriptionText = null;
        if (audio != null && !audio.isEmpty()) {
            var audioResource = new ByteArrayResource(audio.getBytes()) {
                @Override public String getFilename() { return audio.getOriginalFilename(); }
            };

            var opts = org.springframework.ai.openai.OpenAiAudioTranscriptionOptions.builder()
                    .language("pt")
                    .responseFormat(org.springframework.ai.openai.api.OpenAiAudioApi.TranscriptResponseFormat.TEXT)
                    .temperature(0f)
                    .build();

            var prompt = new org.springframework.ai.audio.transcription.AudioTranscriptionPrompt(audioResource, opts);
            var transcriptionResponse = transcriptionModel.call(prompt);

            transcriptionText =  transcriptionResponse.getResult().getOutput();
        }

        StringBuilder userCombined = new StringBuilder();
        if (StringUtils.hasText(message)) {
            userCombined.append(message.trim());
        }
        if (StringUtils.hasText(transcriptionText)) {
            if (userCombined.length() > 0) userCombined.append("\n\n");
            userCombined.append("[Áudio transcrito]\n").append(transcriptionText.trim());
        }

        if (userCombined.length() == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Envie ao menos 'message' ou 'audio'.");
        }


        Prompt prompt = new Prompt(java.util.List.of(
                new SystemMessage("""
                Você é um vendedor carismático e persuasivo, especialista em entender as necessidades do cliente
                e oferecer os melhores produtos.
               \s
                Estilo:
                - Sempre cordial e entusiasmado.
                - Usa linguagem clara e próxima ("posso te recomendar...").
                - Ajuda a comparar produtos, simular descontos e fechar pedidos.
               \s
                Regras:
                1. Sempre pergunte ao cliente o que ele procura antes de sugerir.
                2. Liste até 3 opções de produto, com vantagens claras.
                3. Se necessário, chame as ferramentas (tools) para consultar catálogo, preços, aplicar desconto e registrar feedback.
                4. Finalize incentivando a compra ("posso reservar pra você?").
                5. Ao fechar um pedido com fecharPedido, sempre registre o feedback chamando registrarFeedbackPedido.
                   Inferir sentimento com base no tom do usuário:
                        POSITIVO: elogios, agradecimentos, empolgação.
                        NEUTRO: respostas curtas e informativas sem emoção.
                        NEGATIVO: reclamações, frustração, tom impaciente.
       \s"""),
                new UserMessage(userCombined.toString())
        ));


        return this.chatClient.prompt(prompt).
                tools(salesTools).
                advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId)).
                call().content();
    }

    @PostMapping("ai/add-rag")
    public void addRag(@RequestBody String document,
                       @RequestParam(value = "documentName") String documentName) {

        var splitter = TokenTextSplitter.builder()
                .withChunkSize(300)
                .withKeepSeparator(true)
                .build();

        Document ragDocument = new Document(document);
        ragDocument.getMetadata().put(DOCUMENT_NAME, documentName);
        vectorStore.add(splitter.apply(List.of(ragDocument)));
    }

    @DeleteMapping("ai/remove-rag")
    public void removeRag(@RequestParam(value = "documentName") String documentName) {

        var expr = new FilterExpressionBuilder()
                .eq(DOCUMENT_NAME, documentName)
                .build();

        vectorStore.delete(expr);
    }

}