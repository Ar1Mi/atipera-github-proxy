package com.atipera.task;

import java.util.List;

// Models mapped from GitHub API
record GithubOwner(String login) {}
record GithubRepository(String name, GithubOwner owner, boolean fork) {}

record GithubCommit(String sha) {}
record GithubBranch(String name, GithubCommit commit) {}

// DTOs for the API Response
record BranchDto(String name, String lastCommitSha) {}
record RepositoryDto(String repositoryName, String ownerLogin, List<BranchDto> branches) {}

// Error DTO
record ErrorResponse(int status, String message) {}
