# BACKLOG

## Business Backlog

   - [ ] UC07 - endpoints para consulta histórica / longa.

## ENABLERS

1. IaC

  - [ ] escrevi alguns scripts de apoio para o provisionamento, mas não tive tempo de fazer o kubernetes/docker.
  - [ ] TEMPLATES modulares, por tipo de projeto (scaffold)
  - [x] não estou usando o Portal DevOps.
    - estou assumindo a combinação - GitHub -> GitHub Actions -> Terraform/Bicep/Templates ARM -> Azure Portal

2. DevOps

  - [ ] github actions no push.
  - [ ] apenas quando FONTES forem alterados:
    - [ ] rodar o build completo na pipe.
  - [ ] apenas quando DOCUMENTOS forem alterados:
    - [ ] rodar o script de verificação dos documentos.
    - [ ] publicar os documentos no confluence da corporação.
  - [ ] tags de finops nos scripts de provisionamento.

3. Observabilidade

  - [ ] a stack está pesada, apesar de ser a recomendação oficial da microsoft receio o custo de todas essas ferramentas (e se realmente vale a pena tudo isso).
  - [ ] dashboards!
  - [ ] alertas!

4. build

  - [x] shared lib para tipos comuns, isso pede multi-module gradle build e não vai dar tempo.
  - [x] vou usar um pacote específico para isso, commons, e vou copiá-lo entre os projetos.

  - [ ] baixar libs do artifactory como proxy, jfrog.
  - [ ] ArchUnit específico para microsserviços.
  - [ ] Dependabot na pipe (para listar CVEs), OWASP
  - [ ] limitar libs às BOMs recomendadas para cada tipo de projeto / linguagem (micro service / java 21)

  - [ ] manter algumas versões das releases das imagens docker? pesado, ver isso direito, isso nos permitiria uma forma rápida de rollback.

  - [ ] test container.

  - [ ] incluir **Migrations** na POC não foi necessário mas isso complementaria bem o modelo.

5. Segurança

  - [ ] a POC pede mTLS (duplo certificado)
  - [ ] tenho o cert1 no serviço da API.
  - [ ] posso instalar o cert2 (merchant) na máquina onde vou rodar o k6/postman para os testes? (não lembro se o OS resolve isso, ver direito)
  - [ ] imagino um processo de criação do cert do merchant, depois enviar por email?
      - vou ter os mesmos problemas de segurança que vimos na Cielo

6. FinOps

  - [ ] falta finops das ferramentas de observabilidade.

  - [ ] planilha de estimativa simplificada por vendor? vale a pena?
    - as 3 clouds fornecem ferramentas online.
    - talvez algo unificado para simplificar e incluir no processo.
    - preciso de algo que calcule a estimativa de preço dinamicamente para uma carga parametrizada.

7. playbooks, runbooks, templates e modelos

  - [x] os diagramas não aparecem nativamente navegando no github - o github não trata os blocos PlantUML.
  - [x] gerar imagens SVG de todos os diagramas (manter o arquivo .puml e .svg com os mesmos nomes)

  - [ ] fechar um scaffold completo desse modelo de trabalho.

  - [ ] revisar runbook do togaf.
  - [ ] revisar template do arc42.
  - [ ] revisar os templates dos times (ARQUITETURA, DESENVOLVIMENTO e OPERACOES).
  - [ ] incluir um runbook de migrations.

10. documentação

  - [x] swagger.
  - [ ] swagger hub = interfaces-public = asyncapi.yaml

## Histórico de Alterações

| Data | Versão | Autor | Alteração | Ticket |
| ---- | ------ | ----- | --------- | ------ |
| 2026-12-15 | 1.0 | Anaximandro de Godinho | atualização do backlog da POC | OPS-102 |
| 2026-12-08 | 1.0 | Anaximandro de Godinho | atualização do backlog da POC | OPS-101 |