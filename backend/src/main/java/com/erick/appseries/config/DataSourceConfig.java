package com.erick.appseries.config;

import com.zaxxer.hikari.HikariDataSource;
import java.net.URI;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataSourceConfig {

    @Bean
    public DataSource dataSource(
            @Value("${spring.datasource.url}") String url,
            @Value("${spring.datasource.username}") String username,
            @Value("${spring.datasource.password}") String password) {
        HikariDataSource dataSource = new HikariDataSource();
        if (url.startsWith("postgres://") || url.startsWith("postgresql://")) {
            URI uri = URI.create(url);
            String query = uri.getRawQuery() == null ? "?sslmode=require" : "?" + uri.getRawQuery();
            dataSource.setJdbcUrl("jdbc:postgresql://" + uri.getHost()
                    + (uri.getPort() > 0 ? ":" + uri.getPort() : "") + uri.getPath() + query);
            String userInfo = uri.getUserInfo();
            if (userInfo != null && userInfo.contains(":")) {
                dataSource.setUsername(userInfo.substring(0, userInfo.indexOf(':')));
                dataSource.setPassword(userInfo.substring(userInfo.indexOf(':') + 1));
            } else {
                dataSource.setUsername(username);
                dataSource.setPassword(password);
            }
        } else {
            dataSource.setJdbcUrl(url);
            dataSource.setUsername(username);
            dataSource.setPassword(password);
        }
        return dataSource;
    }
}
