## Summary

<!-- Describe what this PR changes and link any related issues (e.g., Closes #12). -->

## Type of Change

- [ ] Bug fix
- [ ] New feature
- [ ] UI / Material 3 Expressive refinement
- [ ] AI router / XML agent / VFS improvement
- [ ] Build pipeline / CI / Documentation

## Verification Checklist

- [ ] `./gradlew testGithubDebugUnitTest` passes locally
- [ ] `./gradlew assembleGithubDebug` compiles cleanly
- [ ] No hardcoded API keys, tokens, or signing secrets
- [ ] Preserves `VirtualFileSystem` canonical path confinement and `SafeWebPageReader` SSRF checks
- [ ] Preserves Material 3 Expressive adaptive layout (`NavigationBar` / `NavigationRail`) and `48.dp` touch targets
- [ ] Any new dependency is GPLv3-compatible and listed in `THIRD_PARTY_LICENSES.md`

## Screenshots / Notes (Optional)

<!-- Attach screenshots for UI changes or compiler logs for build-engine changes. -->
