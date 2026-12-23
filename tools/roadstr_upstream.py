#!/usr/bin/env python3
"""Track, verify, and rebase Voyager's pinned Roadstr upstream mirror.

Commands:
  verify   Verify patches/roadstr-native/*.patch and native asset SHA-256s against the pinned revision.
  status   Compare roadstr-integration/upstream.properties against the latest upstream semver tag.
  check    Dry-run patches (direct + 3-way rebase) and native asset checksums against a target tag/SHA.
  rebase   Build a commit-per-patch branch on the pinned base and rebase it onto a target tag/SHA.
  export   Export a completed rebase workdir back to patches/roadstr-native/ and upstream.properties.
"""

from __future__ import annotations

import argparse
import filecmp
import hashlib
import os
import pathlib
import re
import shutil
import subprocess
import sys
import tempfile

ROOT = pathlib.Path(__file__).resolve().parent.parent
PIN_FILE = ROOT / "roadstr-integration" / "upstream.properties"
PATCHES_DIR = ROOT / "patches" / "roadstr-native"
GRADLE_FILE = ROOT / "roadstr-integration" / "build.gradle.kts"
DEFAULT_MIRROR = ROOT / ".roadstr-native"

SEMVER_TAG_RE = re.compile(r"^v?(\d+)\.(\d+)\.(\d+)$")
SHA40_RE = re.compile(r"^[0-9a-f]{40}$")
CHECKSUM_RE = re.compile(r'"([^"]+)"\s+to\s+"([0-9a-f]{64})"')
KOTLIN_DIR_RE = re.compile(r"android/app/src/main/kotlin/app/roadstr/[a-zA-Z0-9_/]+")


def run(
    cmd: list[str],
    *,
    cwd: pathlib.Path | None = None,
    check: bool = True,
    input_bytes: bytes | None = None,
) -> subprocess.CompletedProcess:
    return subprocess.run(
        cmd,
        cwd=str(cwd) if cwd else None,
        input=input_bytes,
        capture_output=True,
        check=check,
    )


def run_text(
    cmd: list[str],
    *,
    cwd: pathlib.Path | None = None,
    check: bool = True,
) -> subprocess.CompletedProcess[str]:
    env = dict(os.environ, LC_ALL="C")
    return subprocess.run(
        cmd,
        cwd=str(cwd) if cwd else None,
        env=env,
        capture_output=True,
        text=True,
        check=check,
    )


def read_pin() -> dict[str, str]:
    props: dict[str, str] = {}
    for raw in PIN_FILE.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        k, v = line.split("=", 1)
        props[k.strip()] = v.strip()
    for required in ("repository", "version", "revision"):
        if not props.get(required):
            raise SystemExit(f"Missing '{required}' in {PIN_FILE}")
    if not SHA40_RE.match(props["revision"]):
        raise SystemExit(f"Pin revision must be a 40-char SHA: {props['revision']}")
    return props


def write_pin(repository: str, version: str, revision: str) -> None:
    PIN_FILE.write_text(
        f"repository={repository}\nversion={version}\nrevision={revision}\n",
        encoding="utf-8",
    )


def list_patches() -> list[pathlib.Path]:
    return sorted(PATCHES_DIR.glob("*.patch"))


def parse_bundled_checksums() -> dict[str, str]:
    text = GRADLE_FILE.read_text(encoding="utf-8")
    marker = "val bundledNativeChecksums = mapOf("
    start = text.find(marker)
    if start < 0:
        return {}
    end = text.find(")", start)
    block = text[start:end]
    return dict(CHECKSUM_RE.findall(block))


def sha256_file(path: pathlib.Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 16), b""):
            h.update(chunk)
    return h.hexdigest()


def verify_source_dirs(tree: pathlib.Path) -> tuple[list[str], list[str]]:
    """Compare upstream native-android Kotlin source dirs against roadstr-integration/build.gradle.kts."""
    upstream_gradle = tree / "native-android" / "app" / "build.gradle.kts"
    if not upstream_gradle.is_file():
        return [], []
    upstream_dirs = set(KOTLIN_DIR_RE.findall(upstream_gradle.read_text(encoding="utf-8")))
    local_dirs = set(KOTLIN_DIR_RE.findall(GRADLE_FILE.read_text(encoding="utf-8")))
    added = sorted(upstream_dirs - local_dirs)
    removed = sorted(d for d in (local_dirs - upstream_dirs) if not (tree / d).is_dir())
    return added, removed


def verify_checksums(tree: pathlib.Path) -> tuple[list[str], list[tuple[str, str, str]]]:
    expected = parse_bundled_checksums()
    missing: list[str] = []
    changed: list[tuple[str, str, str]] = []
    for rel, want in expected.items():
        p = tree / rel
        if not p.is_file():
            missing.append(rel)
            continue
        got = sha256_file(p)
        if got != want:
            changed.append((rel, want, got))
    return missing, changed


def parse_semver(tag: str) -> tuple[int, int, int] | None:
    m = SEMVER_TAG_RE.match(tag)
    if not m:
        return None
    return (int(m.group(1)), int(m.group(2)), int(m.group(3)))


def fetch_latest_tag(repository: str) -> tuple[str, str]:
    res = run_text(["git", "ls-remote", "--tags", repository])
    tags: dict[str, str] = {}
    peeled: dict[str, str] = {}
    for line in res.stdout.splitlines():
        if "\t" not in line:
            continue
        sha, ref = line.split("\t", 1)
        if not ref.startswith("refs/tags/"):
            continue
        name = ref[len("refs/tags/") :]
        if name.endswith("^{}"):
            peeled[name[:-3]] = sha
        else:
            tags[name] = sha
    candidates: list[tuple[tuple[int, int, int], str, str]] = []
    for name, sha in tags.items():
        ver = parse_semver(name)
        if ver is not None:
            candidates.append((ver, name, peeled.get(name, sha)))
    if not candidates:
        raise SystemExit(f"No semantic version tags found on {repository}")
    candidates.sort(key=lambda item: item[0])
    _, tag, sha = candidates[-1]
    return tag, sha


def resolve_target(repository: str, target: str | None) -> tuple[str, str]:
    if not target:
        return fetch_latest_tag(repository)
    if SHA40_RE.match(target):
        return target[:12], target
    res = run_text(["git", "ls-remote", repository, f"refs/tags/{target}", f"refs/tags/{target}^{{}}", f"refs/heads/{target}"])
    found: dict[str, str] = {}
    for line in res.stdout.splitlines():
        if "\t" in line:
            sha, ref = line.split("\t", 1)
            found[ref] = sha
    for key in (f"refs/tags/{target}^{{}}", f"refs/tags/{target}", f"refs/heads/{target}"):
        if key in found:
            return target, found[key]
    raise SystemExit(f"Could not resolve target '{target}' on {repository}")


def init_git_repo(repo: pathlib.Path) -> None:
    run_text(["git", "init", "-q"], cwd=repo)
    run_text(["git", "config", "user.name", "Voyager Patch Tool"], cwd=repo)
    run_text(["git", "config", "user.email", "voyager-tools@localhost"], cwd=repo)


def checkout_revision_into(repo: pathlib.Path, repository: str, revision: str, mirror: pathlib.Path | None) -> None:
    repo.mkdir(parents=True, exist_ok=True)
    if mirror and (mirror / ".git").exists():
        has_rev = run_text(["git", "-C", str(mirror), "cat-file", "-e", f"{revision}^{{commit}}"], check=False)
        if has_rev.returncode == 0:
            arch = run(["git", "-C", str(mirror), "archive", revision])
            run(["tar", "-x", "-C", str(repo)], input_bytes=arch.stdout)
            init_git_repo(repo)
            run_text(["git", "add", "-A"], cwd=repo)
            run_text(["git", "commit", "-q", "-m", f"upstream base {revision}"], cwd=repo)
            return
    init_git_repo(repo)
    run_text(["git", "remote", "add", "origin", repository], cwd=repo)
    run_text(["git", "fetch", "--depth", "1", "origin", revision], cwd=repo)
    run_text(["git", "checkout", "-q", "--detach", revision], cwd=repo)


def apply_patches_direct(repo: pathlib.Path, patches: list[pathlib.Path]) -> tuple[bool, list[str]]:
    failed: list[str] = []
    for pf in patches:
        chk = run_text(["git", "apply", "--check", str(pf)], cwd=repo, check=False)
        if chk.returncode != 0:
            failed.append(f"{pf.name}: {chk.stderr.strip().splitlines()[0] if chk.stderr.strip() else 'apply failed'}")
            continue
        run_text(["git", "apply", str(pf)], cwd=repo)
    return (len(failed) == 0, failed)


def build_patch_branch_and_rebase(
    workdir: pathlib.Path,
    repository: str,
    base_rev: str,
    target_rev: str,
    patches: list[pathlib.Path],
    mirror: pathlib.Path | None,
) -> tuple[bool, str]:
    """Create a commit-per-patch branch on base_rev and rebase onto target_rev."""
    workdir.mkdir(parents=True, exist_ok=True)
    init_git_repo(workdir)
    run_text(["git", "remote", "add", "origin", repository], cwd=workdir)

    # Fetch base and target directly from upstream so 3-way rebase has real commit objects.
    run_text(["git", "fetch", "--depth", "1", "origin", base_rev], cwd=workdir)
    run_text(["git", "checkout", "-q", "-B", "voyager-patches", "FETCH_HEAD"], cwd=workdir)
    base_commit = run_text(["git", "rev-parse", "HEAD"], cwd=workdir).stdout.strip()

    for pf in patches:
        run_text(["git", "apply", str(pf)], cwd=workdir)
        run_text(["git", "add", "-A"], cwd=workdir)
        run_text(["git", "commit", "-q", "-m", pf.name], cwd=workdir)

    run_text(["git", "fetch", "--depth", "1", "origin", target_rev], cwd=workdir)
    run_text(["git", "branch", "-f", "upstream-target", "FETCH_HEAD"], cwd=workdir)

    res = run_text(["git", "rebase", "--onto", "upstream-target", base_commit, "voyager-patches"], cwd=workdir, check=False)
    if res.returncode == 0:
        return True, res.stdout + res.stderr
    return False, (res.stdout + "\n" + res.stderr).strip()


def export_rebased_patches(workdir: pathlib.Path, target_version: str | None) -> None:
    pin = read_pin()
    target_rev = run_text(["git", "rev-parse", "upstream-target"], cwd=workdir).stdout.strip()
    commits = run_text(
        ["git", "rev-list", "--reverse", "upstream-target..voyager-patches"],
        cwd=workdir,
    ).stdout.splitlines()
    if not commits:
        raise SystemExit("No rebased commits found between upstream-target and voyager-patches")

    exported: list[tuple[str, str]] = []
    for sha in commits:
        subject = run_text(["git", "show", "-s", "--format=%s", sha], cwd=workdir).stdout.strip()
        if not subject.endswith(".patch"):
            raise SystemExit(f"Unexpected commit subject (expected *.patch filename): {subject}")
        diff = run_text(
            ["git", "diff", "--binary", "--src-prefix=a/", "--dst-prefix=b/", f"{sha}^", sha],
            cwd=workdir,
        ).stdout
        exported.append((subject, diff))

    for old in list_patches():
        old.unlink()
    for filename, diff in exported:
        (PATCHES_DIR / filename).write_text(diff, encoding="utf-8")
        print(f"Exported {filename} ({len(diff.splitlines())} lines)")

    version = (target_version or target_rev[:12]).lstrip("v")
    write_pin(pin["repository"], version, target_rev)
    print(f"Updated {PIN_FILE} -> version={version}, revision={target_rev}")


def cmd_verify(args: argparse.Namespace) -> int:
    pin = read_pin()
    patches = list_patches()
    mirror = pathlib.Path(args.mirror).resolve() if args.mirror else DEFAULT_MIRROR
    print(f"Pinned Roadstr: v{pin['version']} ({pin['revision']})")
    print(f"Patch count: {len(patches)}")

    with tempfile.TemporaryDirectory(prefix="roadstr_verify_") as tmp:
        tree = pathlib.Path(tmp) / "tree"
        checkout_revision_into(tree, pin["repository"], pin["revision"], mirror)

        missing_cs, changed_cs = verify_checksums(tree)
        if missing_cs or changed_cs:
            print("Native asset checksum mismatch on pinned revision!")
            for m in missing_cs:
                print(f"  MISSING: {m}")
            for rel, want, got in changed_cs:
                print(f"  CHANGED: {rel}\n    expected={want}\n    actual  ={got}")
            return 1
        print("Bundled native asset SHA-256 checksums: OK")

        ok, failed = apply_patches_direct(tree, patches)
        if not ok:
            print("Patch apply FAILED:")
            for f in failed:
                print(f"  - {f}")
            return 1
        run_text(["git", "diff", "--check"], cwd=tree)
        print(f"All {len(patches)} patches applied cleanly with zero whitespace errors.")

        if mirror.exists() and (mirror / ".git").exists():
            st = run_text(["git", "-C", str(mirror), "status", "--porcelain"]).stdout
            matched = deleted = 0
            mismatches: list[str] = []
            for line in st.splitlines():
                rel = line[3:].strip()
                if not rel or rel == ".voyager-managed" or rel.startswith(("android/app/build/", "android/.gradle/")) or (mirror / rel).is_dir():
                    continue
                if not (mirror / rel).exists():
                    if (tree / rel).exists():
                        mismatches.append(f"expected deleted: {rel}")
                    else:
                        deleted += 1
                elif not (tree / rel).exists():
                    mismatches.append(f"missing after patches: {rel}")
                elif not filecmp.cmp(mirror / rel, tree / rel, shallow=False):
                    mismatches.append(f"content mismatch: {rel}")
                else:
                    matched += 1
            if mismatches:
                print("Mirror byte-for-byte mismatches:")
                for m in mismatches:
                    print(f"  - {m}")
                return 2
            print(f"Byte-for-byte mirror parity: {matched} modified files + {deleted} deleted files identical.")
    return 0


def cmd_status(_args: argparse.Namespace) -> int:
    pin = read_pin()
    latest_tag, latest_sha = fetch_latest_tag(pin["repository"])
    up_to_date = latest_sha == pin["revision"]
    print(f"Pinned : v{pin['version']} ({pin['revision']})")
    print(f"Latest : {latest_tag} ({latest_sha})")
    print(f"Status : {'up to date' if up_to_date else 'update available'}")
    return 0


def cmd_check(args: argparse.Namespace) -> int:
    pin = read_pin()
    patches = list_patches()
    target_label, target_sha = resolve_target(pin["repository"], args.target)
    target_version = target_label.lstrip("v")
    update_available = target_sha != pin["revision"]

    mirror = pathlib.Path(args.mirror).resolve() if args.mirror else DEFAULT_MIRROR
    report_lines = [
        f"## Roadstr Upstream Check (`{target_label}`)",
        "",
        f"- **Pinned**: `v{pin['version']}` (`{pin['revision']}`)",
        f"- **Target**: `{target_label}` (`{target_sha}`)",
        f"- **Update available**: `{'yes' if update_available else 'no'}`",
    ]

    patch_status = "unknown"
    checksum_status = "ok"
    can_build = False
    details: list[str] = []

    with tempfile.TemporaryDirectory(prefix="roadstr_check_") as tmp:
        tmp_path = pathlib.Path(tmp)
        direct_tree = tmp_path / "direct"
        checkout_revision_into(direct_tree, pin["repository"], target_sha, mirror if not update_available else None)

        missing_cs, changed_cs = verify_checksums(direct_tree)
        added_dirs, removed_dirs = verify_source_dirs(direct_tree)
        if added_dirs or removed_dirs:
            report_lines.append("- **Kotlin source sets**: `changed` (sync `roadstr-integration/build.gradle.kts`)")
            for d in added_dirs:
                details.append(f"- New upstream source dir: `{d}`")
            for d in removed_dirs:
                details.append(f"- Removed upstream source dir: `{d}`")
        else:
            report_lines.append("- **Kotlin source sets**: `ok`")

        if missing_cs or changed_cs:
            checksum_status = "changed"
            report_lines.append("- **Bundled native checksums**: `changed` (update `bundledNativeChecksums` in `roadstr-integration/build.gradle.kts`)")
            for m in missing_cs:
                details.append(f"- Missing native asset: `{m}`")
            for rel, want, got in changed_cs:
                details.append(f"- Changed native asset `{rel}`: `{want[:12]}…` → `{got}`")
        else:
            report_lines.append("- **Bundled native checksums**: `ok` (all pinned SHA-256 values match)")

        direct_ok, direct_failed = apply_patches_direct(direct_tree, patches)
        prepared_source: pathlib.Path | None = None
        if direct_ok:
            patch_status = "clean"
            can_build = checksum_status == "ok"
            prepared_source = direct_tree
            report_lines.append(f"- **Patches (`{len(patches)}`)**: `clean` (all patches apply directly without rebase)")
        else:
            rebase_tree = tmp_path / "rebase"
            rebased_ok, rebase_out = build_patch_branch_and_rebase(
                rebase_tree, pin["repository"], pin["revision"], target_sha, patches, mirror
            )
            if rebased_ok:
                patch_status = "rebase_clean"
                can_build = checksum_status == "ok"
                prepared_source = rebase_tree
                report_lines.append(f"- **Patches (`{len(patches)}`)**: `rebase_clean` (3-way rebase succeeded cleanly; run `python3 tools/roadstr_upstream.py rebase --target {target_label} --export`)")
            else:
                patch_status = "conflict"
                report_lines.append(f"- **Patches (`{len(patches)}`)**: `conflict` (manual rebase required)")
                details.append("### Direct apply failures")
                details.extend(f"- `{err}`" for err in direct_failed)
                details.append("")
                details.append("### 3-way rebase output (excerpt)")
                details.append("```")
                details.extend(rebase_out.splitlines()[:40])
                details.append("```")

        if args.prepare_mirror and prepared_source is not None:
            dest = pathlib.Path(args.prepare_mirror).resolve()
            if dest.exists():
                raise SystemExit(f"Refusing to overwrite existing --prepare-mirror directory: {dest}")
            shutil.copytree(prepared_source, dest)
            (dest / ".voyager-managed").write_text(
                f"Prepared by tools/roadstr_upstream.py check for {target_label} ({target_sha}).\n",
                encoding="utf-8",
            )

    if details:
        report_lines.append("")
        report_lines.extend(details)

    report_lines.extend([
        "",
        "### Recommended local command",
        "```bash",
        f"python3 tools/roadstr_upstream.py rebase --target {target_label} --export",
        "```",
    ])
    report = "\n".join(report_lines) + "\n"
    print(report)

    if args.report_file:
        out_path = pathlib.Path(args.report_file)
        out_path.parent.mkdir(parents=True, exist_ok=True)
        out_path.write_text(report, encoding="utf-8")

    if args.github_output:
        with open(args.github_output, "a", encoding="utf-8") as gh:
            gh.write(f"update_available={'true' if update_available else 'false'}\n")
            gh.write(f"pinned_version={pin['version']}\n")
            gh.write(f"target_tag={target_label}\n")
            gh.write(f"target_version={target_version}\n")
            gh.write(f"target_revision={target_sha}\n")
            gh.write(f"patch_status={patch_status}\n")
            gh.write(f"checksum_status={checksum_status}\n")
            gh.write(f"can_build={'true' if can_build else 'false'}\n")

    return 0


def cmd_rebase(args: argparse.Namespace) -> int:
    pin = read_pin()
    patches = list_patches()
    target_label, target_sha = resolve_target(pin["repository"], args.target)
    mirror = pathlib.Path(args.mirror).resolve() if args.mirror else DEFAULT_MIRROR

    if args.workdir:
        workdir = pathlib.Path(args.workdir).resolve()
        if workdir.exists():
            raise SystemExit(f"Workdir already exists: {workdir}")
        cleanup = False
    else:
        workdir = pathlib.Path(tempfile.mkdtemp(prefix="roadstr_rebase_"))
        cleanup = args.export

    print(f"Rebasing {len(patches)} patches from {pin['revision'][:12]} onto {target_label} ({target_sha[:12]}) in {workdir}...")
    ok, out = build_patch_branch_and_rebase(
        workdir, pin["repository"], pin["revision"], target_sha, patches, mirror
    )
    if not ok:
        print("Rebase paused on conflict:")
        print(out)
        print("\nResolve conflicts in:")
        print(f"  cd {workdir}")
        print("  # edit conflicted files, then: git add <files> && git rebase --continue")
        print("Once rebase finishes, export back to Voyager:")
        print(f"  python3 tools/roadstr_upstream.py export --workdir {workdir} --version {target_label}")
        return 1

    print(f"Rebase succeeded cleanly onto {target_label} ({target_sha})!")
    if args.export:
        export_rebased_patches(workdir, target_label)
        if cleanup:
            shutil.rmtree(workdir, ignore_errors=True)
        print("Run `bash tools/update_roadstr.sh` to refresh .roadstr-native and test.")
    else:
        print("Dry-run mode (pass --export to overwrite patches/roadstr-native/ and upstream.properties).")
        print(f"Rebased repository kept at: {workdir}")
    return 0


def cmd_export(args: argparse.Namespace) -> int:
    workdir = pathlib.Path(args.workdir).resolve()
    if not (workdir / ".git").exists():
        raise SystemExit(f"Not a git repository: {workdir}")
    export_rebased_patches(workdir, args.version)
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description="Manage Voyager's pinned Roadstr upstream mirror.")
    sub = parser.add_subparsers(dest="command", required=True)

    p_verify = sub.add_parser("verify", help="Verify pinned patches and native asset checksums.")
    p_verify.add_argument("--mirror", help="Path to existing .roadstr-native mirror.")
    p_verify.set_defaults(func=cmd_verify)

    p_status = sub.add_parser("status", help="Compare pinned Roadstr version against latest upstream tag.")
    p_status.set_defaults(func=cmd_status)

    p_check = sub.add_parser("check", help="Dry-run patches and checksums against latest or target upstream tag/SHA.")
    p_check.add_argument("--target", help="Specific tag, branch, or 40-char SHA (defaults to latest semver tag).")
    p_check.add_argument("--mirror", help="Path to existing .roadstr-native mirror.")
    p_check.add_argument("--report-file", help="Write Markdown report to this path.")
    p_check.add_argument("--github-output", help="Append GitHub Actions outputs to this path.")
    p_check.add_argument("--prepare-mirror", help="If patches apply cleanly, export prepared tree here for CI build.")
    p_check.set_defaults(func=cmd_check)

    p_rebase = sub.add_parser("rebase", help="Rebase patches onto a new Roadstr tag/SHA using Git 3-way merge.")
    p_rebase.add_argument("--target", required=True, help="Target tag, branch, or 40-char SHA.")
    p_rebase.add_argument("--workdir", help="Directory for the rebase checkout (defaults to temp dir).")
    p_rebase.add_argument("--mirror", help="Path to existing .roadstr-native mirror.")
    p_rebase.add_argument("--export", action="store_true", help="Write rebased patches and upstream.properties when clean.")
    p_rebase.set_defaults(func=cmd_rebase)

    p_export = sub.add_parser("export", help="Export a manually finished rebase workdir back to Voyager.")
    p_export.add_argument("--workdir", required=True, help="Path to completed rebase workdir.")
    p_export.add_argument("--version", help="Roadstr version string (e.g. 1.2.4).")
    p_export.set_defaults(func=cmd_export)

    args = parser.parse_args()
    return args.func(args)


if __name__ == "__main__":
    raise SystemExit(main())
