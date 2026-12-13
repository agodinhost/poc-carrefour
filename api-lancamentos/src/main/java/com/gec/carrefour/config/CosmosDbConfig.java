//package com.gec.carrefour.config;
//
//import static com.gec.commons.XLog.createLogger;
//import static com.gec.commons.XLog.getInstanceId;
//import static com.gec.commons.XString.mask;
//
//import org.springframework.boot.context.properties.ConfigurationProperties;
//import org.springframework.boot.context.properties.bind.DefaultValue;
//
///**
// * <p>The containerSites and containerTransactions should be changed into the forecourt and adapter.</p>
// */
//@ConfigurationProperties(prefix = "azure.cosmos")
//public class CosmosDbConfig {
//
//  public final int instanceId;
//
//  public final String uri;
//  public final String key;
//  public final String database;                       /* TODO: rename to databaseName */
//  public final String container;                      /* TODO: excluir, verificar onde está em uso */
//
//  public final Integer timeout;   /* TODO: verificar onde está em uso e para quê serve */
//  public final Integer interval;  /* TODO: verificar onde está em uso e para quê serve */
//
//  public final String transactionsContainerName;
//  public final String transactionsContainerPartition; /* TODO: rename to partitionKeyPath */
//  public final Integer transactionsContainerTTL;
//  public final String sitesContainerName;
//  public final String sitesContainerPartition;        /* TODO: rename to partitionKeyPath */
//  public final Integer sitesContainerTTL;
//
//  //TODO: TTL unit?
//  //TODO: TTL null? como representar?
//
//  public CosmosDbConfig(
//    String uri,
//    String key,
//    String database,
//    String container,
//    Integer timeout,
//    Integer interval,
//    @DefaultValue("transactionsPK2")
//    String transactionsContainerName,
//    @DefaultValue("/transactionId")
//    String transactionsContainerPartition,
//    @DefaultValue("600")
//    Integer transactionsContainerTTL,
//    @DefaultValue("sites")
//    String sitesContainerName,
//    @DefaultValue("/siteId")
//    String sitesContainerPartition,
//    @DefaultValue("120")
//    Integer sitesContainerTTL
//  ) {
//    this.uri = uri;
//    this.key = key;
//    this.database = database;
//    this.container = container;
//    this.timeout = timeout;
//    this.interval = interval;
//    this.transactionsContainerName = transactionsContainerName;
//    this.transactionsContainerPartition = transactionsContainerPartition;
//    this.transactionsContainerTTL = transactionsContainerTTL;
//    this.sitesContainerName = sitesContainerName;
//    this.sitesContainerPartition = sitesContainerPartition;
//    this.sitesContainerTTL = sitesContainerTTL;
//
//    this.instanceId = getInstanceId(CosmosDbConfig.class);
//    final var log = createLogger(CosmosDbConfig.class);
//    log.debug("#{}, === begin", instanceId);
//    log.info("#{}, uri={}", instanceId, uri);
//    log.info("#{}, key={}", instanceId, mask(key, 4));
//    log.info("#{}, database={}", instanceId, database);
//    log.info("#{}, container={}", instanceId, container);
//    log.info("#{}, timeout={}", instanceId, timeout);
//    log.info("#{}, interval={}", instanceId, interval);
//    log.info("#{}, transactionsContainerName={}", instanceId, transactionsContainerName);
//    log.info("#{}, transactionsContainerPartition={}", instanceId, transactionsContainerPartition);
//    log.info("#{}, transactionsContainerTTL={}", instanceId, transactionsContainerTTL);
//    log.info("#{}, sitesContainerName={}", instanceId, sitesContainerName);
//    log.info("#{}, sitesContainerPartition={}", instanceId, sitesContainerPartition);
//    log.info("#{}, sitesContainerTTL={}", instanceId, sitesContainerTTL);
//    log.debug("#{}, === end", instanceId);
//  }
//}
