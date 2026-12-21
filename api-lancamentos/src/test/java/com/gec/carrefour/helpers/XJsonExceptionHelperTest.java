package com.gec.carrefour.helpers;

import static com.gec.carrefour.helpers.XJsonExceptionHelper.getUserFriendlyDetail;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import com.fasterxml.jackson.databind.exc.ValueInstantiationException;
import com.fasterxml.jackson.databind.type.TypeFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

@DisplayName("XJsonExceptionHelper tests")
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class XJsonExceptionHelperTest {

    private enum TestEnum { ALFA, BETA }

    private JsonParser parser() throws IOException {
        return new JsonFactory().createParser("{}");
    }

    @Test
    void deveRetornarDetalheParaFormatoInvalidoNaoEnum() throws Exception {
        InvalidFormatException ex = new InvalidFormatException(
                parser(), "formato", "abc", Long.class);
        ex.prependPath(new JsonMappingException.Reference(null, "valor"));

        assertThat(getUserFriendlyDetail(ex))
                .isEqualTo("Invalid value for field 'valor'. Expected type: Long.");
    }

    @Test
    void deveRetornarDetalheParaFormatoInvalidoEnum() throws Exception {
        InvalidFormatException ex = new InvalidFormatException(
                parser(), "formato", "X", TestEnum.class);
        ex.prependPath(new JsonMappingException.Reference(null, "tipo"));

        assertThat(getUserFriendlyDetail(ex))
                .isEqualTo("Invalid value 'X' for field 'tipo'. Allowed values: [ALFA, BETA].");
    }

    @Test
    void deveRetornarDetalheParaEnumComCreator() throws Exception {
        ValueInstantiationException ex = ValueInstantiationException.from(
                parser(), "creator", TypeFactory.defaultInstance().constructType(TestEnum.class),
                new IllegalArgumentException("Valor inválido: XYZ"));
        ex.prependPath(new JsonMappingException.Reference(null, "moeda"));

        assertThat(getUserFriendlyDetail(ex))
                .isEqualTo("Invalid value 'XYZ' for field 'moeda'. Allowed values: [ALFA, BETA].");
    }

    @Test
    void deveUsarMensagemOriginalQuandoCreatorNaoTemCausa() throws Exception {
        ValueInstantiationException ex = ValueInstantiationException.from(
                parser(), "mensagem original", TypeFactory.defaultInstance().constructType(TestEnum.class), null);

        assertThat(getUserFriendlyDetail(ex))
                .contains("mensagem original");
    }

    @Test
    void deveUsarMensagemDaCausaSemSeparador() throws Exception {
        ValueInstantiationException ex = ValueInstantiationException.from(
                parser(), "creator", TypeFactory.defaultInstance().constructType(TestEnum.class),
                new IllegalArgumentException("valor inválido"));

        assertThat(getUserFriendlyDetail(ex))
                .isEqualTo("Invalid value 'valor inválido' for field ''. Allowed values: [ALFA, BETA].");
    }

    @Test
    void deveUsarMensagemDaCausaQuandoSeparadorNoFim() throws Exception {
        ValueInstantiationException ex = ValueInstantiationException.from(
                parser(), "creator", TypeFactory.defaultInstance().constructType(TestEnum.class),
                new IllegalArgumentException("erro: "));

        assertThat(getUserFriendlyDetail(ex))
                .isEqualTo("Invalid value 'erro:' for field ''. Allowed values: [ALFA, BETA].");
    }

    @Test
    void deveRetornarMensagemPadraoParaValueInstantiationNaoEnum() throws Exception {
        ValueInstantiationException ex = ValueInstantiationException.from(
                parser(), "creator", TypeFactory.defaultInstance().constructType(String.class), null);

        assertThat(getUserFriendlyDetail(ex))
                .isEqualTo("The request body contains malformed or invalid JSON.");
    }

    @Test
    void deveRetornarMensagemPadraoParaValueInstantiationSemTipo() throws Exception {
        ValueInstantiationException ex = ValueInstantiationException.from(
                parser(), "creator", null, new IllegalStateException("falha"));

        assertThat(getUserFriendlyDetail(ex))
                .isEqualTo("The request body contains malformed or invalid JSON.");
    }

    @Test
    void deveRetornarDetalheParaPropriedadeDesconhecida() throws Exception {
        UnrecognizedPropertyException ex = new UnrecognizedPropertyException(
                parser(), "extra", null, Object.class, "extra", List.of("extra"));

        assertThat(getUserFriendlyDetail(ex))
                .isEqualTo("Unknown JSON property 'extra'.");
    }

    @Test
    void deveRetornarDetalheParaEstruturaInvalidaSemCampo() throws Exception {
        MismatchedInputException ex = MismatchedInputException.from(
                parser(), String.class, "estrutura");

        assertThat(getUserFriendlyDetail(ex))
                .isEqualTo("Invalid JSON structure.");
    }

    @Test
    void deveRetornarDetalheParaEstruturaInvalidaComCampoEIndice() throws Exception {
        MismatchedInputException ex = MismatchedInputException.from(
                parser(), String.class, "estrutura");
        ex.prependPath(new JsonMappingException.Reference(null, "campo"));
        ex.prependPath(new JsonMappingException.Reference(null, 0));

        assertThat(getUserFriendlyDetail(ex))
                .isEqualTo("Invalid JSON structure for field '[0].campo'.");
    }

    @Test
    void deveRetornarDetalheParaJsonMalformado() throws Exception {
        JsonParseException ex = new JsonParseException(parser(), "json inválido");

        assertThat(getUserFriendlyDetail(ex))
                .isEqualTo("Malformed JSON document.");
    }

    @Test
    void deveEncontrarCausaAninhada() throws Exception {
        InvalidFormatException inner = new InvalidFormatException(
                parser(), "formato", "abc", Long.class);
        inner.prependPath(new JsonMappingException.Reference(null, "valor"));
        RuntimeException outer = new RuntimeException("wrapper", inner);

        assertThat(getUserFriendlyDetail(outer))
                .isEqualTo("Invalid value for field 'valor'. Expected type: Long.");
    }

    @Test
    void deveRetornarMensagemPadraoParaExcecaoDesconhecida() {
        assertThat(getUserFriendlyDetail(new IllegalStateException("desconhecida")))
                .isEqualTo("The request body contains malformed or invalid JSON.");
        assertThat(getUserFriendlyDetail(new RuntimeException((Throwable) null)))
                .isEqualTo("The request body contains malformed or invalid JSON.");
    }

    @Test
    void deveCriarExcecaoComObjectMapper() throws Exception {
        ObjectMapper mapper = new ObjectMapper();

        Throwable ex = null;
        try {
            mapper.readValue("{\"valor\":\"abc\"}", Model.class);
        } catch (Exception e) {
            ex = e;
        }

        assertThat(ex).isNotNull();
        assertThat(getUserFriendlyDetail(ex)).isNotBlank();
    }

    static class Model {
        public long valor;
    }
}
