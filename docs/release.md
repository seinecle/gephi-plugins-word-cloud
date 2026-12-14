# Declaring a major assistant release

A **major release** is a deliberate editorial choice. Any new three-part version can qualify, including 0.2.1. A merge, a normal tag or a change to the first number alone never publishes an assistant.

## Before the tag

1. Work on `feature/first-steps` in [the public repository](https://github.com/seinecle/gephi-plugins-word-cloud/tree/feature/first-steps). The default branch has a separate history. Keep the module identity and increment the module version in `modules/Text2Gephi/pom.xml`. Keep local QA filenames aligned with the corresponding artifacts.
2. Write `releases/X.Y.Z.json` using [0.2.1](../releases/0.2.1.json) as an example. Describe one task the reader can try and what changed. Use one plain paragraph per language, 1–480 characters. English and French are required. The site also supports de, it, es, zh and ar and uses English when a translation is missing.
3. Run the [build checks](../README.md#build-and-contribute) and [desktop checks](review.md). Preview the release in `target/assistant-release/`. This folder is local and is excluded from Git.
4. Push the reviewed commit to the assistant branch. Wait for the ordinary **build** workflow to pass. Confirm the public router remains compatible if the workflow protocol changed.

```sh
version=0.2.1  # use the next unused version for the next release
python3 scripts/release/prepare.py "assistant-major-v$version"
git push origin feature/first-steps
```

## Publish once

From the exact tested commit, after declaring it major, run these two commands. Never move an existing release tag.

```sh
git tag -a "assistant-major-v$version" -m "Gephi assistant $version"
git push origin "refs/tags/assistant-major-v$version"
```

[The release workflow](../.github/workflows/assistant-major.yml) checks the tag’s commit belongs to the assistant branch, runs Gephi validation and tests, then checks the tag, POM, NBM, embedded module, panel and notes. Only a separate job with release permission publishes the NBM, `SHA256SUMS` and `assistant.json` to [GitHub Releases](https://github.com/seinecle/gephi-plugins-word-cloud/releases). It leaves the repository-wide Latest selection alone. No deployment key, service configuration, server archive or QA profile is required.

The [Nocode Functions page](https://nocodefunctions.com/gephi-plugins/) checks public releases through a server-side timer every 15 minutes. It uses the highest valid non-draft, non-prerelease assistant version. Verify the page in French and English and download from its button. The public page remains marked experimental until the plugin is listed by Gephi. A release here does not submit to the Gephi store or deploy the optional routing server.

## Check a download

Download `SHA256SUMS` from the same GitHub release. Compare the digest with the downloaded file. The checksum detects corruption. It relies on the same publisher as the download.

```sh
sha256sum --check SHA256SUMS
# macOS
shasum -a 256 -c SHA256SUMS
# Windows PowerShell
Get-FileHash .\text2gephi-0.2.1.nbm -Algorithm SHA256
```

## Recovery and trust

- A failed build never enters the write job. Check GitHub Actions for the failed step. Retry a transient failure on the same commit only after checking whether a release or draft already exists. Fix source errors under a fresh version.
- To withdraw a broken release, take it out of the public releases list. Confirm the page returns to the preceding version after synchronization. If no qualifying release remains, the page links to the original 0.2.0 download. For an API outage the last verified record stays in place. The Nocode Functions operator guide is in `scripts/gephi-plugins/README.md` in that project.
- Treat permission to push assistant tags as publication access. Restrict creation, modification and deletion of `assistant-major-v*` through a repository tag ruleset. A branch ancestry check inside a tagged workflow alone cannot protect the workflow from a writer who can replace it.
