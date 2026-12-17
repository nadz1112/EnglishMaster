package com.DA.EngMaster.Controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.i18n.CookieLocaleResolver;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;
import org.springframework.web.servlet.support.RequestContextUtils;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Duration;
import java.util.Locale;

@Configuration
class UiLocaleConfig implements WebMvcConfigurer {
    private static final Locale VIETNAMESE = Locale.forLanguageTag("vi");

    @Bean
    LocaleResolver localeResolver() {
        var resolver = new CookieLocaleResolver("engmaster-language");
        resolver.setDefaultLocale(VIETNAMESE);
        resolver.setCookieMaxAge(Duration.ofDays(365));
        resolver.setCookieHttpOnly(true);
        resolver.setCookiePath("/");
        return resolver;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        var language = new LocaleChangeInterceptor() {
            @Override
            protected Locale parseLocaleValue(String value) {
                return switch (value) {
                    case "vi" -> VIETNAMESE;
                    case "en" -> Locale.ENGLISH;
                    default -> throw new IllegalArgumentException("Unsupported interface language");
                };
            }
        };
        language.setParamName("lang");
        language.setHttpMethods("GET");
        language.setIgnoreInvalidLocale(true);
        registry.addInterceptor(language).addPathPatterns("/MainUI", "/MainUI/**")
                .excludePathPatterns("/MainUI/ChatAI");
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler,
                                   ModelAndView view) {
                if (view == null || view.getViewName() == null || !view.getViewName().startsWith("MainUI/")
                        || view.getViewName().equals("MainUI/ChatAI")) {
                    return;
                }
                String next = "en".equals(RequestContextUtils.getLocale(request).getLanguage()) ? "vi" : "en";
                // Resolve to the current page and retain its filters, course IDs and other query parameters.
                var url = UriComponentsBuilder.fromPath(request.getRequestURI())
                        .query(request.getQueryString()).replaceQueryParam("lang", next);
                view.addObject("languageSwitchUrl", url.build().toUriString());
                view.addObject("nextLanguage", next);
            }
        }).addPathPatterns("/MainUI", "/MainUI/**");
    }
}
