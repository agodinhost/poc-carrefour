//package com.gec.carrefour.config;
//
//import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
//import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
//import org.apache.hc.client5.http.impl.classic.HttpClients;
//import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
//import org.springframework.web.client.RestTemplate;
//import org.zalando.logbook.Logbook;
//import org.zalando.logbook.spring.LogbookClientHttpRequestInterceptor;
//
//@Configuration
//@SuppressWarnings("PMD.CloseResource")
//public class RestTemplateBean {
//
//  private final Logbook logbook;
//
//  public RestTemplateBean(Logbook logbook) {
//    this.logbook = logbook;
//  }
//
//  @Bean
//  public RestTemplate restTemplate() {
//    PoolingHttpClientConnectionManager connectionManager = new PoolingHttpClientConnectionManager();
//    connectionManager.setDefaultMaxPerRoute(100);
//    connectionManager.setMaxTotal(2000);
//
//    CloseableHttpClient closeableHttpClient =
//        HttpClientBuilder.create()
//            .disableRedirectHandling()
//            .setConnectionManager(connectionManager)
//            .build();
//    HttpComponentsClientHttpRequestFactory requestFactory
//        = new HttpComponentsClientHttpRequestFactory(HttpClients.createDefault());
//    requestFactory.setHttpClient(closeableHttpClient);
//
//    LogbookClientHttpRequestInterceptor interceptor = new LogbookClientHttpRequestInterceptor(logbook);
//    RestTemplate restTemplate = new RestTemplate(requestFactory);
//    restTemplate.getInterceptors().add(interceptor);
//    return restTemplate;
//  }
//}
