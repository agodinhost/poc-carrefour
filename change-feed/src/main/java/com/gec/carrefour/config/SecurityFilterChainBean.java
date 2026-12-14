//package com.gec.carrefour.config;
//
//import static com.gec.commons.XLog.createLogger;
//import static com.gec.commons.XLog.getInstanceId;
//import static org.springframework.security.config.Customizer.withDefaults;
//
//import jakarta.servlet.DispatcherType;
//import org.slf4j.Logger;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.security.config.annotation.web.builders.HttpSecurity;
//import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
//import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
//import org.springframework.security.web.SecurityFilterChain;
//
//@EnableWebSecurity
//@Configuration(proxyBeanMethods = false)
//public class SecurityFilterChainBean {
//
//  public final int instanceId;
//  private final Logger log;
//  private static final String FORECOURT_SCOPE = "SCOPE_forecourt.api";
//
//  /**
//   * <p>DI Constructor.</p>
//   */
//  public SecurityFilterChainBean() {
//    this.instanceId = getInstanceId(SecurityFilterChainBean.class);
//    this.log = createLogger(SecurityFilterChainBean.class);
//    log.info("#{}", instanceId);
//  }
//
//  @Bean("securityFilterChain")
//  public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
//
//    log.debug("#{}, creating securityFilterChain ...", instanceId);
//
//    //TODO improvement, it should be a library utility, later
//    //TODO make patterns and scope config params
//    //TODO there are more configuration options that should be parametrized.
//    //       1. cors
//    //       2. csrf
//
//    final SecurityFilterChain filterChain = http.authorizeHttpRequests((authorizeHttpRequests) ->
//        authorizeHttpRequests
//          .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
//          .requestMatchers("/actuator/**").permitAll()
//          .requestMatchers("/v1/echo/**").hasAuthority(FORECOURT_SCOPE)
//          .requestMatchers("/v1/sites/**").hasAuthority(FORECOURT_SCOPE)
//      )
//      .oauth2ResourceServer((oauth2) -> oauth2.jwt(withDefaults()))
//      .csrf(AbstractHttpConfigurer::disable)
//      .build();
//
//    log.info("#{}, securityFilterChain created", instanceId);
//
//    return filterChain;
//  }
//}
