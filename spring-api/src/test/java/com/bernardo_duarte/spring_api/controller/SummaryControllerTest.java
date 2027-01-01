package com.bernardo_duarte.spring_api.controller;

import com.bernardo_duarte.spring_api.dto.SummaryRequest;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

@AutoConfigureTestRestTemplate
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class SummaryControllerTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private static final WireMockServer wireMockServer = new WireMockServer(options().dynamicPort());

    @DynamicPropertySource
    static void apontarParaWireMock(DynamicPropertyRegistry registry) {
        wireMockServer.start();
        registry.add("ai.api.url", wireMockServer::baseUrl);
    }

    @AfterAll
    static void tearDown() {
        wireMockServer.stop();
    }

    @Test
    void shouldSummarizeTextSuccessfully() {
        wireMockServer.stubFor(post(urlEqualTo("/v1/generate"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {
                              "generated_text": "Resumo do WireMock"
                            }
                            """)));

        SummaryRequest request = new SummaryRequest("Texto para resumir");

        ResponseEntity<String> response = restTemplate.postForEntity("/summarize", request, String.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("Resumo do WireMock");
        wireMockServer.verify(postRequestedFor(urlEqualTo("/v1/generate"))
                .withRequestBody(matchingJsonPath("$.text", equalTo("Texto para resumir"))));
    }

    @Test
    void shouldReturnErrorWhenAiApiFails() {
        wireMockServer.stubFor(post(urlEqualTo("/v1/generate"))
                .willReturn(aResponse()
                        .withStatus(500)));

        SummaryRequest request = new SummaryRequest("Texto que causará erro");

        ResponseEntity<String> response = restTemplate.postForEntity("/summarize", request, String.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isEqualTo("Erro ao processar resumo");
    }
}
