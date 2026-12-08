package com.campus;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/** Enables optional external Jakarta Servlet (Tomcat 10.1+) WAR deployment via -Pwar without affecting JAR runs. */
public class ServletInitializer extends SpringBootServletInitializer {
    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
        return application.sources(CampusApplication.class);
    }
}
