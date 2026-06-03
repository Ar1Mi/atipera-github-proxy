# Atipera GitHub Proxy

REST API proxy for the GitHub API. Returns a user's non-fork repositories with branch details (name and last commit SHA).

## Tech Stack

- Java 25
- Spring Boot 4
- Gradle (Kotlin DSL)
- WireMock (integration tests)

## Running Locally

```bash
./gradlew bootRun
```

The application starts on port `8080`.

## Running Tests

```bash
./gradlew test
```

## Usage Examples

### List user repositories
```bash
curl -H "Accept: application/json" http://localhost:8080/api/users/octocat/repositories
```

Response (200 OK):
```json
[
  {
    "repositoryName": "Hello-World",
    "ownerLogin": "octocat",
    "branches": [
      {
        "name": "master",
        "lastCommitSha": "7fd1a60b01f91b314f59955a4e4d4e80d8edf11d"
      }
    ]
  }
]
```

### Non-existing user
```bash
curl -H "Accept: application/json" http://localhost:8080/api/users/non-existing-user/repositories
```

Response (404 Not Found):
```json
{
  "status": 404,
  "message": "User not found"
}
```

