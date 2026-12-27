@description('Região do Azure onde todos os recursos serão alocados')
param location string = 'brazilsouth'

@description('Ambiente da aplicação para ajuste de retenção e métricas')
@allowed(['dev', 'hml', 'prd'])
param environment string = 'dev'

// Nomenclatura dos recursos
var vnetName = 'vnet-poc-carrefour'
var appConfigName = 'appcs-poc-carrefour'
var logAnalyticsName = 'log-poc-carrefour'
var appInsightsName = 'appi-poc-carrefour'
var cosmosAccountName = 'cosmos-poc-carrefour'
var cosmosDbName = 'FluxoDeCaixaDB'
var serviceBusName = 'sb-poc-carrefour'

// 1. Rede Virtual e Subredes
resource vnet 'Microsoft.Network/virtualNetworks@2023-05-01' = {
  name: vnetName
  location: location
  properties: {
    addressSpace: {
      addressPrefixes: [
        '10.0.0.0/16'
      ]
    }
    subnets: [
      {
        name: 'snet-app'
        properties: {
          addressPrefix: '10.0.1.0/24'
        }
      }
      {
        name: 'snet-pe'
        properties: {
          addressPrefix: '10.0.2.0/24'
        }
      }
    ]
  }
}

// 2. Azure App Configuration (Gerenciamento de Labels/Perfis)
resource appConfig 'Microsoft.AppConfiguration/configurationStores@2023-03-01' = {
  name: appConfigName
  location: location
  sku: {
    name: 'free'
  }
}

// 3. Log Analytics Workspace (Retenção: Dev=7d, Hml=30d, Prd=90d)
resource logAnalytics 'Microsoft.OperationalInsights/workspaces@2022-10-01' = {
  name: logAnalyticsName
  location: location
  properties: {
    sku: {
      name: 'PerGB2018'
    }
    retentionInDays: environment == 'prd' ? 90 : (environment == 'hml' ? 30 : 7)
  }
}

// 4. Application Insights (OpenTelemetry Coletor)
resource appInsights 'Microsoft.Insights/components@2020-02-02' = {
  name: appInsightsName
  location: location
  kind: 'web'
  properties: {
    Application_Type: 'web'
    WorkspaceResourceId: logAnalytics.id
  }
}

// 5. Azure Cosmos DB Account (NoSQL Serverless API)
resource cosmosAccount 'Microsoft.DocumentDB/databaseAccounts@2023-09-15' = {
  name: cosmosAccountName
  location: location
  kind: 'GlobalDocumentDB'
  properties: {
    databaseAccountOfferType: 'Standard'
    consistencyPolicy: {
      defaultConsistencyLevel: 'Session'
    }
    capabilities: [
      {
        name: 'EnableServerless'
      }
    ]
    locations: [
      {
        locationName: location
        failoverPriority: 0
        isZoneRedundant: false
      }
    ]
  }
}

// Banco de Dados NoSQL
resource cosmosDb 'Microsoft.DocumentDB/databaseAccounts/sqlDatabases@2023-09-15' = {
  parent: cosmosAccount
  name: cosmosDbName
  properties: {
    resource: {
      id: cosmosDbName
    }
  }
}

// Container 1: Lancamentos (Partition Key: /comercianteId, TTL: 365d)
resource containerLancamentos 'Microsoft.DocumentDB/databaseAccounts/sqlDatabases/containers@2023-09-15' = {
  parent: cosmosDb
  name: 'Lancamentos'
  properties: {
    resource: {
      id: 'Lancamentos'
      partitionKey: {
        paths: [
          '/comercianteId'
        ]
        kind: 'Hash'
      }
      defaultTtl: 31536000 // 365 dias em segundos
    }
  }
}

// Container 2: SaldosDiarios (Partition Key: /comercianteId, TTL: 730d)
resource containerSaldos 'Microsoft.DocumentDB/databaseAccounts/sqlDatabases/containers@2023-09-15' = {
  parent: cosmosDb
  name: 'SaldosDiarios'
  properties: {
    resource: {
      id: 'SaldosDiarios'
      partitionKey: {
        paths: [
          '/comercianteId'
        ]
        kind: 'Hash'
      }
      defaultTtl: 63072000 // 730 dias em segundos
    }
  }
}

// 6. Azure Service Bus Namespace, Tópico e Subscription
resource serviceBus 'Microsoft.ServiceBus/namespaces@2022-10-01-preview' = {
  name: serviceBusName
  location: location
  sku: {
    name: 'Standard'
    tier: 'Standard'
  }
}

resource topicLancamentos 'Microsoft.ServiceBus/namespaces/topics@2022-10-01-preview' = {
  parent: serviceBus
  name: 'lancamentos-realizados'
}

resource subConsolidacao 'Microsoft.ServiceBus/namespaces/topics/subscriptions@2022-10-01-preview' = {
  parent: topicLancamentos
  name: 'sub-consolidacao'
  properties: {
    maxDeliveryCount: 5
    deadLetteringOnMessageExpiration: true
  }
}

// Output dos parâmetros de conexão para configurar no seu Spring Boot
output APPLICATIONINSIGHTS_CONNECTION_STRING string = appInsights.properties.ConnectionString
output APPCONFIG_ENDPOINT string = appConfig.properties.endpoint
output COSMOS_ENDPOINT string = cosmosAccount.properties.documentEndpoint
