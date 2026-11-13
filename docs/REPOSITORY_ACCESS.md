# Repository access policy

Repository: https://github.com/wanggiya/safeAgent
Owner: @wanggiya
Visibility: public (unchanged)

## Desired access

- Only the owner has direct write/admin access to this personal repository.
- Public readers can view/fork the source and propose pull requests; their forks do not change this repository.
- External pull requests to main require owner approval. CODEOWNERS assigns all files to @wanggiya.
- New commits dismiss stale approvals; unresolved review conversations must be resolved before merging.
- Force pushes and branch deletion are disabled for main.
- The owner retains GitHub administrator bypass for direct maintenance and their own changes. Do not add
  other administrators or write collaborators unless the owner explicitly changes this policy.
- No required CI status checks are configured yet; none are claimed to exist.

CODEOWNERS alone does not enforce review. The GitHub branch-protection settings must also require
code-owner review. The source files record the policy; actual remote settings are verified separately.

## Verification

Use the authenticated GitHub account to inspect Settings -> Collaborators, and Settings -> Branches ->
main branch protection. Confirm one required approval, required code-owner review, stale-approval
dismissal, conversation resolution, disabled force pushes/deletion and owner administrator exemption.

The 2026-11-13 pre-publish inspection found the owner as the only collaborator, no invitations, no
deploy keys, and no previous branch protection or rulesets. Visibility was not changed. Final operation
results are recorded in docs/status/IMPLEMENTATION_STATUS.md.

Git attribution stays with the configured human author/committer. Claude Code automatic commit
attribution is disabled in .claude/settings.json. This does not rewrite old commits.

References:
- https://docs.github.com/en/repositories/creating-and-managing-repositories/access-to-repositories
- https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/customizing-your-repository/about-code-owners
- https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-protected-branches/about-protected-branches
