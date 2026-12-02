package com.example.dds.secu;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
@EnableWebSecurity
public class WebSecu {

    @Bean
    public PasswordEncoder encoder(AdherentService adherentService) {
        return adherentService.encoder;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        var mvc = PathPatternRequestMatcher.withDefaults();

        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(mvc.matcher("/admin/**")).hasRole("ADMIN")
                // Pages publiques
                .requestMatchers(
                    mvc.matcher("/"), 
                    mvc.matcher("/logement/**"),
                    mvc.matcher("/activites/**"),
                    mvc.matcher("/formInscription"), 
                    mvc.matcher("/formConnexion"),
                    mvc.matcher("/info"),
                    mvc.matcher("/meteo.js"),  
                    mvc.matcher("/css/**"),
                    mvc.matcher("/api/graphe.jsonld"),
                    mvc.matcher("/images/**"),
                    mvc.matcher("/error"),
                    mvc.matcher("/uploads/**")
                ).permitAll()
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/formConnexion") 
                .usernameParameter("email")   
                .passwordParameter("mdp")    
                .defaultSuccessUrl("/", true)
                .permitAll()
            )
            .logout(logout -> logout
                .logoutSuccessUrl("/")
                .permitAll()
            );

        return http.build();
    }
}