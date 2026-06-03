package com.atipera.task;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
class GithubService {

    private final GithubClient githubClient;

    GithubService(GithubClient githubClient) {
        this.githubClient = githubClient;
    }

    List<RepositoryDto> getUserRepositories(String username) {
        List<GithubRepository> repos = githubClient.getUserRepositories(username);

        if (repos == null) {
            return List.of();
        }

        return repos.stream()
                .filter(repo -> !repo.fork())
                .map(repo -> {
                    List<GithubBranch> branches = githubClient.getRepositoryBranches(username, repo.name());
                    List<BranchDto> branchDtos = branches == null ? List.of() : branches.stream()
                            .map(b -> new BranchDto(b.name(), b.commit().sha()))
                            .toList();
                    return new RepositoryDto(repo.name(), repo.owner().login(), branchDtos);
                })
                .toList();
    }
}
