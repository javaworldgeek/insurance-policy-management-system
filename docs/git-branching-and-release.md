# Git Branching and Release Workflow

## Branches used
- `main`: stable, release-ready code.
- `develop`: integration branch.
- `feature/day-06-read-apis`: Day 06 development branch.

## Day 06 workflow
1. Implemented read APIs and Customer 360 on `feature/day-06-read-apis`.
2. Committed the read API work:
   `feat: implement customer product and application read APIs`
3. Committed the Customer 360 work:
   `feat: implement customer 360 API`
4. Pushed the feature branch to GitHub.
5. Created Pull Request #1 targeting `develop`.
6. GitHub reported no merge conflicts.
7. Pull Request #1 was merged and closed.
8. Checked out local `develop` and ran `git pull origin develop`.
9. Verified that local `develop` was up to date with `origin/develop` and the working tree was clean.
10. Ran `mvn clean compile` successfully on `develop`.

## Merge commit
The local Git history showed:
```text
334aa0b Merge pull request #1 from javaworldgeek/feature/day-06-read-apis
80e1795 feat: implement customer 360 API
28ccf8d feat: implement customer product and application read APIs
```

## Commands used to synchronize develop
```powershell
git checkout develop
git pull origin develop
git status
git log -5 --oneline
mvn clean compile
```

## Next workflow
For the next feature, create a new feature branch from an up-to-date `develop` branch. Continue to use a pull request for integration instead of committing feature work directly to `develop` or `main`.
