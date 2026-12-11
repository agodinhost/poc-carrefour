SET plantuml=C:\Users\Public\TOOLS\COMMONS\plantuml-1.2026.10.jar -Dplantuml.include.warning=false -quiet
del *.svg

java -jar %plantuml% -tsvg c4-nivel1-contexto.puml
java -jar %plantuml% -tsvg c4-nivel2-container.puml
java -jar %plantuml% -tsvg c4-nivel3-componente-escrita.puml
java -jar %plantuml% -tsvg c4-nivel3-componente-leitura.puml
java -jar %plantuml% -tsvg c4-nivel4-implantacao.puml
java -jar %plantuml% -tsvg c4-observabilidade-azure.puml
java -jar %plantuml% -tsvg c4-readme-arquitetura.puml
java -jar %plantuml% -tsvg UC01-sequencia-registrar-lancamento.puml
java -jar %plantuml% -tsvg UC02-sequencia-consultar-extrato.puml
java -jar %plantuml% -tsvg UC03-sequencia-acumular-saldo-assincrono.puml
java -jar %plantuml% -tsvg UC04-sequencia-consultar-saldo-consolidado.puml
java -jar %plantuml% -tsvg UC05-sequencia-reconciliar-dlq.puml
java -jar %plantuml% -tsvg UC06-sequencia-dlm-descarregar-dados.puml
java -jar %plantuml% -tsvg UC07-sequencia-consultar-historico-longo.puml

@rem 14 arquivos
@rem c4-observabilidade.puml - parece ser lixo
@rem c4-arquitetura-geral.puml - não existe, é o readme-arquitetura

@rem https://plantuml-stdlib.github.io/C4-PlantUML/
@rem https://github.com/plantuml-stdlib/C4-PlantUML/releases
