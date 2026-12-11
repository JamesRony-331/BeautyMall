package com.wzbc.BeautyMall.entity.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import com.wzbc.BeautyMall.Filter.AccountAuthenticationFilter;
import jakarta.servlet.DispatcherType;
import org.springframework.http.HttpMethod;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.util.Map;

@Configuration
public class SecurityConfig {

    @Autowired
    private AccountAuthenticationFilter accountAuthenticationFilter;

    @Autowired
    private ObjectMapper objectMapper;

    /** 过滤器仅在 Security 链运行，避免 Servlet 容器重复注册。 */
    @Bean
    public FilterRegistrationBean<AccountAuthenticationFilter> accountFilterRegistration() {
        FilterRegistrationBean<AccountAuthenticationFilter> registration =
                new FilterRegistrationBean<>(accountAuthenticationFilter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(@Autowired HttpSecurity http) throws Exception {

        return http
                // 1. 关闭 CSRF 防护：当前采用请求头携带 JWT 的认证方式
                .csrf(csrf -> csrf.disable())

                // 2. 不通过 HttpSession 保存、获取登录状态
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                // 3. 关闭默认的登录、退出及请求缓存机制
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(logout -> logout.disable())
                .requestCache(cache -> cache.disable())

                // 4. 配置接口访问规则
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(
                                "/sys-user/login",
                                "/sys-user/reg"
                        ).permitAll()
                        .requestMatchers("/sys-user/*/info", "/sys-user/*/disable").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/category", "/category/**").permitAll()
                        .requestMatchers("/category", "/category/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/images/product-default.svg").permitAll()
                        .requestMatchers(HttpMethod.GET, "/catalog", "/catalog/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/product", "/product/**").authenticated()
                        .requestMatchers("/product", "/product/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/product-sku", "/product-sku/**").authenticated()
                        .requestMatchers("/product-sku", "/product-sku/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )

                // 5. 配置认证失败、权限不足时的响应
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) -> {
                            response.setStatus(401);
                            response.setContentType("application/json;charset=UTF-8");

                            objectMapper.writeValue(
                                    response.getWriter(),
                                    Map.of(
                                            "code", 401,
                                            "msg", "error",
                                            "info", "请先登录"
                                    )
                            );
                        })

                        .accessDeniedHandler((request, response, exception) -> {
                            response.setStatus(403);
                            response.setContentType("application/json;charset=UTF-8");

                            objectMapper.writeValue(
                                    response.getWriter(),
                                    Map.of(
                                            "code", 403,
                                            "msg", "error",
                                            "info", "无权访问"
                                    )
                            );
                        })
                )

                // 6. 将自定义认证过滤器加入 Spring Security 过滤器链
                .addFilterBefore(
                        accountAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                )

                // 7. 构建安全过滤器链
                .build();
    }
}
