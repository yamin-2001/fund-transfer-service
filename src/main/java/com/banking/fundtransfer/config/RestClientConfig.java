package com.banking.fundtransfer.config;

import io.micrometer.observation.ObservationRegistry;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder(ObservationRegistry observationRegistry) {
        // The registry makes every outgoing call a span and adds the trace headers.
        return RestClient.builder().observationRegistry(observationRegistry);
    }
    @Bean
    public RestClient accountRestClient(@LoadBalanced RestClient.Builder builder, ServicesProperties services) {
        return create(builder, services.account());
    }

    @Bean
    public RestClient feeRestClient(@LoadBalanced RestClient.Builder builder, ServicesProperties services) {
        return create(builder, services.chargeFee());
    }

    @Bean
    public RestClient otpRestClient(@LoadBalanced RestClient.Builder builder, ServicesProperties services) {
        // Sending a code can be slow (it waits for the email service). Checking one must answer fast.
        return create(builder, services.otp(), 5000);
    }
    private RestClient create(RestClient.Builder builder, String baseUrl) {
        return create(builder, baseUrl, 10000);   // keep the value you already had here
    }
    private RestClient create(RestClient.Builder builder, String baseUrl, int readTimeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(readTimeoutMs);

        return builder.clone()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    @Bean
    public RestClient cbsRestClient(@LoadBalanced RestClient.Builder builder, ServicesProperties services) {
        return create(builder, services.cbs());
    }

    @Bean
    public RestClient notificationRestClient(@LoadBalanced RestClient.Builder builder, ServicesProperties services) {
        return create(builder, services.notification());
    }


}