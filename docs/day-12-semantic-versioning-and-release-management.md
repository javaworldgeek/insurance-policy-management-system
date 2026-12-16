# Day 12 - Semantic Versioning and Release Management

## 1. Overview

Semantic Versioning provides a consistent way to identify application releases.

The Insurance Policy Management System uses a versioning strategy based on:

```text
MAJOR.MINOR.PATCH
```

The Maven project version is used to identify the application artifact, while Git tags identify release points in the source code history.

GitHub Actions automates release validation, application packaging, and GitHub Release publication.

## 2. Semantic Versioning Format

A semantic version contains three numeric components:

| Component | Meaning | Example |
|---|---|---|
| MAJOR | Incompatible API or functionality changes | 1.0.0 |
| MINOR | Backward-compatible functionality additions | 0.2.0 |
| PATCH | Backward-compatible bug fixes | 0.1.1 |

### Version examples

- `0.1.0` - Initial development milestone.
- `0.2.0` - Backward-compatible feature additions.
- `0.2.1` - Bug fix release.
- `1.0.0` - First stable major release.

Version changes should communicate the impact of application changes to users and maintainers.

## 3. Snapshot and Release Versions

Maven supports development versions using the `SNAPSHOT` suffix.

Example:

```text
0.1.0-SNAPSHOT
```

A snapshot represents work in progress and may be updated as development continues.

A stable release version does not contain the `SNAPSHOT` suffix.

Example:

```text
0.1.0
```

The distinction helps separate ongoing development builds from versioned release artifacts.

## 4. Maven Project Version

The Maven project version is configured in `pom.xml`.

Current project version:

```xml
<version>0.1.0-SNAPSHOT</version>
```

The project uses the Maven Versions Plugin to update the version.

Example command:

```powershell
.\mvnw.cmd versions:set "-DnewVersion=0.2.0-SNAPSHOT"
```

The resulting version can be verified using:

```powershell
.\mvnw.cmd help:evaluate "-Dexpression=project.version" -q -DforceStdout
```

Version changes should be committed to source control and validated through the CI workflow.

## 5. Git Tags and Release Identification

Git tags identify specific commits in repository history.

The project uses a `v` prefix for release tags.

Examples:

```text
v0.1.0
v0.2.0
v1.0.0
```

A stable release tag should point to the commit containing the corresponding stable Maven project version.

The tag and Maven version must match, excluding the `v` prefix.

For example:

| Git tag | Maven version | Result |
|---|---|---|
| `v0.1.0` | `0.1.0` | Valid |
| `v0.2.0` | `0.2.0` | Valid |
| `v0.1.0` | `0.1.0-SNAPSHOT` | Invalid |
| `v0.2.0` | `0.1.0` | Invalid |

## 6. Release Workflow

The release workflow is configured in:

```text
.github/workflows/release.yml
```

It is triggered when a Git tag matching the `v*` pattern is pushed.

The workflow performs the following operations:

1. Checkout the repository.
2. Configure Java 21.
3. Extract the version from the Git tag.
4. Validate the tag format.
5. Read the Maven project version.
6. Compare the Git tag version with the Maven version.
7. Execute Maven `clean verify`.
8. Verify the expected versioned JAR exists.
9. Calculate the SHA-256 checksum.
10. Publish a GitHub Release with generated release notes and the executable JAR.

## 7. Release Version Validation

The workflow validates stable semantic versions using the format:

```text
MAJOR.MINOR.PATCH
```

The current validation accepts numeric major, minor, and patch components.

The workflow compares the tag version with the Maven project version.

A mismatch causes the workflow to fail before publishing a release.

This prevents an incorrectly versioned JAR from being published under a different release tag.

The current validation does not support prerelease suffixes such as `-alpha`, `-beta`, or `-rc.1`.

## 8. GitHub Release Publication

The release workflow uses:

```yaml
permissions:
  contents: write
```

This permission allows the workflow to publish a GitHub Release.

The workflow uses:

```yaml
uses: softprops/action-gh-release@v2
```

It publishes:

- A GitHub Release associated with the Git tag.
- Automatically generated release notes.
- The versioned executable JAR as a release asset.

The expected artifact name follows the Maven project version:

```text
insurance-policy-service-0.1.0.jar
```

A GitHub Release provides a stable location for distributing a versioned application artifact.

## 9. Release Artifact Integrity

The release workflow calculates a SHA-256 checksum for the generated JAR.

The checksum can be used by consumers to verify that a downloaded file matches the published artifact.

Example command:

```powershell
Get-FileHash .\insurance-policy-service-0.1.0.jar -Algorithm SHA256
```

The checksum must be compared against a trusted checksum for the same artifact.

A checksum provides integrity verification but does not independently establish the authenticity of the build or publisher.

## 10. Release Management Procedure

The intended stable release procedure is:

1. Complete development and merge the required changes.
2. Ensure the repository is in a release-ready state.
3. Update the Maven version in `pom.xml` by removing the `SNAPSHOT` suffix.
4. Commit the stable version change.
5. Push the release-ready commit.
6. Create a Git tag matching the Maven version, using the `v` prefix.
7. Push the tag to GitHub.
8. Allow the release workflow to validate and build the application.
9. Verify that the GitHub Release and JAR asset are published successfully.

Example tag commands for a future stable `0.1.0` release:

```powershell
git tag -a v0.1.0 -m "Release v0.1.0"
git push origin v0.1.0
```

These commands are examples only. They must not be executed while the Maven project version remains `0.1.0-SNAPSHOT`.

## 11. Current Release Status

The current Maven project version is:

```text
0.1.0-SNAPSHOT
```

The release workflow has been configured and merged into the `develop` branch.

The workflow is designed to execute when a matching Git tag is pushed.

A stable release tag has not yet been created, and the release workflow has not yet published a stable GitHub Release.

Therefore, release automation is configured but its complete end-to-end stable release process remains to be exercised.

## 12. Engineering Considerations

The following practices are important:

- Maintain consistency between Maven versions and Git tags.
- Use semantic versioning consistently.
- Avoid publishing snapshot versions as stable releases.
- Validate release versions before packaging.
- Build and test the application before publication.
- Use Git tags to identify release commits.
- Keep release workflow permissions limited.
- Verify published JAR files and their checksums.
- Maintain release notes describing changes.
- Protect release branches and tags through repository governance.

## 13. Future Enhancements

Potential improvements include:

- Prerelease support for alpha, beta, and release-candidate versions.
- Automated changelog generation.
- Release approval and governance.
- Signed release artifacts.
- Software Bill of Materials generation.
- Vulnerability scanning and dependency review.
- Automated rollback and release recovery procedures.

These enhancements are not part of the current Day 12 implementation.

## 14. Conclusion

Semantic Versioning and release management provide a structured approach to identifying and distributing application versions.

The project now has a configured release workflow that validates Git tags against Maven versions, builds the executable JAR, and prepares a GitHub Release.

This establishes the foundation for controlled, repeatable application releases.