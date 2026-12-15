Pense assim:

```text
IntelliJ Code Style XML  → regras detalhadas de formatação Java
.editorconfig            → regras universais do editor
Checkstyle               → convenções obrigatórias
```

O .editorconfig serve para coisas que independem da IDE:
```properties
root = true

[*]
charset = utf-8
end_of_line = lf
insert_final_newline = true
trim_trailing_whitespace = true

[*.java]
indent_style = space
indent_size = 4
max_line_length = 120

[*.{json,yml,yaml}]
indent_style = space
indent_size = 2
```

Isso garante que qualquer editor use:
- UTF-8
- LF
- 4 espaços
- newline no final do arquivo
- remoção de espaços em branco desnecessários

Mas ele não consegue expressar as preferências avançadas que você quer, como:
```java
public CustomerService(
   CustomerRepository repository,
   CustomerMapper mapper,
   EventPublisher publisher
) {
}
```
ou
```java
public ResponseEntity<CustomerDto> createCustomer(
   @Valid @RequestBody CreateCustomerRequest request,
   @RequestHeader("x-correlation-id") String correlationId
) {
}
```

Essas regras continuam sendo configuradas no formatter do IntelliJ e exportadas para um XML.

Para um guia corporativo Java 21 + Spring Boot, eu escreveria algo como:

- Formatação de código: IntelliJ Code Style (versionado em config/intellij-java-style.xml)
- Configuração comum dos editores: .editorconfig
- Validação das convenções: Checkstyle
- Análise estática: SpotBugs e PMD
- Cobertura: JaCoCo
- Qualidade contínua: SonarQube

Ou seja, no seu caso o XML do IntelliJ é a fonte da verdade para formatação Java, e o .editorconfig apenas complementa com regras genéricas de editor. Isso é bastante comum em times que adotam uma formatação mais opinativa e legível para Spring Boot.