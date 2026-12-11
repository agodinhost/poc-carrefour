# BACKLOG

## mais tarde

1. endpoints para consulta histórica / longa.

    - não implementado.

2. IaC

    - escrevi alguns scripts de apoio para o provisionamento, mas não tive tempo de fazer o kubernetes/docker.
    - TEMPLATES modulares, por tipo de projeto (scaffold)
    - não estou usando o Portal DevOps
        estou assumindo a combinação - GitHub -> GitHub Actions -> Terraform/Bicep/Templates ARM -> Azure Portal

3. DevOps

    - github actions no push.
    - apenas quando FONTES forem alterados: rodar o build completo na pipe.
    - apenas quando DOCUMENTOS forem alterados:
        - rodar o script de verificação dos documentos.
        - publicar os documentos no confluence da corporação.
    - tags de finops nos scripts de provisionamento.

4. Observabilidade

    - a stack está pesada, apesar de ser a recomendação oficial da microsoft receio o custo de todas essas ferramentas (e se realmente vale a pena tudo isso).
    - dashboards!
    - alertas!

5. build

    - shared lib para tipos comuns, isso pede multi-module gradle build e não vai dar tempo.
    - vou usar um pacote específico para isso, commons, e vou copiá-lo entre os projetos.
        feio mas funciona

    - baixar libs do artifactory como proxy, jfrog.
    - ArchUnit específico para microsserviços.
    - Dependabot na pipe (para listar CVEs), OWASP
    - limitar libs às BOMs recomendadas para cada tipo de projeto / linguagem (micro service / java 21)

    - manter algumas versões das releases das imagens docker? pesado, ver direito
        isso nos permitiria uma forma rápida de rollback.

    - test container.

6. incluir a pasta para migrations.

    - na POC não foi necessário mas isso complementaria bem o modelo.
    - incluir um runbook de migrations.

7. Segurança
    - a POC pede mTLS (duplo certificado)
    - tenho o cert1 no serviço da API.
    - posso instalar o cert2 (merchant) na máquina onde vou rodar o k6/postman para os testes? (não lembro se o OS resolve isso, ver direito)
    - imagino um processo de criação do cert do merchant, depois enviar por email?
        - vou ter os mesmos problemas de segurança que vimos na Cielo

8. FinOps

    - falta finops das ferramentas de observabilidade.

    - planilha de estimativa simplificada por vendor? vale a pena?
        as 3 clouds fornecem ferramentas online - talvez algo unificado para simplificar e incluir no processo.

9. playbooks, runbooks, templates e modelos

    - os diagramas não aparecem nativamente navegando no github - o github não trata os blocos PlantUML.
        - gerar imagens SVG de todos os diagramas (manter o arquivo .puml e .svg com os mesmos nomes)

    - fechar um scaffold completo desse modelo de trabalho.

    - revisar runbook do togaf, template do arc42 e os templates dos times (ARQUITETURA, DESENVOLVIMENTO e OPERACOES)

10. documentação

    - swagger
    - swagger hub = interfaces-public

## Histórico de Alterações

| Data | Versão | Autor | Alteração | Ticket |
| ---- | ------ | ----- | --------- | ------ |
| 2026-12-08 | 1.0 | Equipe de Arquitetura de Soluções | atualização do backlog da POC | OPS-101 |