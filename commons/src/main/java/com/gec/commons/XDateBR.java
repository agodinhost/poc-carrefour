package com.gec.commons;

import com.gec.commons.exceptions.RegraNegocioException;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser de parâmetros de data da API.
 * <p>
 * O formato esperado no Brasil é "dd/MM/yyyy". O formato ISO "yyyy-MM-dd" também é
 * aceito como fallback. Qualquer outro valor (ou data inexistente) gera
 * {@link RegraNegocioException}.
 * </p>
 */
public final class XDateBR {

    /**
     * Formato "dd/MM/yyyy": dia com 2 dígitos, mês com 2 dígitos, ano com 4 dígitos.
     */
    private static final Pattern PADRAO = Pattern.compile("^(\\d{2})/(\\d{2})/(\\d{4})$");

    /**
     * <p>Private constructor.</p>
     */
    private XDateBR() {
        /* private constructor, should not be instantiated! */
    }

    /**
     * Converte um valor de parâmetro de data no formato "dd/MM/yyyy" (ou "yyyy-MM-dd").
     *
     * @param valor         valor do parâmetro da requisição.
     * @param nomeParametro nome do parâmetro, usado na mensagem de erro.
     * @return o {@link LocalDate} correspondente.
     * @throws RegraNegocioException se o valor não puder ser interpretado como uma data válida.
     */
    public static LocalDate parse(String valor, String nomeParametro) {
        if (valor == null || valor.isBlank()) {
            throw new RegraNegocioException("O parâmetro '{}' é obrigatório e deve estar no formato dd/MM/yyyy.", nomeParametro);
        }

        Matcher matcher = PADRAO.matcher(valor);
        if (matcher.matches()) {
            int dia = Integer.parseInt(matcher.group(1));
            int mes = Integer.parseInt(matcher.group(2));
            int ano = Integer.parseInt(matcher.group(3));
            try {
                return LocalDate.of(ano, mes, dia);
            } catch (DateTimeException e) {
                throw new RegraNegocioException("Data inválida para o parâmetro '{}': '{}'. O formato esperado é dd/MM/yyyy.", nomeParametro, valor);
            }
        }

        try {
            return LocalDate.parse(valor);
        } catch (DateTimeParseException e) {
            throw new RegraNegocioException("Data inválida para o parâmetro '{}': '{}'. O formato esperado é dd/MM/yyyy.", nomeParametro, valor);
        }
    }
}
