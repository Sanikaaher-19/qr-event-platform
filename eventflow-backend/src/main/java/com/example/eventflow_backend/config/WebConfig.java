package com.example.eventflow_backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;


/*
|--------------------------------------------------------------------------
| STATIC UPLOAD CONFIGURATION
|--------------------------------------------------------------------------
|
| This configuration tells Spring Boot:
|
| Whenever browser requests:
|
| /uploads/...
|
| serve the file from:
|
| uploads/...
|
|--------------------------------------------------------------------------
*/

@Configuration
public class WebConfig implements WebMvcConfigurer {


    @Override
    public void addResourceHandlers(
            ResourceHandlerRegistry registry
    ) {


        /*
        |--------------------------------------------------------------------------
        | EVENT UPLOADS
        |--------------------------------------------------------------------------
        |
        | URL:
        |
        | /uploads/events/example.png
        |
        | File:
        |
        | uploads/events/example.png
        |
        |--------------------------------------------------------------------------
        */

        registry
                .addResourceHandler("/uploads/**")
                .addResourceLocations("file:uploads/");
    }
}