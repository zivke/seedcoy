<!-- SPDX-License-Identifier: GPL-3.0-or-later -->
<!-- Copyright (C) 2026 zivke -->

# Releasing Seedcoy

Every step from the version bump to the published Android APK, taken over from SeedTag. Why each step is there and
what the scripts check is in the README: [Signing a release](README.md#signing-a-release) and
[Build integrity](README.md#build-integrity). Releases are made only by the maintainer; nothing here runs
automatically. iOS isn't released yet: an App Store or TestFlight build needs Apple's signing on a Mac, and isn't
part of this flow.

| Where | What happens there |
|---|---|
| Dev container | Changelog, version, release commit, `make build`, test builds for the phone. Push `main` with VS Code. **No tags, no signing keys.** |
| GitHub Actions | Builds the unsigned APK of `main` (by hand) and of every pushed `v*` tag, twice on two runner images, fails unless both are identical, and shows the APK's SHA-256 (`build.yml`). Runs the tests when started by hand, and weekly on `main` (`test.yml`, Android's debug build; `ios.yml`, the iOS simulator tests and build). |
| Release clone on the host (`~/seedcoy-release`) | Review, signed tag, push of the tag, signing the CI-built APK, publishing. Cloned once; after that, never `git pull` there: `release-tag.sh` fetches `main` itself and shows you the changes before anything is checked out. Never opened in a container. |
| Your phone | Release-candidate test, then the signed APK over the previous release. |

## Once: set up the host

**Tools on the host:**
- git 2.34 or later;
- OpenSSH's `ssh-keygen`;
- `unzip`, `iconv`, `awk`, `tr`, `sed` and a POSIX `sh` (all standard on Linux and macOS);
- `sha256sum`, or `shasum` on macOS;
- the Android SDK build-tools, for `apksigner` and `aapt2`, through `ANDROID_HOME` or on `PATH`, plus the JDK that
  `apksigner` needs;
- `adb`, to install on the phone;
- optionally `gh`, the GitHub CLI, to publish from the terminal.

**The Android release keystore:** the `.jks` file that signs every Seedcoy APK. The keystore stays on the host and
never enters the container. To make the keystore, once (`keytool` asks for a password; 30 years, since an expired
certificate can't sign updates):

```sh
keytool -genkeypair -keystore ~/.keys/seedcoy-release.jks -alias seedcoy \
    -keyalg RSA -keysize 4096 -validity 10950 -dname "CN=Seedcoy"
```

Keep a backup of the keystore somewhere else: without the keystore, no update can ever be installed over the app. Try
the backup before the first release: `keytool -list -v -keystore <the backup>` must ask for the password and show the
same SHA-256.

**Before the first release, pin the keystore's certificate.** Nothing is pinned yet, and until the certificate is
pinned, `release-tag.sh` refuses to tag and `sign-release.sh` to sign. On the host:

```sh
keytool -list -v -keystore /path/to/release-key.jks | grep 'SHA256:'   # or, from any APK signed with it:
apksigner verify --print-certs some-signed.apk | grep 'SHA-256'
```

Write that digest, in lower case without colons, to `tools/release-cert.sha256` (one line), and the same into
`RELEASE_CERT_SHA256` in `tools/seedcoy.py` (for `apk-cert`; `make test` checks that the two agree). Commit both in
the dev container before the release commit, and publish the digest in the README, *Signing a release*. Once
published, the digest never changes: Android installs an update only if the update's certificate is the same.

**The tag-signing key, its allowed-signers file and the release clone:**

```sh
# a signing key for releases only, with a passphrase; outside ~/.ssh (see below), never ssh-add it
mkdir -p ~/.keys && chmod 700 ~/.keys
ssh-keygen -t ed25519 -C "release signing" -f ~/.keys/seedcoy-signing
# an allowed-signers file with only that key (git verify-tag accepts every key in it)
printf '%s namespaces="git" %s\n' "<your git email>" "$(cut -d' ' -f1,2 ~/.keys/seedcoy-signing.pub)" \
    > ~/.ssh/release_allowed_signers

git clone https://github.com/zivke/seedcoy.git ~/seedcoy-release && cd ~/seedcoy-release
git config gpg.format ssh
git config user.signingkey "$HOME/.keys/seedcoy-signing.pub"
git config gpg.ssh.allowedSignersFile "$HOME/.ssh/release_allowed_signers"
git config tag.gpgSign true
```

Notes on this setup:
- **Local settings only:** all of these are set in the release clone, not with `--global`.
- **Keep the key out of every agent:** VS Code forwards the SSH agent into the container, so a key in the agent could
  sign a tag "as you" from the container. Git reads the key file and asks for the key's passphrase instead. Make sure
  nothing loads the key for you: `AddKeysToAgent` in `~/.ssh/config`, or a desktop keyring. GNOME's SSH agent
  (`SSH_AUTH_SOCK` under `/run/user/<uid>/gcr/` or `/keyring/`) offers every key in `~/.ssh` that has a `.pub` next to
  it and refuses `ssh-add -d`; for that reason the key lives outside `~/.ssh`. Check with
  `ssh-add -L | grep -cF "$(cut -d' ' -f2 ~/.keys/seedcoy-signing.pub)"`: the command must print 0. `release-tag.sh`
  checks the agent too. A hardware key (`-t ed25519-sk`, a touch per signature) works too.
- **SeedTag's key:** if SeedTag's release clone is already set up, its tag-signing key and allowed-signers file can
  serve Seedcoy too (both are released the same way, never from a container or CI). Point the Seedcoy clone's
  `user.signingkey` and `gpg.ssh.allowedSignersFile` at SeedTag's key and file.
- **On GitHub (Settings › SSH and GPG keys):** add the `.pub` file as a **Signing Key**, so the tags show as verified.
  A Signing Key grants no access.
- **Pushing from the host:** the release clone needs its own way to push the tag, HTTPS with your credential
  manager or an SSH login key.
- **Immutable releases:** turn on the repository's Settings › General › Releases › *Enable release immutability*. A
  published release's assets and tag can't be changed after publication, not even with your GitHub credentials (which
  the container has): a `seedcoy.py` downloaded years later from a release is the file published with that release.
- **Publish the tag key's fingerprint:** `ssh-keygen -lf ~/.keys/seedcoy-signing.pub` goes in README's *Signing a
  release* (with the certificate, at the first release) and in every release's notes, so the tags can be checked
  against something outside GitHub's account page.
- **Runners:** once, look at the repository's Settings › Actions › Runners. There should be no self-hosted runner;
  the workflows are meant to run on GitHub's own machines.

**After any fresh clone** of the release clone (a new machine, a deleted folder), the clone is on `main`, which the
container can write. Before running anything in `tools/`, check out the last release:

```sh
git verify-tag vX.Y.Z && git checkout vX.Y.Z
```

The first release is the exception (see below).

## 1. Prepare the release (dev container)

1. **Pick the version.** Read `## [Unreleased]` in `changelog.md`:
   - any new feature is a MINOR release;
   - only fixes and changes are a PATCH;
   - a change of the format is a new format version (v3 next, CLAUDE.md), and a MAJOR release (MINOR while 0.x).
2. **Test a release candidate on the phone.** `make build-test` builds the release build (R8 on), signed with the
   debug key, as `seedcoy-release-test.apk`; install it with `adb install -r seedcoy-release-test.apk`. A phone with
   the release-signed app needs `adb uninstall rs.zivke.seedcoy` first: the signatures differ. Seedcoy stores
   nothing, so nothing is lost. The full list is [MANUAL-TESTS.md](MANUAL-TESTS.md). At least:
   - mask a known phrase from `vectors/seedcoy-v2-vectors.tsv` with its password, and get the vector's masked words
     and check code (one in another list too);
   - unmask the masked words back with the check code, and try **Check what I wrote** with the masked words;
   - the guards: airplane mode off, USB debugging on, an accessibility app on (each shows its banner); *Still there?*
     after 3 idle minutes; the screen hidden in Recents; ✕ closes the app;
   - whatever changed since the last release.
3. **The release commit.** Ask Claude for it, or do it yourself:
   - rename `[Unreleased]` to `[X.Y.Z] - YYYY-MM-DD`;
   - in `androidApp/build.gradle.kts`, add 1 to `versionCode` and set `versionName` to `X.Y.Z` (the first release
     keeps `versionCode = 1`);
   - commit as "Release X.Y.Z";
   - `make build`, and note the SHA-256 printed for `seedcoy-unsigned.apk` and the commit the APK was built from (the
     release commit's full SHA).
4. **Push `main`** with VS Code's Source Control. Don't create or push any tag from the container. Push nothing after
   the release commit until the release's tag is pushed (step 3): step 2 builds the tip of `main`, and a later commit
   still has the same version and changelog.

## 2. Check CI before tagging

In the GitHub repository: Actions › build › **Run workflow** on `main`. Wait for **all three jobs** (build, rebuild,
reproducible) to be green, and the summary to say *Reproducible*; a red run whose build job is green still shows a
hash and an artifact, so don't go by the hash and the artifact alone. The summary shows the SHA-256 of
`seedcoy-unsigned.apk` for the release commit. Run Actions › test on `main` too: `build.yml` runs `make test`, but not
the rest of `make check`, the debug build or the other Pythons. And look that the three workflows' schedules are still
on: GitHub turns schedules off in a public repository after about 60 days without activity.
- **Same as the container's `make build`:** the build is reproducible, so the tag's run will give the same hash.
- **Different:** stop and don't tag. Download the run's artifact, unzip both APKs and compare the folders with
  `diff -r` (or use diffoscope), fix the cause, and make a new release commit.

## 3. Create and push the signed tag (release clone, host)

```sh
cd ~/seedcoy-release
git describe --exact-match HEAD          # should name the last release tag
tools/release-tag.sh --dry-run --commit <release commit>   # every check and the review, no tag
tools/release-tag.sh --commit <release commit>             # the same, then: type the tag name, passphrase, push
```

`<release commit>` is the full SHA of the "Release X.Y.Z" commit from step 1. Without `--commit` the script tags the
tip of `main`; the script refuses a commit whose parent already has the version, but name the commit anyway. Add
`--remote <name>` if the GitHub remote isn't `origin`. The script asks before every step. Read the review: the review
shows everything since the last signed release. If the Gradle wrapper jar or `gradle-wrapper.properties` changed, the
script asks you to paste a checksum from [gradle.org/release-checksums](https://gradle.org/release-checksums/): look
the checksum up in your browser. At the end the script offers to check out the new tag (say yes) and prints the commit
to compare in the next step. If the script stops, the message says why and what to do.

**A changed `release-tag.sh` runs one release late.** The clone runs the copy from the last release tag, so changes to
the script are reviewed in the next release and first run in the release after. Until then, check by hand what the new
checks would have.

**What no copy of the script stops at**, in every release. The review's diff shows both files below, but nothing asks
about either, so check both yourself:
- **`gradle/verification-metadata.xml`, its `<configuration>` block** (the first dozen lines). A line there can turn
  checking off for whole groups of dependencies, and is easy to miss among thousands of changed checksum lines.
  Compare the block on its own:
  `git show <rev>:gradle/verification-metadata.xml | sed -n '/<configuration>/,/<\/configuration>/p'` for the last
  release tag and for the release commit. Today the block holds `verify-metadata` true, `verify-signatures` false, and
  trusts only `-javadoc` and `-sources` jars, which are never built into the APK.
- **`.devcontainer/Dockerfile`**: a changed base image digest (`FROM …@sha256:`) or a changed tools checksum. The
  commit that changed a digest or checksum should say where the new value came from; check that the commit does. A new
  tools checksum should come with a new tools version: a checksum that changed on its own is a red flag.

## 4. The tag's CI run

The pushed tag starts the workflow. On GitHub's run page for the tag:
- **Event:** the header says a push of `vX.Y.Z`.
- **Commit:** the header shows the commit `release-tag.sh` printed. Use the header, not the summary text, which the
  build itself writes.
- **One run:** there is exactly one run for the tag. Several runs, or none, means stop: something re-ran the workflow,
  or moved or deleted the tag.

- **All three jobs green:** build, rebuild and reproducible, and the summary says *Reproducible*. A red
  reproducible job means don't sign, even though the build job's hash and artifact are there.

Checking the run page is the only link between your tag and the APK; no script can do the check for you. Then:
- **Hash:** copy the SHA-256 from the summary. The SHA-256 should also equal the container's from step 1.
- **APK:** download the artifact (`seedcoy-unsigned-<commit>.zip`) into the release clone and unzip the artifact
  there: `seedcoy-unsigned.apk` and `seedcoy-unsigned.apk.sha256`.

## 5. Sign (release clone, host)

```sh
git describe --exact-match HEAD          # vX.Y.Z: the new tag
tools/sign-release.sh --expect <SHA-256 from the run> /path/to/release-key.jks [key alias]
```

`sign-release.sh` checks that a release certificate is pinned, then the APK's SHA-256, the clone, the tag (signed with
your key, unchanged on GitHub), the commit the APK was built from and the APK's permissions, all before `apksigner`
asks for the keystore password. Then `sign-release.sh` signs with the signature schemes named explicitly (v2 and v3;
no v1, no v4 file), checks with `apksigner verify --min-sdk-version 26` that the result has exactly those schemes and
one signer, refuses any certificate but the pinned one, and writes `seedcoy.apk` and `seedcoy.apk.sha256`.

## 6. Test the signed APK

Install the signed APK over the previous release on your phone, for example `adb install -r seedcoy.apk` from the
release clone. The APK must install as an update: the same certificate as before. Mask and unmask a vector again, with
the signed APK.

## 7. Publish

For now, releases are published only as a **GitHub Release**. Publish from the release clone on the host, never
from the container: the files come from `sign-release.sh` there.

**First, that releases are immutable:** Settings › General › Releases › *Enable release immutability* is on. Turn
release immutability on before the first release: heirs' sheets may name the first release for years.

**With `gh`:**

```sh
gh release create vX.Y.Z seedcoy.apk seedcoy.apk.sha256 tools/seedcoy.py --verify-tag \
    --title "Seedcoy X.Y.Z" --notes-file notes.md
```

`--verify-tag` refuses if the tag isn't on GitHub, so GitHub never creates a tag of its own. `seedcoy.py` goes with
every release: `seedcoy.py` unmasks a phrase without the app, and the copy at the tag is the reviewed copy.

**Or on the web:** Releases › Draft a new release:
1. Choose the existing tag `vX.Y.Z`. Never "create new tag".
2. Title: `Seedcoy X.Y.Z`.
3. Notes: as below.
4. Attach `seedcoy.apk`, `seedcoy.apk.sha256` and `tools/seedcoy.py`, then publish.

**The notes:**
- the changelog section, plus the sections of any versions that were never published;
- the SHA-256 of `seedcoy.apk`, from `seedcoy.apk.sha256`, and of `seedcoy.py`;
- the tag-signing key's fingerprint (`ssh-keygen -lf ~/.keys/seedcoy-signing.pub`), as in README;
- the release certificate digest, with "check it with `python3 -I -S seedcoy.py apk-cert seedcoy.apk` (or
  `apksigner verify --print-certs seedcoy.apk`)" and "Seedcoy isn't in any app store";
- a pointer to [SAFETY-LEVELS.md](SAFETY-LEVELS.md).

**Then check what GitHub serves.** The release page says *Immutable*. Download `seedcoy.apk` from the release page and
compare the download's SHA-256 with your `seedcoy.apk.sha256`. The container has your GitHub credentials, so the
container could replace a release asset later. The published hash and certificate digest let anyone, you included,
notice a replaced asset. Keep your copies of `seedcoy.apk` and `seedcoy.apk.sha256`.

## 8. After the release

- **Stay at the new tag:** leave the release clone checked out at the new tag. The next review starts at the new tag,
  and the next release runs that tag's copy of `release-tag.sh`.
- **Changelog:** new changes go under a fresh `## [Unreleased]` at the top of `changelog.md`.

## The first release

There is no earlier release, signed or not, so there is nothing to review against and no reviewed copy of the script:

1. **Set up the host** as above, the release certificate pinned and committed. The fresh release clone is on `main`,
   which is correct for the first release only. Read `tools/release-tag.sh` there before running the script: that copy
   will run next to your signing key.
2. **Run with `--first`:**

   ```sh
   tools/release-tag.sh --first --dry-run --commit <release commit>
   tools/release-tag.sh --first --commit <release commit>
   ```

   The review covers the whole history (everything is new), with no version or versionCode to compare against. The
   script asks for the Gradle wrapper jar's and the distribution's checksums from gradle.org, as for any release that
   changes either. `--first` is refused once any signed release exists, and while any `vX.Y.Z` tag is in the history.
3. **Steps 4–8 as usual.**
4. **From now on,** the clone sits at the first tag, signed with your key, and later releases need no `--first`.

## If something goes wrong

- **CI's hash differs from the container's:** don't sign. Compare the two APKs and find out why first.
- **A wrong commit was tagged and pushed, or a release was published with a problem:** don't move, delete or reuse a
  tag that was pushed. Fix the problem on `main` and release the next PATCH version.
- **A script stops or is interrupted:** the message says what exists at that point (for example a local tag that
  wasn't pushed) and what to do.
- **`sign-release.sh` deleted its output:** the APK was signed with another certificate (check which keystore and
  alias you gave), or not with exactly the schemes above and one signer (the message names what's missing: an old
  build-tools `apksigner` may not know v3).

## Other channels (not set up)

- **Google Play:** Play expects an Android App Bundle, and with Play App Signing Google signs what users install, so
  the certificate differs from the pinned one. A Play install and a GitHub APK can then never update each other.
- **F-Droid:** F-Droid builds from source and normally signs with F-Droid's own key: the same split. Because the
  release build is reproducible, F-Droid can instead check its build against the APK signed here and ship the APK
  signed here, which also makes F-Droid a second builder that has nothing to do with GitHub. What F-Droid reads is
  ready: `fastlane/metadata/android/en-US/` (title, descriptions, icon, a changelog per `versionCode` and phone
  screenshots from `make screenshots`). To submit, after the first signed release (the maintainer, not from the
  container): a merge request to `fdroiddata` with `metadata/rs.zivke.seedcoy.yml` building the tag's `androidApp`
  with `make build`, `Binaries:` pointing at the GitHub release's `seedcoy.apk`
  (`https://github.com/zivke/seedcoy/releases/download/v%v/seedcoy.apk`), and `AllowedAPKSigningKeys:` set to
  `tools/release-cert.sha256`. F-Droid then publishes only if its own build matches the signed APK byte for byte. Add
  `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (500 characters at most) with each release.

Whatever the channel, the APK must come out of this flow (tag, CI, `sign-release.sh`) or an independent build of the
same tag, never out of the dev container.
