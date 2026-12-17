# Publishing Guide (Modrinth & CurseForge)

VoodooCraft includes a zero-dependency Python 3 uploader (`tools/publish_platforms.py`) wired into GitHub Actions so all **12 verified Fabric & NeoForge JARs** (`1.21.1` through `26.4`) can be published automatically to **Modrinth** and **CurseForge**.

---

## Step 1: Create Your Modrinth & CurseForge Projects

Before configuring CI secrets, create the empty project listings once on each platform using the copy in [`docs/STORE_DESCRIPTION.md`](STORE_DESCRIPTION.md) and the branding art in `store/icon_512.png` and `store/banner_1280x640.png`:

1. **Modrinth**:
   - Create a new Mod project at `https://modrinth.com/dashboard/projects`.
   - Copy the **Project ID** (8-character ID shown under *Settings -> General* or in the API URL, e.g. `AbCd1234`).
   - Generate a Personal Access Token at `https://modrinth.com/settings/pats` with **Create versions** (and **Read versions**) scope.
2. **CurseForge**:
   - Create a new Minecraft Mod project at `https://authors.curseforge.com/`.
   - Copy the numeric **Project ID** shown on the right sidebar of the project overview page (e.g. `1234567`).
   - Generate an Upload API Token at `https://authors-old.curseforge.com/account/api-tokens` (or the API Tokens section in the CurseForge Authors Console).

---

## Step 2: Add the 4 GitHub Repository Secrets

In your GitHub repository, open **Settings -> Secrets and variables -> Actions -> New repository secret** (`https://github.com/Textic/VoodooCraft/settings/secrets/actions`) and add:

| Secret Name | Platform | Value |
| --- | --- | --- |
| `MODRINTH_TOKEN` | Modrinth | Personal Access Token with version creation permissions |
| `MODRINTH_PROJECT_ID` | Modrinth | 8-character Modrinth project ID |
| `CURSEFORGE_TOKEN` | CurseForge | CurseForge Authors Upload API Token (`X-Api-Token`) |
| `CURSEFORGE_PROJECT_ID` | CurseForge | Numeric CurseForge project ID |

> **Partial Setup Supported**: You can configure **only Modrinth**, **only CurseForge**, or **both**. If a platform's pair of secrets is missing or empty, `tools/publish_platforms.py` logs a clear notice and skips that platform without failing the workflow.

---

## Step 3: Publish an Existing GitHub Release (15-Second Manual Trigger)

After adding your secrets, you can immediately upload an already-built GitHub Release (such as `v1.2.2` or `latest`) **without rebuilding all 12 JARs**:

1. Open the **Actions** tab on GitHub -> select **Publish to Modrinth & CurseForge** (`.github/workflows/publish-platforms.yml`).
2. Click **Run workflow**.
3. Leave `release_tag` as `latest` (or enter a specific tag like `v1.2.2`) and click **Run workflow**.

Or trigger it from the command line with GitHub CLI:

```bash
gh workflow run publish-platforms.yml --repo Textic/VoodooCraft -f release_tag=latest
```

The workflow downloads all 12 `*.jar` files and the Markdown release notes directly from the GitHub Release and uploads them via `tools/publish_platforms.py`.

---

## Step 4: Automatic Publishing on Every Future Merge to `main`

Once your secrets are configured, every future release is **100% automated**:

1. Work on `dev`, bump `mod.version` in `gradle.properties`, and open a Pull Request (`dev` -> `main`).
2. `ci.yml` builds, tests (`72` JUnit tests), and audits all 12 JARs on `ubuntu-latest`.
3. Merging the PR into `main` triggers **Release -- Auto-Build & Publish on Merge to main** (`.github/workflows/release.yml`), which:
   - Builds and verifies all 12 JARs + `SHA256SUMS.txt`.
   - Creates the tagged **GitHub Release**.
   - Automatically invokes `python3 tools/publish_platforms.py` to publish all 12 JARs to Modrinth and/or CurseForge whenever their secrets are configured.

---

## How `tools/publish_platforms.py` Maps All 12 JARs

Every JAR matching `voodoocraft-<version>+<mc>-<loader>.jar` is uploaded with exact version, Java, loader, and dependency metadata:

| JAR Suffix | Minecraft Tags | Java Tag | Fabric Dependency | NeoForge Dependency |
| --- | --- | --- | --- | --- |
| `+1.21.1-fabric` / `-neoforge` | `1.21.1` | `Java 21` | `fabric-api` (`P7dR8mSH`) Required | None |
| `+1.21.11-fabric` / `-neoforge` | `1.21.11` | `Java 21` | `fabric-api` (`P7dR8mSH`) Required | None |
| `+26.1.2-fabric` / `-neoforge` | `26.1`, `26.1.1`, `26.1.2` | `Java 25` | `fabric-api` (`P7dR8mSH`) Required | None |
| `+26.2-fabric` / `-neoforge` | `26.2` | `Java 25` | `fabric-api` (`P7dR8mSH`) Required | None |
| `+26.3-fabric` / `-neoforge` | `26.3` | `Java 25` | `fabric-api` (`P7dR8mSH`) Required | None |
| `+26.4-fabric` / `-neoforge` | `26.4` | `Java 25` | `fabric-api` (`P7dR8mSH`) Required | None |

### Safety & Local Dry-Run Testing

- **Modrinth API v3 Environment Auto-Patch**: After each Modrinth v2 version upload (`POST /v2/version`), automatically sends `PATCH https://api.modrinth.com/v3/version/{ver_id}` with `{"environment": "client_and_server"}` so every uploaded JAR is marked as **Client and server (Required on both)**.
- **Dynamic Tag Intersection**: Queries Modrinth's `/v2/tag/game_version` and CurseForge's `/api/game/versions` live so unsupported or not-yet-listed minor patch tags are intersected safely.
- **Idempotent Modrinth Retries**: Checks existing Modrinth versions first and skips any `version_number` (`<ver>+<mc>-<loader>`) already uploaded, so re-running a partially completed upload is completely safe.
- **Local Dry Run**: Preview all 12 upload plans locally without sending any network POST requests:
  ```bash
  python3 tools/publish_platforms.py --jars-dir build/libs/all --version 1.3.0 --dry-run
  ```
