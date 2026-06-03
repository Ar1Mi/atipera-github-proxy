package com.atipera.task;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.client.RestClient;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GithubProxyIntegrationTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("github.api.url", wireMock::baseUrl);
    }

    @LocalServerPort
    private int port;

    private RestClient restClient;

    @BeforeEach
    void setUp() {
        restClient = RestClient.builder().baseUrl("http://localhost:" + port).build();
    }

    @Test
    void shouldReturnUserRepositoriesWithBranches() {
        // given
        String username = "testuser";
        wireMock.stubFor(get(urlEqualTo("/users/" + username + "/repos"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                                [
                                  {
                                    "name": "repo1",
                                    "owner": { "login": "testuser" },
                                    "fork": false
                                  },
                                  {
                                    "name": "repo-fork",
                                    "owner": { "login": "testuser" },
                                    "fork": true
                                  }
                                ]
                                """)));

        wireMock.stubFor(get(urlEqualTo("/repos/" + username + "/repo1/branches"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                                [
                                  {
                                    "name": "main",
                                    "commit": { "sha": "1234567890abcdef" }
                                  }
                                ]
                                """)));

        // when
        ResponseEntity<RepositoryDto[]> response = restClient.get()
                .uri("/api/users/" + username + "/repositories")
                .header("Accept", MediaType.APPLICATION_JSON_VALUE)
                .retrieve()
                .toEntity(RepositoryDto[].class);

        // then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        RepositoryDto[] body = response.getBody();
        assertThat(body).hasSize(1);
        assertThat(body[0].repositoryName()).isEqualTo("repo1");
        assertThat(body[0].ownerLogin()).isEqualTo("testuser");
        assertThat(body[0].branches()).hasSize(1);
        assertThat(body[0].branches().get(0).name()).isEqualTo("main");
        assertThat(body[0].branches().get(0).lastCommitSha()).isEqualTo("1234567890abcdef");
    }

    @Test
    void shouldReturn404WhenUserNotFound() {
        // given
        String username = "nonexistinguser";
        wireMock.stubFor(get(urlEqualTo("/users/" + username + "/repos"))
                .willReturn(aResponse()
                        .withStatus(404)
                        .withHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                                {
                                  "message": "Not Found",
                                  "documentation_url": "https://docs.github.com/rest/repos/repos#list-repositories-for-a-user"
                                }
                                """)));

        // when
        ResponseEntity<ErrorResponse> response = restClient.get()
                .uri("/api/users/" + username + "/repositories")
                .header("Accept", MediaType.APPLICATION_JSON_VALUE)
                .retrieve()
                .onStatus(status -> status.value() == 404, (req, res) -> {
                    // Do nothing, let it return the entity instead of throwing exception
                })
                .toEntity(ErrorResponse.class);

        // then
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(404);
        assertThat(body.message()).isEqualTo("User not found");
    }
}
